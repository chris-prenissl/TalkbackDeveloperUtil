package de.christophprenissl.talkbackdeveloperutil

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
