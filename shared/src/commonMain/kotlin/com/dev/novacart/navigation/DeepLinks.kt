package com.dev.novacart.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Cross-platform deep-link inbox. Android (intent data) and iOS (`onOpenURL`) both
 * call [handleDeepLink]; the main scaffold consumes the pending route once the
 * shopper is signed in, so links opened from a cold start are never lost.
 *
 * Supported links:
 * - `novacart://product/{id}`
 * - `novacart://category/{id}`
 * - `novacart://order/{id}`
 * - `novacart://offers`, `novacart://cart`, `novacart://search?q=linen`
 */
object DeepLinkBus {
    private val _pending = MutableStateFlow<Any?>(null)

    /** The route waiting to be opened, or null. */
    val pending: StateFlow<Any?> = _pending.asStateFlow()

    /** Parses [url] and stores the resulting route; unknown links are ignored. */
    fun handle(url: String) {
        parse(url)?.let { _pending.value = it }
    }

    /** Clears the pending route after navigation. */
    fun consume() {
        _pending.value = null
    }

    /** Maps a `novacart://` URL to a navigation route. */
    fun parse(url: String): Any? {
        if (!url.startsWith("novacart://")) return null
        val rest = url.removePrefix("novacart://")
        val path = rest.substringBefore('?').trimEnd('/')
        val query = rest.substringAfter('?', "")
        val host = path.substringBefore('/')
        val id = path.substringAfter('/', "")
        return when (host) {
            "product" -> id.takeIf { it.isNotBlank() }?.let { ProductRoute(it) }
            "category" -> id.takeIf { it.isNotBlank() }?.let { ListingRoute(categoryId = it, title = it.replaceFirstChar { c -> c.uppercase() }) }
            "order" -> id.takeIf { it.isNotBlank() }?.let { OrderDetailsRoute(it) }
            "offers" -> OffersRoute
            "cart" -> CartRoute
            "search" -> query.split('&').firstOrNull { it.startsWith("q=") }?.removePrefix("q=")
                ?.takeIf { it.isNotBlank() }?.let { SearchResultsRoute(it.replace('+', ' ')) } ?: SearchRoute
            else -> null
        }
    }
}

/** Entry point for platform hosts. On iOS this is `DeepLinksKt.handleDeepLink(url:)`. */
fun handleDeepLink(url: String) = DeepLinkBus.handle(url)
