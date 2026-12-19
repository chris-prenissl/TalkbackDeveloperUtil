package de.christophprenissl.talkbackdeveloperutil.core.testing

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.McpServerStatus
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.McpServerInstaller

class FakeMcpServerInstaller(var installed: Boolean = false) : McpServerInstaller {
    var failure: String? = null
    var installCount = 0

    override fun status() = McpServerStatus(LAUNCHER_PATH, installed)

    override suspend fun install(): Outcome<McpServerStatus> {
        installCount++
        failure?.let { return Outcome.Failure(it) }
        installed = true
        return Outcome.Success(status())
    }

    companion object {
        const val LAUNCHER_PATH = "/home/me/.talkback/talkback-mcp/bin/talkback-mcp"
    }
}
