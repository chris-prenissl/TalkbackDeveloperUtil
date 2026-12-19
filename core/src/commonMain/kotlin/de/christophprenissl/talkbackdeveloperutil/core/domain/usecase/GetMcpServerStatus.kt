package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.model.McpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.McpServerInstaller

class GetMcpServerStatus(private val installer: McpServerInstaller) {
    operator fun invoke(): McpServerStatus = installer.status()
}
