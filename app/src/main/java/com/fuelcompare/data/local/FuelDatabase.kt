package com.fuelcompare.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.fuelcompare.data.model.AppSetting
import com.fuelcompare.data.model.Discount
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
        AppSetting::class
    ],
    version = 1,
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

    companion object {
        fun build(context: Context): FuelDatabase =
            Room.databaseBuilder(context, FuelDatabase::class.java, "fuelcompare.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
