package com.fuelcompare.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.repository.FuelRepository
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

@HiltViewModel
// FC-004: CRUD y activación de descuentos por marca/estación.
class DiscountsViewModel @Inject constructor(
    private val repository: FuelRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DiscountsUiState())
    val state: StateFlow<DiscountsUiState> = _state.asStateFlow()

    val discounts: StateFlow<List<Discount>> = repository.observeDiscounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveDiscount(
        scope: DiscountScope,
        brand: String?,
        stationId: Long?,
        label: String?,
        linearPerLiter: Double,
        percent: Double
    ) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val discount = Discount(
                    scope = scope,
                    brand = brand?.trim()?.takeIf { it.isNotBlank() },
                    stationId = stationId,
                    label = label?.trim()?.takeIf { it.isNotBlank() },
                    linearPerLiter = linearPerLiter,
                    percent = percent,
                    active = true
                )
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
