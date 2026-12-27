package com.fuelcompare.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.R
import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.remote.ConsumptionReference
import com.fuelcompare.domain.effectiveVehicleName
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.remote.ConsumptionReferenceSource
import com.fuelcompare.ui.labelEs
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// FC-035: al crear el vehículo desde una referencia se añade su combustible
// por defecto: tipo, consumo y rango de la referencia elegida.
internal fun fuelFromReference(vehicleId: Long, reference: ConsumptionReference): Fuel = Fuel(
    vehicleId = vehicleId,
    name = reference.fuelType.labelEs(),
    type = reference.fuelType,
    referenceConsumption = reference.averageConsumption,
    referenceMin = reference.minConsumption,
    referenceMax = reference.maxConsumption,
    referenceUsers = reference.users,
    activeSource = ConsumptionSource.REFERENCE,
    tankCapacityLiters = null
)

/** Devuelve la primera referencia de la lista (la que se usa como combustible por defecto). */
internal fun defaultReference(results: List<ConsumptionReference>): ConsumptionReference? = results.firstOrNull()

// FC-033: mensajes visibles generados con recursos según el idioma del dispositivo.
@HiltViewModel
class VehiclesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: FuelRepository,
    private val referenceSource: ConsumptionReferenceSource
) : ViewModel() {

    val vehicles: StateFlow<List<Vehicle>> = repository.observeVehicles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _referenceResults = MutableStateFlow<List<ConsumptionReference>>(emptyList())
    val referenceResults: StateFlow<List<ConsumptionReference>> = _referenceResults.asStateFlow()

    private val _referenceLoading = MutableStateFlow(false)
    val referenceLoading: StateFlow<Boolean> = _referenceLoading.asStateFlow()

    private val _referenceError = MutableStateFlow<String?>(null)
    val referenceError: StateFlow<String?> = _referenceError.asStateFlow()

    private var referenceSearchJob: Job? = null

    /**
     * Crea un vehículo y, si se proporciona una referencia, también su combustible.
     * Si no se pasa referencia, se busca la primera coincidencia en la base de
     * datos (marca/modelo/año) y, si existe, se crea desde ella con su combustible
     * por defecto (FC-035).
     * FC-019: si el nombre viene vacío se deriva de marca+modelo.
     */
    fun addVehicle(name: String, brand: String, model: String, year: Int?, reference: ConsumptionReference? = null) {
        viewModelScope.launch {
            // FC-035: si no se ha elegido una referencia, se busca la primera
            // coincidencia en la base de datos (p. ej. un Focus de 1999 cuyo
            // combustible por defecto es diésel) y el vehículo se crea desde ella.
            val ref = reference ?: findReferenceByFields(brand, model, year)
            val resolvedBrand = ref?.brand ?: brand.trim()
            val resolvedModel = ref?.model ?: model.trim()
            val resolvedYear = ref?.year ?: year
            val finalName = effectiveVehicleName(name, resolvedBrand, resolvedModel)
            if (finalName.isBlank()) return@launch
            val vehicleId = repository.addVehicle(
                Vehicle(name = finalName, brand = resolvedBrand, model = resolvedModel, year = resolvedYear)
            )
            if (ref != null) {
                repository.addFuel(fuelFromReference(vehicleId, ref))
            }
        }
    }

    /** Busca la primera referencia que coincida con marca/modelo/año; null si no hay. */
    private suspend fun findReferenceByFields(
        brand: String?,
        model: String?,
        year: Int?
    ): ConsumptionReference? {
        if (brand.isNullOrBlank() || model.isNullOrBlank()) return null
        val query = listOfNotNull(brand, model, year?.toString()).joinToString(" ").trim()
        if (query.isBlank()) return null
        return try {
            defaultReference(referenceSource.search(query))
        } catch (e: Exception) {
            null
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

    /** Busca vehículos de referencia online por marca/modelo/año. */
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
