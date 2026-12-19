package de.christophprenissl.talkbackdeveloperutil.core.domain.repository

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.McpServerStatus

interface McpServerInstaller {
    fun status(): McpServerStatus

    suspend fun install(): Outcome<McpServerStatus>
}
