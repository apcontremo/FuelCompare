package com.fuelcompare.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fuelcompare.data.model.AppSetting
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.FavoriteRoute
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.Refuel
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.StationPrice
import com.fuelcompare.data.model.Vehicle

@Database(
    entities = [
        Vehicle::class,
        Fuel::class,
        Refuel::class,
        Station::class,
        StationPrice::class,
        Discount::class,
        AppSetting::class,
        FavoriteRoute::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class FuelDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun fuelDao(): FuelDao
    abstract fun refuelDao(): RefuelDao
    abstract fun stationDao(): StationDao
    abstract fun stationPriceDao(): StationPriceDao
    abstract fun discountDao(): DiscountDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun favoriteRouteDao(): FavoriteRouteDao

    companion object {
        /** Añade el vehículo favorito sin perder los datos existentes. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vehicles ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** FC-025: añade la tabla de rutas favoritas sin perder los datos existentes. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorite_routes` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`originText` TEXT NOT NULL, " +
                        "`originLat` REAL, " +
                        "`originLon` REAL, " +
                        "`destinationText` TEXT NOT NULL, " +
                        "`destinationLat` REAL, " +
                        "`destinationLon` REAL, " +
                        "`waypointText` TEXT, " +
                        "`waypointLat` REAL, " +
                        "`waypointLon` REAL, " +
                        "`corridorMeters` INTEGER NOT NULL, " +
                        "`selectedVehicleId` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL)"
                )
            }
        }

        fun build(context: Context): FuelDatabase =
            Room.databaseBuilder(context, FuelDatabase::class.java, "fuelcompare.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
