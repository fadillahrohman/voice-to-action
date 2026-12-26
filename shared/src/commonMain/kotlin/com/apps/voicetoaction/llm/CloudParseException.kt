package com.apps.voicetoaction.llm

/** Thrown when the cloud parser cannot produce a usable result. Never contains the API key. */
class CloudParseException(
    message: String,
    val retryable: Boolean = false,
    cause: Throwable? = null,
) : Exception(message, cause)
