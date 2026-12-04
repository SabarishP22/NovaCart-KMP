package com.dev.novacart.feature.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.NavRow
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaCard
import com.dev.novacart.core.designsystem.NovaChip
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTextField
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.core.designsystem.SectionLabel
import com.dev.novacart.core.designsystem.SettingSwitch
import com.dev.novacart.core.designsystem.components.ExpandableRow
import com.dev.novacart.core.designsystem.components.SwipeToDelete
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.presentation.CollectMessages
import com.dev.novacart.domain.model.ThemeMode

/** Navigation callbacks from the profile tab. */
data class ProfileActions(
    val onOrders: () -> Unit,
    val onWishlist: () -> Unit,
    val onRecentlyViewed: () -> Unit,
    val onOffers: () -> Unit,
    val onAddresses: () -> Unit,
    val onNotifications: () -> Unit,
    val onSettings: () -> Unit,
    val onHelp: () -> Unit,
)

/** Profile tab: gradient header with animated stats, inline edit and account menu. */
@Composable
fun ProfileScreen(actions: ProfileActions, contentPadding: PaddingValues, viewModel: ProfileViewModel) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    var confirmSignOut by remember { mutableStateOf(false) }
    val profile = state.profile
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).imePadding()) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(NovaSpace.lg)
                .clip(NovaShape.xl)
                .background(Brush.linearGradient(listOf(NovaTheme.colors.inverse, NovaTheme.colors.accent.copy(alpha = 0.85f))))
                .padding(NovaSpace.lg)
                .enterRise(0),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Text(profile?.name?.firstOrNull()?.uppercase() ?: "N", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    }
                    Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
                        Text(profile?.name ?: "Guest", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            profile?.email?.ifBlank { "Shopping as a guest" } ?: "",
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (profile?.guest == false && !state.form.editing) {
                        Text(
                            "EDIT",
                            modifier = Modifier.clip(NovaShape.pill).clickable(onClick = viewModel::startEditing).border(1.dp, Color.White.copy(alpha = 0.5f), NovaShape.pill).padding(horizontal = 12.dp, vertical = 6.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = NovaSpace.lg), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Stat("Orders", state.orders, actions.onOrders)
                    Stat("Saved", state.wishlist, actions.onWishlist)
                    Stat("Unread", state.unread, actions.onNotifications)
                }
            }
        }
        AnimatedContent(
            targetState = state.form.editing,
            transitionSpec = { (fadeIn() + expandVertically()) togetherWith (fadeOut() + shrinkVertically()) },
            label = "edit-profile",
        ) { editing ->
            if (editing) {
                NovaCard(Modifier.padding(horizontal = NovaSpace.lg)) {
                    NovaTextField(state.form.name, viewModel::onName, "Name")
                    NovaTextField(state.form.phone, viewModel::onPhone, "Mobile", keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    state.form.error?.let { Text(it, color = NovaTheme.colors.danger) }
                    Row(Modifier.padding(top = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                        NovaButton("Cancel", viewModel::cancelEditing, style = NovaButtonStyle.Ghost, modifier = Modifier.weight(1f))
                        NovaButton("Save", viewModel::save, modifier = Modifier.weight(1f))
                    }
                }
            } else {
                Box(Modifier.size(0.dp))
            }
        }
        Column(Modifier.padding(horizontal = NovaSpace.lg)) {
            SectionLabel("Shopping", Modifier.padding(top = NovaSpace.md))
            NavRow("Your orders", NovaIcons.Truck, actions.onOrders, detail = "Track, cancel or buy again")
            NavRow("Wishlist", NovaIcons.Heart, actions.onWishlist, badge = state.wishlist)
            NavRow("Recently viewed", NovaIcons.Eye, actions.onRecentlyViewed)
            NavRow("Offers & coupons", NovaIcons.Tag, actions.onOffers)
            SectionLabel("Account", Modifier.padding(top = NovaSpace.lg))
            NavRow("Saved addresses", NovaIcons.Pin, actions.onAddresses)
            NavRow("Notifications", NovaIcons.Bell, actions.onNotifications, badge = state.unread)
            NavRow("Settings", NovaIcons.Settings, actions.onSettings, detail = "Theme, alerts, privacy")
            NavRow("Help & support", NovaIcons.Help, actions.onHelp)
            NovaButton("Sign out", { confirmSignOut = true }, style = NovaButtonStyle.Ghost, icon = NovaIcons.SignOut, modifier = Modifier.padding(vertical = NovaSpace.lg))
        }
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out?") },
            text = { Text("Your bag and wishlist stay on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    viewModel.signOut()
                }) { Text("Sign out") }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Stay") } },
            containerColor = NovaTheme.colors.surface,
        )
    }
}

/** A tappable stat whose number rolls to its new value whenever it changes. */
@Composable
private fun Stat(label: String, value: Int, onClick: () -> Unit) {
    val shown by animateIntAsState(value, if (NovaTheme.motion.reduced) tween(0) else tween(900), label = "stat")
    Column(Modifier.clip(NovaShape.md).clickable(onClick = onClick).padding(horizontal = NovaSpace.md, vertical = NovaSpace.xs), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$shown", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
    }
}

/** Address book with swipe-to-delete (undoable) and make-default. */
@Composable
fun SavedAddressesScreen(onBack: () -> Unit, onEdit: (String) -> Unit, onAdd: () -> Unit, viewModel: SavedAddressesViewModel) {
    val addresses by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Addresses", onBack = onBack)
        if (addresses.isEmpty()) {
            EmptyState("No addresses yet", "Save a home or studio address for checkout.", "Add address", onAdd, NovaIcons.Pin)
        } else {
            LazyColumn(contentPadding = PaddingValues(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                items(addresses, key = { it.id }) { address ->
                    SwipeToDelete(onDelete = { viewModel.delete(address) }, modifier = Modifier.animateItem()) {
                        NovaCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(NovaIcons.Pin, contentDescription = null, tint = NovaTheme.colors.accent)
                                Text(address.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = NovaSpace.xs).weight(1f))
                                if (address.isDefault) {
                                    Text("DEFAULT", style = MaterialTheme.typography.labelMedium, color = NovaTheme.colors.success, modifier = Modifier.background(NovaTheme.colors.success.copy(alpha = 0.12f), NovaShape.pill).padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            Text(address.fullName, modifier = Modifier.padding(top = NovaSpace.xs))
                            Text("${address.line1}${if (address.line2.isNotBlank()) ", ${address.line2}" else ""}, ${address.city} ${address.postalCode}", color = NovaTheme.colors.muted)
                            Text(address.phone, color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
                            Row(Modifier.padding(top = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                                NovaButton("Edit", { onEdit(address.id) }, style = NovaButtonStyle.Ghost, modifier = Modifier.weight(1f))
                                if (!address.isDefault) NovaButton("Set default", { viewModel.makeDefault(address) }, style = NovaButtonStyle.Ghost, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                item { NovaButton("Add address", onAdd, style = NovaButtonStyle.Secondary, icon = NovaIcons.Plus) }
                item { Text("Swipe left to remove an address.", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted) }
            }
        }
    }
}

/** Settings: appearance, alerts, privacy and app info. */
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    val prefs = state.preferences
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = NovaSpace.xxl)) {
        ScreenHeader("Settings", onBack = onBack)
        Column(Modifier.padding(NovaSpace.lg)) {
            SectionLabel("Appearance")
            Row(Modifier.padding(top = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    NovaChip(
                        when (mode) {
                            ThemeMode.System -> "System"
                            ThemeMode.Light -> "Light"
                            ThemeMode.Dark -> "Dark"
                        },
                        prefs.theme == mode,
                        { viewModel.setTheme(mode) },
                    )
                }
            }
            SectionLabel("Alerts", Modifier.padding(top = NovaSpace.xl))
            SettingSwitch("All notifications", prefs.notificationsEnabled, { viewModel.setNotifications(it, prefs.orderUpdates, prefs.offers) })
            SettingSwitch("Order updates", prefs.orderUpdates, { viewModel.setNotifications(prefs.notificationsEnabled, it, prefs.offers) }, detail = "Packing, shipping and delivery")
            SettingSwitch("Offers & drops", prefs.offers, { viewModel.setNotifications(prefs.notificationsEnabled, prefs.orderUpdates, it) }, detail = "Flash deals and new coupons")
            SectionLabel("Privacy", Modifier.padding(top = NovaSpace.xl))
            NavRow("Clear search history", NovaIcons.Search, viewModel::clearSearches, detail = "${prefs.recentSearches.size} saved searches")
            NavRow("Clear recently viewed", NovaIcons.Eye, viewModel::clearHistory, detail = "${state.historyCount} products")
            SectionLabel("About", Modifier.padding(top = NovaSpace.xl))
            Text("NovaCart ${AppInfo.VERSION} · Kotlin Multiplatform demo", color = NovaTheme.colors.muted, modifier = Modifier.padding(top = NovaSpace.xs))
            Text("Payments, accounts and delivery are simulated.", color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Build information shown in Settings. */
object AppInfo {
    const val VERSION = "2.0.0"
}

/** Inbox with unread highlighting; tapping a message marks it read. */
@Composable
fun NotificationsScreen(onBack: () -> Unit, viewModel: NotificationsViewModel) {
    val items by viewModel.items.collectAsState()
    val paused by viewModel.alertsPaused.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Notifications", onBack = onBack, end = {
            if (items.any { !it.read }) {
                Text(
                    "MARK ALL READ",
                    modifier = Modifier.padding(end = NovaSpace.md).clip(NovaShape.pill).clickable(onClick = viewModel::markAll).padding(NovaSpace.xs),
                    style = MaterialTheme.typography.labelLarge,
                    color = NovaTheme.colors.accent,
                )
            }
        })
        if (paused) {
            Text("Push alerts are paused in Settings. Messages still collect here.", modifier = Modifier.padding(horizontal = NovaSpace.lg), color = NovaTheme.colors.muted)
        }
        if (items.isEmpty()) {
            EmptyState("You’re caught up", "Order and offer updates will show here.", icon = NovaIcons.Bell)
        } else {
            LazyColumn(contentPadding = PaddingValues(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                itemsIndexed(items, key = { _, item -> item.notification.id }) { index, item ->
                    val background by animateColorAsState(if (item.read) NovaTheme.colors.surface else NovaTheme.colors.accentSoft, label = "notification")
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .enterRise(index)
                            .clip(NovaShape.md)
                            .background(background)
                            .clickable { viewModel.markRead(item.notification.id) }
                            .padding(NovaSpace.md),
                    ) {
                        Icon(
                            when (item.notification.kind) {
                                "order" -> NovaIcons.Truck
                                "offer" -> NovaIcons.Tag
                                else -> NovaIcons.Bolt
                            },
                            contentDescription = null,
                            tint = NovaTheme.colors.accent,
                        )
                        Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
                            Text(item.notification.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.notification.body, modifier = Modifier.padding(top = 4.dp))
                            Text(item.notification.timeLabel, color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                        }
                        if (!item.read) Box(Modifier.size(8.dp).clip(CircleShape).background(NovaTheme.colors.accent))
                    }
                }
            }
        }
    }
}

/** FAQ accordion and a local support form with previous ticket references. */
@Composable
fun HelpScreen(onBack: () -> Unit, viewModel: HelpViewModel) {
    val state by viewModel.state.collectAsState()
    var expanded by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(bottom = NovaSpace.xxl)) {
        ScreenHeader("Help & support", onBack = onBack)
        Column(Modifier.padding(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
            SectionLabel("Frequently asked")
            viewModel.faqs.forEach { (question, answer) ->
                ExpandableRow(question, expanded == question, { expanded = if (expanded == question) null else question }) {
                    Text(answer, color = NovaTheme.colors.muted)
                }
            }
            SectionLabel("Write to us", Modifier.padding(top = NovaSpace.lg))
            NovaTextField(state.message, viewModel::onMessage, "How can we help?", singleLine = false, minLines = 3)
            NovaButton("Send message", viewModel::submit, icon = NovaIcons.Check)
            state.result?.let { Text(it, color = NovaTheme.colors.ink) }
            if (state.tickets.isNotEmpty()) {
                SectionLabel("Your tickets", Modifier.padding(top = NovaSpace.lg))
                state.tickets.forEach { Text(it, color = NovaTheme.colors.muted) }
            }
        }
    }
}
