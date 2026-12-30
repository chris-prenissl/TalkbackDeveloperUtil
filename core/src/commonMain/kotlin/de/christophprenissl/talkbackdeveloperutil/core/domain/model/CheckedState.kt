package de.christophprenissl.talkbackdeveloperutil.core.domain.model

enum class CheckedState(val wireValue: Int, val label: String) {
    Unchecked(0, "false"),
    Checked(1, "true"),
    PartiallyChecked(2, "partial");

    companion object {
        fun fromWireValue(wireValue: Int): CheckedState? = entries.firstOrNull { it.wireValue == wireValue }
    }
}
