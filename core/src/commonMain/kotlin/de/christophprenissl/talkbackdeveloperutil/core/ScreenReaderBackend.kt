package de.christophprenissl.talkbackdeveloperutil.core

enum class Capability { Navigate, Activate, Back, Home, Scroll, TouchExplore, TypeText }

sealed interface CommandResult {
    data class Success(val detail: String? = null) : CommandResult
    data class Failure(val message: String) : CommandResult
    data class Unsupported(val reason: String) : CommandResult
}

interface ScreenReaderBackend {
    val name: String
    val capabilities: Set<Capability>

    suspend fun send(command: ScreenReaderCommand): CommandResult
}
