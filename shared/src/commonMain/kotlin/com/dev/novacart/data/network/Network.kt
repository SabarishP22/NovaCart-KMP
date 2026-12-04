package com.dev.novacart.data.network

import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json

/**
 * Creates the shared Ktor client with JSON content negotiation. Each platform supplies
 * its engine (OkHttp-free Android engine, Darwin on iOS). The demo catalog is served by
 * a local data source; this client is the seam for a real commerce API and is also
 * used by Coil to load product photos.
 */
expect fun createHttpClient(json: Json): HttpClient
