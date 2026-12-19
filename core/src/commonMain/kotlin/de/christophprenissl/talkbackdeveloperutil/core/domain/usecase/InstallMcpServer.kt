package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.McpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.McpServerInstaller

class InstallMcpServer(private val installer: McpServerInstaller) {
    suspend operator fun invoke(): Outcome<McpServerStatus> = installer.install()
}
