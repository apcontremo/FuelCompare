package com.fuelcompare.ui.screens

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.R
import com.fuelcompare.data.remote.ConsumptionReference
import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Refuel
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.remote.ConsumptionReferenceSource
import com.fuelcompare.ui.labelEs
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VehicleDetailUiState(
    val vehicle: Vehicle? = null,
    val fuels: List<Fuel> = emptyList(),
    val refuelsByFuel: Map<Long, List<Refuel>> = emptyMap(),
    val loading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
// FC-033: mensajes visibles generados con recursos según el idioma del dispositivo.
@HiltViewModel
class VehicleDetailViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val repository: FuelRepository,
    private val referenceSource: ConsumptionReferenceSource
) : ViewModel() {

    private val vehicleId: Long = checkNotNull(savedStateHandle["vehicleId"])

    private val _referenceResults = MutableStateFlow<List<ConsumptionReference>>(emptyList())
    val referenceResults: StateFlow<List<ConsumptionReference>> = _referenceResults.asStateFlow()

    private val _referenceLoading = MutableStateFlow(false)
    val referenceLoading: StateFlow<Boolean> = _referenceLoading.asStateFlow()

    private val _referenceError = MutableStateFlow<String?>(null)
    val referenceError: StateFlow<String?> = _referenceError.asStateFlow()

    private var referenceSearchJob: Job? = null

    private val vehicleFlow = repository.observeVehicle(vehicleId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val fuelsFlow = repository.observeFuels(vehicleId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val refuelsFlow = fuelsFlow
        .flatMapLatest { fuels ->
            if (fuels.isEmpty()) {
                flowOf(emptyMap())
            } else {
                combine(
                    fuels.map { fuel ->
                        repository.observeRefuels(fuel.id).map { fuel.id to it }
                    }
                ) { entries -> entries.toMap() }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val state: StateFlow<VehicleDetailUiState> =
        combine(vehicleFlow, fuelsFlow, refuelsFlow) { vehicle, fuels, refuels ->
            VehicleDetailUiState(
                vehicle = vehicle,
                fuels = fuels,
                refuelsByFuel = refuels,
                loading = false
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            VehicleDetailUiState()
        )

    fun addFuel(
        name: String,
        type: FuelType,
        referenceConsumption: Double?,
        manualConsumption: Double?,
        tankCapacity: Double?,
        referenceMin: Double? = null,
        referenceMax: Double? = null,
        referenceUsers: Int? = null
    ) {
        viewModelScope.launch {
            repository.addFuel(
                Fuel(
                    vehicleId = vehicleId,
                    name = name.trim().takeIf { it.isNotBlank() } ?: type.labelEs(),
                    type = type,
                    referenceConsumption = referenceConsumption,
                    manualConsumption = manualConsumption,
                    activeSource = if (manualConsumption != null) {
                        ConsumptionSource.MANUAL
                    } else {
                        ConsumptionSource.REFERENCE
                    },
                    tankCapacityLiters = tankCapacity,
                    referenceMin = referenceMin,
                    referenceMax = referenceMax,
                    referenceUsers = referenceUsers
                )
            )
        }
    }

    fun setManualConsumption(fuel: Fuel, value: Double) {
        if (value <= 0.0) return
        viewModelScope.launch {
            repository.updateFuel(
                fuel.copy(manualConsumption = value, activeSource = ConsumptionSource.MANUAL)
            )
        }
    }

    fun setSource(fuel: Fuel, source: ConsumptionSource) {
        viewModelScope.launch {
            repository.updateFuel(fuel.copy(activeSource = source))
        }
    }

    fun restoreReference(fuel: Fuel) {
        viewModelScope.launch {
            repository.updateFuel(fuel.copy(activeSource = ConsumptionSource.REFERENCE))
        }
    }

    fun addRefuel(fuelId: Long, dateMillis: Long, liters: Double, amount: Double?, kilometers: Double) {
        if (liters <= 0.0 || kilometers <= 0.0) return
        viewModelScope.launch {
            repository.addRefuel(
                Refuel(
                    fuelId = fuelId,
                    date = dateMillis,
                    liters = liters,
                    amountEuros = amount,
                    kilometers = kilometers
                )
            )
        }
    }

    fun deleteRefuel(refuel: Refuel) {
        viewModelScope.launch { repository.deleteRefuel(refuel) }
    }

    fun deleteFuel(fuel: Fuel) {
        viewModelScope.launch { repository.deleteFuel(fuel) }
    }

    /** Busca consumos de referencia online por marca y modelo (p. ej. "Peugeot 208"). */
    fun searchReference(query: String) {
        referenceSearchJob?.cancel()
        if (query.isBlank()) {
            _referenceResults.value = emptyList()
            _referenceError.value = null
            _referenceLoading.value = false
            return
        }
        _referenceLoading.value = true
        _referenceError.value = null
        _referenceResults.value = emptyList()
        referenceSearchJob = viewModelScope.launch {
            try {
                _referenceResults.value = referenceSource.search(query)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _referenceResults.value = emptyList()
                _referenceError.value = context.getString(R.string.reference_search_error)
            } finally {
                _referenceLoading.value = false
            }
        }
    }
}
