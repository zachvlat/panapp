package com.zachvlat.panapp.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

@OptIn(ExperimentalSerializationApi::class)
val AppJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
}

/** @param engine only for tests; otherwise Ktor picks the platform's own */
fun createHttpClient(engine: HttpClientEngine? = null): HttpClient {
    val config: HttpClientConfig<*>.() -> Unit = {
        expectSuccess = true
        install(ContentNegotiation) {
            json(AppJson)
            // raw.githubusercontent.com serves JSON as text/plain.
            json(AppJson, ContentType.Text.Plain)
        }
        install(HttpTimeout) { requestTimeoutMillis = 15_000 }
        install(HttpRequestRetry) { retryOnException(maxRetries = 1) }
    }
    return if (engine == null) HttpClient(config) else HttpClient(engine, config)
}
