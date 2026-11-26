package com.cf.vidya.shared.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.logging.SIMPLE
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Lenient: new fields the backend adds later won't crash the app. */
val ApiJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/**
 * The one HTTP client for the whole app (it reuses connections).
 * [enableLogging] prints requests and responses to Logcat (search "HttpClient");
 * debug builds only, since bodies contain phone numbers and tokens.
 * [engine] is for tests (a fake server); the app uses the platform default (OkHttp on Android).
 * [auth] installs login-token handling (see installBearerAuth); left out, requests go without a token.
 */
fun createHttpClient(
    enableLogging: Boolean,
    engine: HttpClientEngine? = null,
    auth: (HttpClientConfig<*>.() -> Unit)? = null,
): HttpClient {
    val config: HttpClientConfig<*>.() -> Unit = {
        configure(enableLogging)
        auth?.invoke(this)
    }
    return if (engine != null) HttpClient(engine, config) else HttpClient(config)
}

private fun HttpClientConfig<*>.configure(enableLogging: Boolean) {
    // Don't throw on 4xx/5xx: apiCall reads the error envelope instead.
    expectSuccess = false

    install(ContentNegotiation) { json(ApiJson) }
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000
        requestTimeoutMillis = 15_000
    }
    if (enableLogging) {
        install(Logging) {
            logger = Logger.SIMPLE
            level = LogLevel.BODY
        }
    }
    defaultRequest {
        // Paths in the Api classes have no leading "/", so they're added after /api/v1/.
        url(ApiConfig.BASE_URL + ApiConfig.API_PATH)
        contentType(ContentType.Application.Json)
    }
}
