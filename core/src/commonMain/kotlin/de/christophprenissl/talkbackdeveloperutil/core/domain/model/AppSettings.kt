package de.christophprenissl.talkbackdeveloperutil.core.domain.model

data class AppSettings(
    val showTalkbackLog: Boolean = true,
    val apkPathOverride: String = "",
)
