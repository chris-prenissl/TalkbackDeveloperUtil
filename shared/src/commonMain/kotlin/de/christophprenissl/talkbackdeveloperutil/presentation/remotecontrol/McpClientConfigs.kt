package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import kotlin.io.encoding.Base64

private const val SERVER_NAME = "talkback"
private const val CLAUDE_CODE_ID = "claude-code"
private const val CLAUDE_DESKTOP_ID = "claude-desktop"
private const val CURSOR_ID = "cursor"
private const val VS_CODE_ID = "vscode"
private const val WINDSURF_ID = "windsurf"
private const val GEMINI_CLI_ID = "gemini-cli"
private const val CODEX_ID = "codex"
private const val PROJECT_MCP_JSON_ID = "mcp-json"
private const val CURSOR_DEEP_LINK = "cursor://anysphere.cursor-deeplink/mcp/install"
private const val VS_CODE_DEEP_LINK = "vscode:mcp/install"
private const val HEX_DIGITS = "0123456789ABCDEF"

data class McpClient(
    val id: String,
    val name: String,
    val location: String,
    val snippet: String,
    val deepLink: String? = null,
)

object McpClientConfigs {
    fun forLauncher(launcherPath: String): List<McpClient> = listOf(
        McpClient(
            id = CLAUDE_CODE_ID,
            name = "Claude Code",
            location = "Run in a terminal",
            snippet = "claude mcp add --scope user $SERVER_NAME -- ${shellQuoted(launcherPath)}",
        ),
        McpClient(
            id = CLAUDE_DESKTOP_ID,
            name = "Claude Desktop",
            location = "~/Library/Application Support/Claude/claude_desktop_config.json",
            snippet = mcpServersJson(launcherPath, withType = false),
        ),
        McpClient(
            id = CURSOR_ID,
            name = "Cursor",
            location = "~/.cursor/mcp.json",
            snippet = mcpServersJson(launcherPath, withType = false),
            deepLink = cursorDeepLink(launcherPath),
        ),
        McpClient(
            id = VS_CODE_ID,
            name = "VS Code (Copilot)",
            location = ".vscode/mcp.json or MCP: Open User Configuration",
            snippet = vsCodeJson(launcherPath),
            deepLink = vsCodeDeepLink(launcherPath),
        ),
        McpClient(
            id = WINDSURF_ID,
            name = "Windsurf",
            location = "~/.codeium/windsurf/mcp_config.json",
            snippet = mcpServersJson(launcherPath, withType = false),
        ),
        McpClient(
            id = GEMINI_CLI_ID,
            name = "Gemini CLI",
            location = "~/.gemini/settings.json",
            snippet = mcpServersJson(launcherPath, withType = false),
        ),
        McpClient(
            id = CODEX_ID,
            name = "Codex CLI",
            location = "~/.codex/config.toml",
            snippet = codexToml(launcherPath),
        ),
        McpClient(
            id = PROJECT_MCP_JSON_ID,
            name = "Project .mcp.json",
            location = ".mcp.json in a project root (Claude Code and other clients)",
            snippet = mcpServersJson(launcherPath, withType = true),
        ),
    )

    private fun mcpServersJson(launcherPath: String, withType: Boolean): String {
        val type = if (withType) "\n      \"type\": \"stdio\"," else ""
        return """
            |{
            |  "mcpServers": {
            |    "$SERVER_NAME": {$type
            |      "command": "${escaped(launcherPath)}",
            |      "args": []
            |    }
            |  }
            |}
        """.trimMargin()
    }

    private fun vsCodeJson(launcherPath: String): String = """
        |{
        |  "servers": {
        |    "$SERVER_NAME": {
        |      "type": "stdio",
        |      "command": "${escaped(launcherPath)}",
        |      "args": []
        |    }
        |  }
        |}
    """.trimMargin()

    private fun codexToml(launcherPath: String): String = """
        |[mcp_servers.$SERVER_NAME]
        |command = "${escaped(launcherPath)}"
        |args = []
    """.trimMargin()

    private fun cursorDeepLink(launcherPath: String): String {
        val config = """{"command":"${escaped(launcherPath)}","args":[]}"""
        val encodedConfig = Base64.Default.encode(config.encodeToByteArray())
        return "$CURSOR_DEEP_LINK?name=$SERVER_NAME&config=${percentEncoded(encodedConfig)}"
    }

    private fun vsCodeDeepLink(launcherPath: String): String {
        val server = """{"name":"$SERVER_NAME","command":"${escaped(launcherPath)}","args":[]}"""
        return "$VS_CODE_DEEP_LINK?${percentEncoded(server)}"
    }

    private fun escaped(text: String): String = text.replace("\\", "\\\\").replace("\"", "\\\"")

    private fun shellQuoted(text: String): String = "'" + text.replace("'", "'\\''") + "'"

    private fun percentEncoded(text: String): String = buildString {
        for (byte in text.encodeToByteArray()) {
            val code = byte.toInt() and 0xFF
            val character = code.toChar()
            if (character in 'A'..'Z' || character in 'a'..'z' || character in '0'..'9' || character in "-._~") {
                append(character)
            } else {
                append('%').append(HEX_DIGITS[code shr 4]).append(HEX_DIGITS[code and 0xF])
            }
        }
    }
}
