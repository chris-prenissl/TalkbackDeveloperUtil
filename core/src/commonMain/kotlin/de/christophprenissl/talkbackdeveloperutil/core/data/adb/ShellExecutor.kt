package de.christophprenissl.talkbackdeveloperutil.core.data.adb

import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult

interface ShellExecutor {
    suspend fun shell(command: String, timeoutMillis: Long = 10_000): ProcessResult
}
