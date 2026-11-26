package com.fuelcompare.data.local

import androidx.room.TypeConverter
import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FuelType

class Converters {
    @TypeConverter fun fuelTypeToString(value: FuelType?): String? = value?.name
    @TypeConverter fun stringToFuelType(value: String?): FuelType? = value?.let(FuelType::valueOf)

    @TypeConverter fun sourceToString(value: ConsumptionSource?): String? = value?.name
    @TypeConverter fun stringToSource(value: String?): ConsumptionSource? =
        value?.let(ConsumptionSource::valueOf)

    @TypeConverter fun scopeToString(value: DiscountScope?): String? = value?.name
    @TypeConverter fun stringToScope(value: String?): DiscountScope? =
        value?.let(DiscountScope::valueOf)
}
