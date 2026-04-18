package com.example.day22

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * MVI 风格的行程页面 ViewModel。
 * 使用单一不可变的 TripUiState 管理所有 UI 状态，
 * 使用 SharedFlow 传递一次性副作用（Effect）。
 */
class TripViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TripUiState())
    val uiState: StateFlow<TripUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<TripEffect>(replay = 0)
    val effects: SharedFlow<TripEffect> = _effects.asSharedFlow()

    fun onEvent(event: TripEvent) {
        val newState = reduce(_uiState.value, event)
        _uiState.value = newState
    }

    private fun reduce(state: TripUiState, event: TripEvent): TripUiState {
        return when (event) {
            is TripEvent.DriverLocationUpdated -> state.copy(
                driver = state.driver?.copy(location = event.location)
            )
            is TripEvent.PriceSurgeUpdated -> state.copy(surgePrice = event.price)
            is TripEvent.ChatMessageReceived -> state.copy(
                unreadChatCount = state.unreadChatCount + 1
            )
            TripEvent.RatingDismissed -> state.copy(showRatingDialog = false)
            is TripEvent.ShowToast -> {
                viewModelScope.launch { _effects.emit(TripEffect.ShowToast(event.message)) }
                state
            }
        }
    }
}

data class TripUiState(
    val isLoading: Boolean = false,
    val driver: Driver? = null,
    val route: Route? = null,
    val surgePrice: BigDecimal? = null,
    val paymentMethod: PaymentMethod? = null,
    val promoCode: String? = null,
    val orderStatus: OrderStatus = OrderStatus.IDLE,
    val etaMinutes: Int? = null,
    val unreadChatCount: Int = 0,
    val safetyModeEnabled: Boolean = false,
    val coRiders: List<Rider> = emptyList(),
    val vehicleModel: String? = null,
    val showRatingDialog: Boolean = false,
    val errorMessage: String? = null
)

sealed class TripEvent {
    data class DriverLocationUpdated(val location: LatLng) : TripEvent()
    data class PriceSurgeUpdated(val price: BigDecimal) : TripEvent()
    data class ChatMessageReceived(val message: String) : TripEvent()
    data class ShowToast(val message: String) : TripEvent()
    object RatingDismissed : TripEvent()
}

sealed class TripEffect {
    data class ShowToast(val message: String) : TripEffect()
    data class NavigateTo(val route: String) : TripEffect()
}

// 占位类型
data class Driver(val id: String, val name: String, val location: LatLng?)
data class Route(val polyline: String)
data class PaymentMethod(val id: String, val name: String)
data class Rider(val id: String, val name: String)
data class LatLng(val lat: Double, val lng: Double)
enum class OrderStatus { IDLE, SEARCHING, ON_TRIP, COMPLETED }
