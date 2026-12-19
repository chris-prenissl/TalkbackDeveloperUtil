package de.christophprenissl.talkbackdeveloperutil.presentation.remotecontrol

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class McpClientConfigsTest {
    private val launcher = "/Users/me/.talkback/talkback-mcp/bin/talkback-mcp"
    private val clients = McpClientConfigs.forLauncher(launcher)

    private fun client(id: String) = clients.single { it.id == id }

    @Test
    fun coversTheCommonAiTools() {
        assertEquals(
            listOf("claude-code", "claude-desktop", "cursor", "vscode", "windsurf", "gemini-cli", "codex", "mcp-json"),
            clients.map { it.id },
        )
    }

    @Test
    fun claudeCodeUsesTheAddCommandWithQuotedPath() {
        assertEquals("claude mcp add --scope user talkback -- '$launcher'", client("claude-code").snippet)
    }

    @Test
    fun mcpServersJsonPointsAtTheLauncher() {
        val expected = """
            |{
            |  "mcpServers": {
            |    "talkback": {
            |      "command": "$launcher",
            |      "args": []
            |    }
            |  }
            |}
        """.trimMargin()
        assertEquals(expected, client("cursor").snippet)
        assertEquals(expected, client("claude-desktop").snippet)
        assertEquals(expected, client("windsurf").snippet)
        assertEquals(expected, client("gemini-cli").snippet)
    }

    @Test
    fun projectMcpJsonDeclaresStdio() {
        assertTrue(client("mcp-json").snippet.contains("\"type\": \"stdio\""))
    }

    @Test
    fun vsCodeUsesServersKey() {
        val snippet = client("vscode").snippet
        assertTrue(snippet.startsWith("{\n  \"servers\""))
        assertTrue(snippet.contains("\"command\": \"$launcher\""))
    }

    @Test
    fun codexUsesToml() {
        assertEquals("[mcp_servers.talkback]\ncommand = \"$launcher\"\nargs = []", client("codex").snippet)
    }

    @Test
    fun cursorDeepLinkCarriesBase64Config() {
        val link = assertNotNull(client("cursor").deepLink)
        assertTrue(link.startsWith("cursor://anysphere.cursor-deeplink/mcp/install?name=talkback&config="))
        val encoded = link.substringAfter("config=").replace("%3D", "=").replace("%2B", "+").replace("%2F", "/")
        assertEquals("""{"command":"$launcher","args":[]}""", Base64.Default.decode(encoded).decodeToString())
    }

    @Test
    fun vsCodeDeepLinkIsPercentEncodedJson() {
        val link = assertNotNull(client("vscode").deepLink)
        assertTrue(link.startsWith("vscode:mcp/install?%7B%22name%22%3A%22talkback%22"))
        val query = link.substringAfter('?')
        assertFalse(query.contains('"'))
        assertFalse(query.contains(' '))
    }

    @Test
    fun onlyCursorAndVsCodeHaveDeepLinks() {
        assertEquals(listOf("cursor", "vscode"), clients.filter { it.deepLink != null }.map { it.id })
        assertNull(client("codex").deepLink)
    }

    @Test
    fun specialCharactersInThePathAreEscaped() {
        val tricky = McpClientConfigs.forLauncher("/a b/it's \"x\"/launcher")
        assertTrue(tricky.single { it.id == "cursor" }.snippet.contains("\"command\": \"/a b/it's \\\"x\\\"/launcher\""))
        assertTrue(tricky.single { it.id == "claude-code" }.snippet.endsWith("'/a b/it'\\''s \"x\"/launcher'"))
    }
}
