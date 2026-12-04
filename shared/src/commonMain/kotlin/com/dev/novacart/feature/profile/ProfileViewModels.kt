package com.dev.novacart.feature.profile

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AuthResult
import com.dev.novacart.domain.model.NotificationItem
import com.dev.novacart.domain.model.ThemeMode
import com.dev.novacart.domain.model.UserPreferences
import com.dev.novacart.domain.model.UserProfile
import com.dev.novacart.domain.usecase.ManageAddressesUseCase
import com.dev.novacart.domain.usecase.ManageProfileUseCase
import com.dev.novacart.domain.usecase.NotificationsUseCase
import com.dev.novacart.domain.usecase.ObserveOrdersUseCase
import com.dev.novacart.domain.usecase.ObserveProfileUseCase
import com.dev.novacart.domain.usecase.ObserveRecentlyViewedUseCase
import com.dev.novacart.domain.usecase.ObserveWishlistUseCase
import com.dev.novacart.domain.usecase.PreferencesUseCase
import com.dev.novacart.domain.usecase.SubmitSupportTicketUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Inline profile edit form. */
data class ProfileForm(val editing: Boolean = false, val name: String = "", val phone: String = "", val error: String? = null)

/** Profile tab state. */
data class ProfileUiState(
    val profile: UserProfile? = null,
    val orders: Int = 0,
    val wishlist: Int = 0,
    val unread: Int = 0,
    val form: ProfileForm = ProfileForm(),
)

/** Profile header, stats, inline edit and sign-out. */
class ProfileViewModel(
    observeProfile: ObserveProfileUseCase,
    orders: ObserveOrdersUseCase,
    wishlist: ObserveWishlistUseCase,
    notifications: NotificationsUseCase,
    private val manageProfile: ManageProfileUseCase,
) : NovaViewModel() {
    private val form = MutableStateFlow(ProfileForm())

    val state: StateFlow<ProfileUiState> = combine(
        observeProfile(),
        orders(),
        wishlist(),
        notifications.unreadCount(),
        form,
    ) { profile, orderList, saved, unread, currentForm ->
        ProfileUiState(profile, orderList.size, saved.size, unread, currentForm)
    }.stateInVm(ProfileUiState())

    /** Opens the edit form pre-filled with the current profile. */
    fun startEditing() {
        val profile = state.value.profile
        form.value = ProfileForm(editing = true, name = profile?.name.orEmpty(), phone = profile?.phone.orEmpty())
    }

    /** Closes the form without saving. */
    fun cancelEditing() {
        form.value = ProfileForm()
    }

    /** Updates the name field. */
    fun onName(value: String) = form.update { it.copy(name = value, error = null) }

    /** Updates the phone field. */
    fun onPhone(value: String) = form.update { it.copy(phone = value.filter { c -> c.isDigit() }.take(10), error = null) }

    /** Saves the form. */
    fun save() {
        val current = form.value
        viewModelScope.launch {
            when (val result = manageProfile.update(current.name, current.phone)) {
                AuthResult.Success -> {
                    form.value = ProfileForm()
                    showMessage("Profile saved.")
                }
                is AuthResult.Failure -> form.update { it.copy(error = result.message) }
            }
        }
    }

    /** Signs out. */
    fun signOut() {
        viewModelScope.launch { manageProfile.signOut() }
    }
}

/** Address book. */
class SavedAddressesViewModel(private val addresses: ManageAddressesUseCase) : NovaViewModel() {
    val state: StateFlow<List<Address>> = addresses().stateInVm(addresses().value)

    /** Deletes an address with Undo. */
    fun delete(address: Address) {
        viewModelScope.launch {
            addresses.delete(address.id)
            showMessage("${address.label} address removed.", "Undo") {
                viewModelScope.launch { addresses.save(address, selectForCheckout = false) }
            }
        }
    }

    /** Makes an address the default. */
    fun makeDefault(address: Address) {
        viewModelScope.launch {
            addresses.makeDefault(address.id)
            showMessage("${address.label} is now your default address.")
        }
    }
}

/** Settings state. */
data class SettingsUiState(val preferences: UserPreferences = UserPreferences(), val historyCount: Int = 0)

/** Theme, alerts and privacy controls. */
class SettingsViewModel(
    private val preferences: PreferencesUseCase,
    private val recentlyViewed: ObserveRecentlyViewedUseCase,
) : NovaViewModel() {
    val state: StateFlow<SettingsUiState> = combine(preferences(), recentlyViewed()) { prefs, history ->
        SettingsUiState(prefs, history.size)
    }.stateInVm(SettingsUiState(preferences().value))

    /** Persists the theme. */
    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { preferences.setTheme(mode) }
    }

    /** Persists notification toggles. */
    fun setNotifications(enabled: Boolean, orders: Boolean, offers: Boolean) {
        viewModelScope.launch { preferences.setNotifications(enabled, orders, offers) }
    }

    /** Clears search history. */
    fun clearSearches() {
        viewModelScope.launch {
            preferences.clearRecentSearches()
            showMessage("Search history cleared.")
        }
    }

    /** Clears browsing history. */
    fun clearHistory() {
        viewModelScope.launch {
            recentlyViewed.clear()
            showMessage("Recently viewed cleared.")
        }
    }
}

/** Notification inbox. */
class NotificationsViewModel(private val notifications: NotificationsUseCase, preferences: PreferencesUseCase) : NovaViewModel() {
    val items: StateFlow<List<NotificationItem>> = notifications().stateInVm(emptyList())
    val alertsPaused: StateFlow<Boolean> = preferences().map { !it.notificationsEnabled }.stateInVm(false)

    /** Marks one notification as read. */
    fun markRead(id: String) {
        viewModelScope.launch { notifications.markRead(id) }
    }

    /** Marks every notification as read. */
    fun markAll() {
        viewModelScope.launch { notifications.markAllRead() }
    }
}

/** Help screen state. */
data class HelpUiState(val message: String = "", val tickets: List<String> = emptyList(), val result: String? = null)

/** FAQ and a local support form. */
class HelpViewModel(
    private val submitTicket: SubmitSupportTicketUseCase,
    preferences: PreferencesUseCase,
) : NovaViewModel() {
    private val draft = MutableStateFlow(HelpUiState())

    val state: StateFlow<HelpUiState> = combine(draft, preferences()) { current, prefs ->
        current.copy(tickets = prefs.supportTickets)
    }.stateInVm(HelpUiState())

    /** Frequently asked questions. */
    val faqs: List<Pair<String, String>> = listOf(
        "Is payment real?" to "No. Checkout uses a simulated gateway. Card numbers are never collected and nothing is charged.",
        "How do coupons work?" to "Open Offers from the bag or product page. Eligible codes apply at checkout; one code per order.",
        "Can I cancel an order?" to "Yes, until it ships. Open the order and tap Cancel order.",
        "How does tracking work?" to "This demo advances each order one stage every few minutes so you can watch the timeline move.",
        "Where is my data?" to "Bag, wishlist, addresses, reviews and orders live in a local SQLDelight database on this device.",
        "How do I use the demo?" to "Sign in with avery@novacart.app and password studio.",
    )

    /** Updates the message field. */
    fun onMessage(value: String) = draft.update { it.copy(message = value, result = null) }

    /** Saves the message as a local ticket. */
    fun submit() {
        viewModelScope.launch {
            val reference = submitTicket(draft.value.message)
            draft.update {
                if (reference == null) {
                    it.copy(result = "Add a few more words so we know what you need.")
                } else {
                    it.copy(message = "", result = "Saved as $reference. This demo doesn’t send it to a live inbox.")
                }
            }
        }
    }
}
