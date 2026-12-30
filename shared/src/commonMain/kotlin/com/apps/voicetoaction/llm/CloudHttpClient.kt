package com.apps.voicetoaction.llm

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout

/** HTTP client for production use: 15 s request timeout, 10 s connect timeout. */
fun createCloudHttpClient(): HttpClient = HttpClient {
    install(HttpTimeout) {
        connectTimeoutMillis = 10_000L
        requestTimeoutMillis = 15_000L
    }
}
