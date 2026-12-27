package com.fuelcompare.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.repository.FuelRepository
import com.fuelcompare.data.repository.StationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DiscountsUiState(
    val loading: Boolean = false,
    val discounts: List<Discount> = emptyList(),
    val message: String? = null,
    val error: String? = null
)

// FC-036: el selector de estación del descuento filtra las estaciones de la BD
// local por nombre (y también marca, población o dirección, como en Hoy).
internal fun filterStationsByName(stations: List<Station>, query: String): List<Station> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    return stations.filter { station ->
        station.name.contains(q, ignoreCase = true) ||
            station.brand?.contains(q, ignoreCase = true) == true ||
            station.town?.contains(q, ignoreCase = true) == true ||
            station.address?.contains(q, ignoreCase = true) == true
    }
}

// FC-036: el ámbito STATION solo admite descuentos con una estación concreta.
internal fun discountStationId(scope: DiscountScope, selectedStationId: Long?): Long? =
    selectedStationId.takeIf { scope == DiscountScope.STATION }

// FC-036: construye el descuento validando que STATION tenga estación seleccionada.
internal fun buildDiscount(
    scope: DiscountScope,
    brand: String?,
    stationId: Long?,
    label: String?,
    linearPerLiter: Double,
    percent: Double
): Discount? {
    val resolvedStationId = discountStationId(scope, stationId)
    if (scope == DiscountScope.STATION && resolvedStationId == null) return null
    return Discount(
        scope = scope,
        brand = brand?.trim()?.takeIf { it.isNotBlank() },
        stationId = resolvedStationId,
        label = label?.trim()?.takeIf { it.isNotBlank() },
        linearPerLiter = linearPerLiter,
        percent = percent,
        active = true
    )
}

// FC-036: el botón Guardar exige una estación en ámbito STATION y algún descuento > 0.
internal fun canSaveDiscount(
    scope: DiscountScope,
    selectedStationId: Long?,
    linearCents: Double,
    percent: Double
): Boolean = (linearCents > 0.0 || percent > 0.0) &&
    (scope != DiscountScope.STATION || discountStationId(scope, selectedStationId) != null)

@HiltViewModel
// FC-004: CRUD y activación de descuentos por marca/estación.
// FC-036: carga las estaciones locales para el buscador de descuentos de estación.
class DiscountsViewModel @Inject constructor(
    private val repository: FuelRepository,
    private val stationRepository: StationRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DiscountsUiState())
    val state: StateFlow<DiscountsUiState> = _state.asStateFlow()

    private val _stations = MutableStateFlow<List<Station>>(emptyList())
    val stations: StateFlow<List<Station>> = _stations.asStateFlow()

    val discounts: StateFlow<List<Discount>> = repository.observeDiscounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // FC-036: carga las estaciones de la BD local ordenadas por nombre.
    fun loadStations() {
        viewModelScope.launch {
            _stations.value = try {
                stationRepository.allStations().sortedWith(
                    compareBy({ it.name.lowercase() }, { it.town?.lowercase().orEmpty() })
                )
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    fun saveDiscount(
        scope: DiscountScope,
        brand: String?,
        stationId: Long?,
        label: String?,
        linearPerLiter: Double,
        percent: Double
    ) {
        val discount = buildDiscount(scope, brand, stationId, label, linearPerLiter, percent)
        if (discount == null) {
            _state.value = _state.value.copy(error = "Selecciona una estación para el descuento")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                repository.saveDiscount(discount)
                _state.value = _state.value.copy(
                    loading = false,
                    message = "Descuento guardado"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = "Error: ${e.message}"
                )
            }
        }
    }

    fun toggleActive(discount: Discount) {
        viewModelScope.launch {
            repository.saveDiscount(discount.copy(active = !discount.active))
        }
    }

    fun deleteDiscount(discount: Discount) {
        viewModelScope.launch {
            try {
                repository.deleteDiscount(discount)
                _state.value = _state.value.copy(message = "Descuento eliminado")
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "Error: ${e.message}")
            }
        }
    }
}
