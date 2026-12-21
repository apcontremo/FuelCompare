package com.fuelcompare.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.remote.ConsumptionReference
import com.fuelcompare.domain.effectiveVehicleName
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.remote.ConsumptionReferenceSource
import com.fuelcompare.ui.labelEs
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class VehiclesViewModel @Inject constructor(
    private val repository: FuelRepository,
    private val referenceSource: ConsumptionReferenceSource
) : ViewModel() {

    val vehicles: StateFlow<List<Vehicle>> = repository.observeVehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _referenceResults = MutableStateFlow<List<ConsumptionReference>>(emptyList())
    val referenceResults: StateFlow<List<ConsumptionReference>> = _referenceResults.asStateFlow()

    /**
     * Crea un vehículo y, si se proporciona una referencia, también su combustible.
     * FC-019: si el nombre viene vacío se deriva de marca+modelo.
     */
    fun addVehicle(name: String, brand: String, model: String, year: Int?, reference: ConsumptionReference? = null) {
        val finalName = effectiveVehicleName(name, brand, model)
        if (finalName.isBlank()) return
        viewModelScope.launch {
            val vehicleId = repository.addVehicle(
                Vehicle(name = finalName, brand = brand.trim(), model = model.trim(), year = year)
            )
            if (reference != null) {
                repository.addFuel(
                    Fuel(
                        vehicleId = vehicleId,
                        name = reference.fuelType.labelEs(),
                        type = reference.fuelType,
                        referenceConsumption = reference.averageL100,
                        referenceMin = reference.minL100,
                        referenceMax = reference.maxL100,
                        referenceUsers = reference.users,
                        activeSource = ConsumptionSource.REFERENCE,
                        tankCapacityLiters = null
                    )
                )
            }
        }
    }

    fun updateVehicle(vehicle: Vehicle) {
        viewModelScope.launch { repository.updateVehicle(vehicle) }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch { repository.deleteVehicle(vehicle) }
    }

    /** Marca o desmarca el vehículo como favorito (solo puede haber uno). */
    fun toggleFavoriteVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            repository.setFavoriteVehicle(if (vehicle.isFavorite) null else vehicle.id)
        }
    }

    /** Busca vehículos de referencia por marca/modelo/año. */
    fun searchReference(query: String) {
        if (query.isBlank()) {
            _referenceResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            try {
                _referenceResults.value = referenceSource.search(query)
            } catch (e: Exception) {
                _referenceResults.value = emptyList()
            }
        }
    }
}
