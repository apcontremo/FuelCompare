package com.fuelcompare.data.remote

import android.content.Context
import com.fuelcompare.domain.ReleaseNote
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

// FC-039: consulta las releases públicas de GitHub para avisar en Info cuando
// hay versiones más recientes que la instalada y reunir sus novedades.
interface ReleaseNotesSource {
    suspend fun fetchReleases(): List<ReleaseNote>
}

@Singleton
class GitHubReleaseNotesSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val client: OkHttpClient
) : ReleaseNotesSource {

    override suspend fun fetchReleases(): List<ReleaseNote> = withContext(Dispatchers.IO) {
        val releasesJson = client.newCall(
            Request.Builder()
                .url(RELEASES_URL)
                .header("Accept", "application/vnd.github+json")
                .build()
        ).execute().use { response ->
            when {
                response.code == 404 -> return@withContext emptyList()
                !response.isSuccessful -> throw IOException("GitHub releases HTTP ${response.code}")
                else -> response.body?.string().orEmpty()
            }
        }
        val releases = parseReleases(releasesJson)
        // Las notas de usuario viven en `assets/release-notes.json` (copia
        // local de respaldo) y en la misma ruta publicada en GitHub, para poder
        // actualizarlas sin publicar una nueva versión de la app.
        val bundled = parseLocalizedReleaseNotes(readBundledNotes())
        val remoteJson = try {
            client.newCall(Request.Builder().url(RELEASE_NOTES_URL).build())
                .execute()
                .use { response ->
                    if (response.isSuccessful) response.body?.string().orEmpty() else ""
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ""
        }
        val remote = parseLocalizedReleaseNotes(remoteJson)
        val curated = (bundled.keys + remote.keys).associateWith { version ->
            bundled[version].orEmpty() + remote[version].orEmpty()
        }
        if (curated.isEmpty()) {
            releases
        } else {
            releases.map { release ->
                release.copy(localizedNotes = curated[release.version].orEmpty())
            }
        }
    }

    private fun readBundledNotes(): String = try {
        context.assets.open(RELEASE_NOTES_ASSET).bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        ""
    }

    companion object {
        const val RELEASES_URL =
            "https://api.github.com/repos/apcontremo/FuelCompare/releases?per_page=30"
        const val RELEASE_NOTES_URL =
            "https://raw.githubusercontent.com/apcontremo/FuelCompare/main/app/src/main/assets/release-notes.json"
        private const val RELEASE_NOTES_ASSET = "release-notes.json"
    }
}

internal fun parseReleases(
    json: String,
    localizedNotes: Map<String, Map<String, List<String>>> = emptyMap()
): List<ReleaseNote> {
    val root = try {
        JsonParser.parseString(json)
    } catch (e: Exception) {
        return emptyList()
    }
    if (!root.isJsonArray) return emptyList()
    return root.asJsonArray.mapNotNull { element ->
        if (!element.isJsonObject) return@mapNotNull null
        val obj = element.asJsonObject
        if (obj.booleanOrFalse("prerelease") || obj.booleanOrFalse("draft")) {
            return@mapNotNull null
        }
        parseRelease(obj, localizedNotes)
    }
}

/** Lee `release-notes.json`: versiones con novedades redactadas por idioma. */
internal fun parseLocalizedReleaseNotes(json: String): Map<String, Map<String, List<String>>> {
    val root = try {
        JsonParser.parseString(json).asJsonObject
    } catch (e: Exception) {
        return emptyMap()
    }
    val releases = root.get("releases")
        ?.takeIf { it.isJsonArray }
        ?.asJsonArray
        ?: return emptyMap()
    return releases.mapNotNull { element ->
        if (!element.isJsonObject) return@mapNotNull null
        val obj = element.asJsonObject
        val version = obj.stringOrNull("version")
            ?.trim()
            ?.removePrefix("v")
            ?.removePrefix("V")
            ?.takeIf { it.isNotEmpty() }
            ?: return@mapNotNull null
        val notes = obj.get("notes")
            ?.takeIf { it.isJsonObject }
            ?.asJsonObject
            ?: return@mapNotNull null
        val byLanguage = notes.keySet().mapNotNull { language ->
            val list = notes.get(language)
                ?.takeIf { it.isJsonArray }
                ?.asJsonArray
                ?.mapNotNull { item ->
                    if (item.isJsonPrimitive && item.asJsonPrimitive.isString) {
                        item.asString.trim().takeIf { it.isNotEmpty() }
                    } else {
                        null
                    }
                }
                .orEmpty()
            if (list.isEmpty()) null else language.lowercase() to list
        }.toMap()
        if (byLanguage.isEmpty()) null else version to byLanguage
    }.toMap()
}

private fun parseRelease(
    root: JsonObject,
    localizedNotes: Map<String, Map<String, List<String>>>
): ReleaseNote? {
    val version = root.stringOrNull("tag_name")
        ?.trim()
        ?.removePrefix("v")
        ?.removePrefix("V")
        ?.takeIf { it.isNotEmpty() }
        ?: return null
    return ReleaseNote(
        version = version,
        apkUrl = parseApkAssetUrl(root),
        localizedNotes = localizedNotes[version].orEmpty()
    )
}

private fun parseApkAssetUrl(root: JsonObject): String? {
    val assets = root.get("assets")
        ?.takeIf { it.isJsonArray }
        ?.asJsonArray
        ?: return null
    for (asset in assets) {
        if (!asset.isJsonObject) continue
        val obj = asset.asJsonObject
        val name = obj.stringOrNull("name") ?: continue
        if (!name.endsWith(".apk", ignoreCase = true)) continue
        val downloadUrl = obj.stringOrNull("browser_download_url")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (downloadUrl != null) return downloadUrl
    }
    return null
}

private fun JsonObject.stringOrNull(name: String): String? {
    val element = get(name) ?: return null
    if (element.isJsonNull || !element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
        return null
    }
    return element.asString
}

private fun JsonObject.booleanOrFalse(name: String): Boolean {
    val element = get(name) ?: return false
    return element.isJsonPrimitive && element.asJsonPrimitive.isBoolean && element.asBoolean
}
