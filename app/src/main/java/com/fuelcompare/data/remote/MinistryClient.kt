package com.fuelcompare.data.remote

import android.content.Context
import com.fuelcompare.domain.GeoBox
import com.google.gson.Gson
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Cliente del Ministerio que evita cargar los ~12 MB de JSON en memoria.
 *
 * - Descarga el fichero a caché de disco (TTL 6 h), así no se repite en cada búsqueda.
 * - Lo recorre con Gson en modo streaming y solo conserva las estaciones de la caja pedida.
 * - Todo se ejecuta en Dispatchers.IO: nunca bloquea el hilo principal.
 */
@Singleton
class MinistryClient @Inject constructor(
    @ApplicationContext context: Context,
    baseClient: OkHttpClient
) {
    private val client = baseClient.newBuilder()
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    private val cacheDir = File(context.cacheDir, "ministry")
    private val cacheFile = File(cacheDir, "stations.json")
    private val adapter: TypeAdapter<MinistryStationDto> =
        Gson().getAdapter(MinistryStationDto::class.java)
    private val request = Request.Builder()
        .url(ENDPOINT)
        .header("Accept", "application/json")
        .header("User-Agent", "FuelCompare/1.0")
        .build()
    private val downloadMutex = Mutex()

    /** Estaciones oficiales dentro de la caja, ya normalizadas. */
    suspend fun stationsInBox(box: GeoBox): List<OfficialStation> = withContext(Dispatchers.IO) {
        val file = ensureCache()
        try {
            parse(file, box)
        } catch (e: Exception) {
            // Caché corrupta o truncada: se borra y se reintenta una vez.
            cacheFile.delete()
            parse(ensureCache(), box)
        }
    }

    /** Busca estaciones oficiales por nombre, marca, dirección o población en toda la caché. */
    suspend fun searchByName(query: String): List<OfficialStation> = withContext(Dispatchers.IO) {
        val file = ensureCache()
        val q = query.lowercase()
        val result = ArrayList<OfficialStation>(64)
        try {
            parseAll(file, q, result)
        } catch (e: Exception) {
            cacheFile.delete()
            val result2 = ArrayList<OfficialStation>(64)
            parseAll(ensureCache(), q, result2)
            result2.take(50)
        }
        result.take(50)
    }

    /** Parsea todas las estaciones de la caché y recoge las que coinciden con la consulta. */
    private fun parseAll(file: File, query: String, result: MutableList<OfficialStation>) {
        file.bufferedReader(Charsets.UTF_8).use { text ->
            text.mark(1)
            if (text.read() != 0xFEFF) text.reset()
            JsonReader(text).use { json ->
                json.beginObject()
                while (json.hasNext()) {
                    if (json.nextName() == "ListaEESSPrecio") {
                        json.beginArray()
                        while (json.hasNext()) {
                            val dto = adapter.read(json) ?: continue
                            val station = dto.toOfficialStation() ?: continue
                            if (station.brand?.lowercase()?.contains(query) == true ||
                                station.address?.lowercase()?.contains(query) == true ||
                                station.town?.lowercase()?.contains(query) == true ||
                                station.province?.lowercase()?.contains(query) == true
                            ) {
                                result += station
                            }
                        }
                        json.endArray()
                    } else {
                        json.skipValue()
                    }
                }
                json.endObject()
            }
        }
    }

    private fun parse(file: File, box: GeoBox): List<OfficialStation> {
        val result = ArrayList<OfficialStation>(256)
        file.bufferedReader(Charsets.UTF_8).use { text ->
            text.mark(1)
            if (text.read() != 0xFEFF) text.reset()
            JsonReader(text).use { json ->
                json.beginObject()
                while (json.hasNext()) {
                    if (json.nextName() == "ListaEESSPrecio") {
                        json.beginArray()
                        while (json.hasNext()) {
                            val dto = adapter.read(json) ?: continue
                            val station = dto.toOfficialStation() ?: continue
                            if (box.contains(station.latitude, station.longitude)) {
                                result += station
                            }
                        }
                        json.endArray()
                    } else {
                        json.skipValue()
                    }
                }
                json.endObject()
            }
        }
        return result
    }

    private suspend fun ensureCache(): File = downloadMutex.withLock {
        val now = System.currentTimeMillis()
        if (cacheFile.exists() &&
            cacheFile.length() > MIN_BYTES &&
            now - cacheFile.lastModified() < TTL_MS
        ) {
            return cacheFile
        }

        cacheDir.mkdirs()
        val tmp = File(cacheDir, "stations.json.tmp")
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Ministerio HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Respuesta vacía del Ministerio")
                body.byteStream().use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
            }
            if (tmp.length() < MIN_BYTES) {
                throw IOException("Respuesta incompleta del Ministerio (${tmp.length()} bytes)")
            }
            if (cacheFile.exists()) cacheFile.delete()
            if (!tmp.renameTo(cacheFile)) {
                tmp.copyTo(cacheFile, overwrite = true)
                tmp.delete()
            }
            cacheFile.setLastModified(now)
        } catch (t: Throwable) {
            tmp.delete()
            throw t
        }
        cacheFile
    }

    private companion object {
        const val ENDPOINT =
            "https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes/EstacionesTerrestres/"
        const val TTL_MS = 6L * 60 * 60 * 1000
        const val MIN_BYTES = 1_000_000L
    }
}
