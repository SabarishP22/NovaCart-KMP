package com.dev.novacart.data.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Android uses the platform HttpURLConnection-based engine. */
actual fun createHttpClient(json: Json): HttpClient = HttpClient(Android) {
    install(ContentNegotiation) {
        json(json)
    }
}
