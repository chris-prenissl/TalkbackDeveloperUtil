package de.christophprenissl.talkbackdeveloperutil.core.domain.model

data class Device(val serial: String, val model: String?, val state: String) {
    private companion object {
        const val READY_STATE = "device"
    }

    val isReady: Boolean get() = state == READY_STATE
}
