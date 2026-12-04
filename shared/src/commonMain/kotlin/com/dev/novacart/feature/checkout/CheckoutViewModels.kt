package com.dev.novacart.feature.checkout

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.core.util.formatShortDate
import com.dev.novacart.core.util.newId
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AddressErrors
import com.dev.novacart.domain.model.CheckoutSummary
import com.dev.novacart.domain.model.DeliveryOption
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.PaymentMethod
import com.dev.novacart.domain.model.PlaceOrderResult
import com.dev.novacart.domain.repository.TimeSource
import com.dev.novacart.domain.usecase.ApplyCouponUseCase
import com.dev.novacart.domain.usecase.CheckoutDraftUseCase
import com.dev.novacart.domain.usecase.ManageAddressesUseCase
import com.dev.novacart.domain.usecase.ObserveCheckoutSummaryUseCase
import com.dev.novacart.domain.usecase.ObserveOrdersUseCase
import com.dev.novacart.domain.usecase.ObserveProfileUseCase
import com.dev.novacart.domain.usecase.PlaceOrderUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Step 1 state: saved addresses and the selected one. */
data class AddressSelectionUiState(val addresses: List<Address> = emptyList(), val selectedId: String? = null)

/** Step 1: choose where the order goes. Pre-selects the default address. */
class AddressSelectionViewModel(
    addresses: ManageAddressesUseCase,
    private val draft: CheckoutDraftUseCase,
) : NovaViewModel() {
    val state: StateFlow<AddressSelectionUiState> = combine(addresses(), draft()) { list, current ->
        val selected = current.addressId?.takeIf { id -> list.any { it.id == id } } ?: (list.firstOrNull { it.isDefault } ?: list.firstOrNull())?.id
        AddressSelectionUiState(list, selected)
    }.stateInVm(AddressSelectionUiState())

    /** Selects an address. */
    fun select(id: String) = draft.selectAddress(id)

    /** Persists the visible default into the draft before moving on. */
    fun confirm(): Boolean {
        val id = state.value.selectedId ?: return false
        draft.selectAddress(id)
        return true
    }
}

/** Address form state. */
data class AddressFormState(
    val label: String = "Home",
    val name: String = "",
    val phone: String = "",
    val line1: String = "",
    val line2: String = "",
    val city: String = "",
    val region: String = "",
    val postal: String = "",
    val makeDefault: Boolean = false,
    val errors: AddressErrors = AddressErrors(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val isNew: Boolean = true,
)

/** Add or edit an address, optionally selecting it for checkout. */
class AddressEditorViewModel(
    private val addressId: String,
    private val selectForCheckout: Boolean,
    private val addresses: ManageAddressesUseCase,
    profile: ObserveProfileUseCase,
) : NovaViewModel() {
    private val existing = addresses.find(addressId)
    private val _state = MutableStateFlow(
        existing?.let {
            AddressFormState(it.label, it.fullName, it.phone, it.line1, it.line2, it.city, it.state, it.postalCode, it.isDefault, isNew = false)
        } ?: AddressFormState(name = profile().value?.takeIf { !it.guest }?.name.orEmpty(), phone = profile().value?.phone.orEmpty()),
    )
    val state: StateFlow<AddressFormState> = _state.asStateFlow()

    /** Applies an edit from the form. */
    fun edit(transform: (AddressFormState) -> AddressFormState) = _state.update { transform(it).copy(errors = AddressErrors()) }

    /** Validates and saves; the screen closes when [AddressFormState.saved] flips to true. */
    fun save() {
        val form = _state.value
        if (form.saving) return
        val address = Address(
            id = existing?.id ?: newId("addr"),
            label = form.label.ifBlank { "Home" },
            fullName = form.name,
            phone = form.phone,
            line1 = form.line1,
            line2 = form.line2,
            city = form.city,
            state = form.region,
            postalCode = form.postal,
            isDefault = form.makeDefault,
        )
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val errors = addresses.save(address, selectForCheckout)
            _state.update { it.copy(saving = false, errors = errors, saved = errors.valid) }
        }
    }
}

/** A delivery option with its concrete arrival date. */
data class DeliveryChoice(val option: DeliveryOption, val arrives: String)

/** Step 2 state. */
data class DeliveryUiState(val choices: List<DeliveryChoice> = emptyList(), val selectedId: String = "standard")

/** Step 2: choose delivery speed; each option shows its arrival date. */
class DeliveryViewModel(private val draft: CheckoutDraftUseCase, time: TimeSource) : NovaViewModel() {
    private val choices = draft.deliveryOptions().map { option ->
        DeliveryChoice(option, formatShortDate(time.now() + option.days * 24L * 60 * 60 * 1000))
    }

    val state: StateFlow<DeliveryUiState> = draft().map { current -> DeliveryUiState(choices, current.deliveryId) }.stateInVm(DeliveryUiState(choices))

    /** Selects a delivery speed. */
    fun select(id: String) = draft.selectDelivery(id)
}

/** Step 3 state. */
data class PaymentUiState(val methods: List<PaymentMethod> = emptyList(), val selectedId: String = "sim_card")

/** Step 3: choose a (simulated) payment method. */
class PaymentViewModel(private val draft: CheckoutDraftUseCase) : NovaViewModel() {
    val state: StateFlow<PaymentUiState> = draft().map { current -> PaymentUiState(draft.paymentMethods(), current.paymentId) }.stateInVm(PaymentUiState(draft.paymentMethods()))

    /** Selects a payment method. */
    fun select(id: String) = draft.selectPayment(id)
}

/** Step 4 state. */
data class ReviewUiState(
    val summary: CheckoutSummary = CheckoutSummary(),
    val placing: Boolean = false,
    val error: String? = null,
)

/** Step 4: review, apply a coupon, acknowledge the simulation and place the order. */
class ReviewViewModel(
    observeSummary: ObserveCheckoutSummaryUseCase,
    private val draft: CheckoutDraftUseCase,
    private val coupons: ApplyCouponUseCase,
    private val placeOrder: PlaceOrderUseCase,
) : NovaViewModel() {
    private val placing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    val state: StateFlow<ReviewUiState> = combine(observeSummary(), placing, error) { summary, busy, message ->
        ReviewUiState(summary, busy, message)
    }.stateInVm(ReviewUiState())

    /** Updates the promo text field. */
    fun onPromo(value: String) = coupons.onInput(value)

    /** Applies the typed promo code. */
    fun applyPromo() = coupons.applyInput()

    /** Removes the applied promo. */
    fun clearPromo() = coupons.clear()

    /** Records the simulated-payment acknowledgement. */
    fun acknowledge(value: Boolean) {
        error.value = null
        draft.acknowledge(value)
    }

    /** Places the order and reports the new order id through [onSuccess]. */
    fun place(onSuccess: (String) -> Unit) {
        if (placing.value) return
        viewModelScope.launch {
            placing.value = true
            error.value = null
            when (val result = placeOrder()) {
                is PlaceOrderResult.Success -> onSuccess(result.order.id)
                is PlaceOrderResult.Failure -> error.value = result.message
            }
            placing.value = false
        }
    }
}

/** Confirmation screen state. */
data class ConfirmationUiState(val order: Order? = null)

/** Loads the order that was just placed. */
class ConfirmationViewModel(orderId: String, orders: ObserveOrdersUseCase) : NovaViewModel() {
    val state: StateFlow<ConfirmationUiState> = orders.one(orderId).map { order -> ConfirmationUiState(order) }.stateInVm(ConfirmationUiState(orders().value.firstOrNull { it.id == orderId }))
}
