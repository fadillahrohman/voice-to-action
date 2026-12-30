package com.apps.voicetoaction.llm

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout

/** HTTP client for production use: 15 s request timeout and 10 s connect timeout by default. */
fun createCloudHttpClient(requestTimeoutMs: Long = 15_000L): HttpClient = HttpClient {
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000L
        requestTimeoutMillis = requestTimeoutMs
        socketTimeoutMillis = requestTimeoutMs
    }
}
