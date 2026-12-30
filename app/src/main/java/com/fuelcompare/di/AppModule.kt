package com.fuelcompare.di

import android.content.Context
import com.fuelcompare.data.local.AppSettingsDao
import com.fuelcompare.data.local.DiscountDao
import com.fuelcompare.data.local.FavoriteRouteDao
import com.fuelcompare.data.local.FuelDao
import com.fuelcompare.data.local.FuelDatabase
import com.fuelcompare.data.local.RefuelDao
import com.fuelcompare.data.local.StationDao
import com.fuelcompare.data.local.StationPriceDao
import com.fuelcompare.data.local.TransactionRunner
import com.fuelcompare.data.local.VehicleDao
import com.fuelcompare.data.local.RoomTransactionRunner
import com.fuelcompare.data.remote.ConsumptionReferenceSource
import com.fuelcompare.data.remote.GitHubReleaseNotesSource
import com.fuelcompare.data.remote.IdaeOnlineReferenceSource
import com.fuelcompare.data.remote.ReleaseNotesSource
import com.fuelcompare.data.remote.OverpassApi
import com.fuelcompare.data.remote.CartoCiudadApi
import com.fuelcompare.data.remote.NominatimApi
import com.fuelcompare.data.remote.PhotonApi
import com.fuelcompare.data.remote.ValhallaApi
import com.fuelcompare.data.repository.BackupRepository
import com.fuelcompare.data.repository.BackupRepositoryImpl
import com.fuelcompare.data.repository.FavoriteRouteRepository
import com.fuelcompare.data.repository.FavoriteRouteRepositoryImpl
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.repository.FuelRepositoryImpl
import com.fuelcompare.data.repository.StationRepository
import com.fuelcompare.data.repository.StationRepositoryImpl
import com.fuelcompare.data.repository.SettingsRepository
import com.fuelcompare.data.repository.SettingsRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FuelDatabase =
        FuelDatabase.build(context)

    @Provides fun vehicleDao(db: FuelDatabase): VehicleDao = db.vehicleDao()
    @Provides fun fuelDao(db: FuelDatabase): FuelDao = db.fuelDao()
    @Provides fun refuelDao(db: FuelDatabase): RefuelDao = db.refuelDao()
    @Provides fun stationDao(db: FuelDatabase): StationDao = db.stationDao()
    @Provides fun stationPriceDao(db: FuelDatabase): StationPriceDao = db.stationPriceDao()
    @Provides fun discountDao(db: FuelDatabase): DiscountDao = db.discountDao()
    @Provides fun appSettingsDao(db: FuelDatabase): AppSettingsDao = db.appSettingsDao()
    @Provides fun favoriteRouteDao(db: FuelDatabase): FavoriteRouteDao = db.favoriteRouteDao()

    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            // Algunos servicios públicos (Photon/Nominatim) bloquean el User-Agent por defecto de OkHttp.
            val request = chain.request().newBuilder()
                .header("User-Agent", "FuelCompare/1.0 (Android)")
                .build()
            chain.proceed(request)
        }
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideOverpassApi(client: OkHttpClient): OverpassApi = retrofit(
        "https://overpass.kumi.systems/",
        client
    ).create(OverpassApi::class.java)

    @Provides
    @Singleton
    fun provideValhallaApi(client: OkHttpClient): ValhallaApi = retrofit(
        "https://valhalla1.openstreetmap.de/",
        client
    ).create(ValhallaApi::class.java)

    @Provides
    @Singleton
    fun providePhotonApi(client: OkHttpClient): PhotonApi = retrofit(
        "https://photon.komoot.io/",
        client
    ).create(PhotonApi::class.java)

    /** Respaldo español cuando Photon no responde. */
    @Provides
    @Singleton
    fun provideCartoCiudadApi(client: OkHttpClient): CartoCiudadApi = retrofit(
        "https://www.cartociudad.es/geocoder/api/geocoder/",
        client
    ).create(CartoCiudadApi::class.java)

    /** Último recurso de geocodificación. */
    @Provides
    @Singleton
    fun provideNominatimApi(client: OkHttpClient): NominatimApi = retrofit(
        "https://nominatim.openstreetmap.org/",
        client
    ).create(NominatimApi::class.java)

    // FC-007: búsqueda online en la base de datos pública del IDAE (sin catálogo local).
    @Provides
    @Singleton
    fun provideReferenceSource(
        idaeOnline: IdaeOnlineReferenceSource
    ): ConsumptionReferenceSource = idaeOnline
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindFuelRepository(impl: FuelRepositoryImpl): FuelRepository

    @Binds
    @Singleton
    abstract fun bindStationRepository(impl: StationRepositoryImpl): StationRepository

    // FC-002: persistencia del radio de Hoy y el corredor de Ruta.
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    // FC-025: rutas favoritas.
    @Binds
    @Singleton
    abstract fun bindFavoriteRouteRepository(impl: FavoriteRouteRepositoryImpl): FavoriteRouteRepository

    // FC-026: copia de seguridad portable PC-a-PC.
    @Binds
    @Singleton
    abstract fun bindTransactionRunner(impl: RoomTransactionRunner): TransactionRunner

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    // FC-039: releases públicas de GitHub para el aviso de nueva versión.
    @Binds
    @Singleton
    abstract fun bindReleaseNotesSource(impl: GitHubReleaseNotesSource): ReleaseNotesSource
}
