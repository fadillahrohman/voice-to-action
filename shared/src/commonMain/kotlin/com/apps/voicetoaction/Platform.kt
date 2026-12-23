package com.apps.voicetoaction

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
