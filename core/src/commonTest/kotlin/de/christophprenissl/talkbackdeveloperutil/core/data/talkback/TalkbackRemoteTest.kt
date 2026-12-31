package de.christophprenissl.talkbackdeveloperutil.core.data.talkback

import de.christophprenissl.talkbackdeveloperutil.core.data.adb.AdbClient
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessResult
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CheckedState
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandEffect
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.NodeBounds
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScreenSnapshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.Screenshot
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScrollPosition
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackCommand
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

private class ScriptedRunner(private val stdout: String, private val exitCode: Int = 0) : ProcessRunner {
    val commands = mutableListOf<List<String>>()
    override suspend fun run(command: List<String>, timeoutMillis: Long): ProcessResult {
        commands += command
        return ProcessResult(exitCode, stdout, "")
    }
}

class TalkbackRemoteTest {
    private fun remote(stdout: String, exitCode: Int = 0): Pair<TalkbackRemote, ScriptedRunner> {
        val runner = ScriptedRunner(stdout, exitCode)
        return TalkbackRemote(AdbClient(runner, serial = "emu")) to runner
    }

    @Test
    fun sendsBroadcastWithWireName() = runTest {
        val [remote, runner] = remote("Broadcast completed: result=-1, data=\"ok\"")
        val result = remote.send(TalkbackCommand.PreviousContainer)

        assertEquals(Outcome.Success(null), result)
        assertEquals(
            listOf("adb", "-s", "emu", "shell", "cmd activity broadcast -a com.android.talkback.remote.COMMAND --es command previous_container"),
            runner.commands.single(),
        )
    }

    @Test
    fun replySaysWhetherTheCommandWasPerformed() = runTest {
        assertEquals(
            Outcome.Success(true),
            remote("Broadcast completed: result=-1, data=\"performed=true\"").first.send(TalkbackCommand.Activate),
        )
        assertEquals(
            Outcome.Success(false),
            remote("Broadcast completed: result=-1, data=\"performed=false\"").first.send(TalkbackCommand.Activate),
        )
    }

    @Test
    fun screenIsReadFromTheBroadcastReply() = runTest {
        val reply = """{"density":2.5,"bounds":[0,0,100,200],"canScrollForward":true,"nodes":[{"descendantText":"Card","selected":true}]}"""
        val [remote, runner] = remote("Broadcast completed: result=-1, data=\"$reply\"")

        val expected = ScreenSnapshot(
            nodes = listOf(FocusedNode(descendantText = "Card", isSelected = true)),
            density = 2.5f,
            bounds = NodeBounds(0, 0, 100, 200),
            canScrollForward = true,
        )
        assertEquals(Outcome.Success(expected), remote.screen())
        assertTrue(runner.commands.single().last().endsWith("--es command screen_nodes"))
    }

    @Test
    fun screenOfAnOlderDeveloperTalkbackAsksForAnUpdate() = runTest {
        val outcome = remote("Broadcast completed: result=1, data=\"unknown command, available: [next]\"").first.screen()

        assertIs<Outcome.Failure>(outcome)
        assertTrue(outcome.message.startsWith("Update the developer TalkBack"))
    }

    @Test
    fun emptyScreenReplyFails() = runTest {
        assertIs<Outcome.Failure>(remote("Broadcast completed: result=-1, data=\"\"").first.screen())
    }

    @Test
    fun screenshotReturnsTheEncodedImage() = runTest {
        assertEquals(Outcome.Success(Screenshot("cG5n")), remote("cG5n\n").first.screenshot())
        assertIs<Outcome.Failure>(remote("").first.screenshot())
    }

    @Test
    fun eventsAreReadAfterTheLastClearMarkerWithTheirTime() = runTest {
        val [remote, _] = remote(
            """
            12-31 13:00:00.100 I/TalkbackRemote( 1): {"event":"speech","text":"Old"}
            12-31 13:00:01.100 I/TalkbackRemote( 1): __talkback_events_cleared__
            12-31 13:00:02.100 I/TalkbackRemote( 1): {"event":"speech","text":"New"}
            """.trimIndent(),
        )

        assertEquals(listOf(LoggedEvent(TalkbackEvent.Speech("New"), "13:00:02.100")), remote.events())
    }

    @Test
    fun clearingEventsKeepsTheDeviceLog() = runTest {
        val [remote, runner] = remote("")

        remote.clearEvents()

        assertEquals("log -p i -t TalkbackRemote __talkback_events_cleared__", runner.commands.single().last())
    }

    @Test
    fun muteAndUnmuteUseTheirOwnBroadcastNames() = runTest {
        val [remote, runner] = remote("Broadcast completed: result=-1, data=\"ok\"")

        assertEquals(Outcome.Success(Unit), remote.setSpeechMuted(true))
        assertEquals(Outcome.Success(Unit), remote.setSpeechMuted(false))

        assertEquals(
            listOf("mute_speech", "unmute_speech"),
            runner.commands.map { it.last().substringAfterLast("--es command ") },
        )
    }

    @Test
    fun speechStateReplyDecidesWhetherSpeechIsMuted() = runTest {
        assertTrue(remote("Broadcast completed: result=-1, data=\"muted=true\"").first.speechMuted())
        assertFalse(remote("Broadcast completed: result=-1, data=\"muted=false\"").first.speechMuted())
    }

    @Test
    fun olderDeveloperTalkbackWithoutSpeechStateCountsAsNotMuted() = runTest {
        assertFalse(remote("Broadcast completed: result=1, data=\"unknown command\"").first.speechMuted())
    }

    @Test
    fun focusedNodeIsReadFromTheBroadcastReply() = runTest {
        val reply = """{"class":"android.widget.Button","ancestorIds":["pay","checkout"],"contentDescription":"Say \"hi\""}"""
        val [remote, runner] = remote("Broadcast completed: result=-1, data=\"$reply\"")

        val expected = FocusedNode(
            className = "android.widget.Button",
            ancestorIds = listOf("pay", "checkout"),
            contentDescription = "Say \"hi\"",
        )
        assertEquals(Outcome.Success(expected), remote.focusedNode(ancestorDepth = 5))
        assertTrue(runner.commands.single().last().endsWith("--es command focused_node --ei ancestor_depth 5"))
    }

    @Test
    fun emptyReplyMeansNothingHasFocus() = runTest {
        val [remote, _] = remote("Broadcast completed: result=-1, data=\"\"")

        assertEquals(Outcome.Success(null), remote.focusedNode(ancestorDepth = 1))
    }

    @Test
    fun noReceiverMeansDeveloperTalkbackIsNotRunning() = runTest {
        val [remote, _] = remote("Broadcast completed: result=0")
        val result = remote.send(TalkbackCommand.Next)
        assertIs<Outcome.Failure>(result)
        assertTrue(result.message.contains("enable its accessibility service"))
    }

    @Test
    fun rejectedCommandSurfacesReceiverMessage() = runTest {
        val [remote, _] = remote("Broadcast completed: result=1, data=\"unknown command\"")
        assertEquals(Outcome.Failure("unknown command"), remote.send(TalkbackCommand.Next))
    }

    @Test
    fun adbFailureSurfaces() = runTest {
        val [remote, _] = remote("", exitCode = 1)
        assertIs<Outcome.Failure>(remote.send(TalkbackCommand.Next))
    }

    @Test
    fun parsesLogcatEvents() {
        val logcat = """
            --------- beginning of main
            I/TalkbackRemote(12280): {"event":"command","name":"next"}
            I/TalkbackRemote(12280): {"event":"speech","text":"Gmail, \"quoted\""}
            I/TalkbackRemote(12280): {"event":"rejected","name":"bogus"}
            I/TalkbackRemote(12280): not json {
            I/TalkbackRemote(12280): {"event":"other"}
        """.trimIndent()

        assertEquals(
            listOf(
                TalkbackEvent.CommandHandled("next"),
                TalkbackEvent.Speech("Gmail, \"quoted\""),
                TalkbackEvent.CommandRejected("bogus"),
            ),
            RemoteEventParser.parseLogcat(logcat),
        )
    }

    @Test
    fun parsesHintsResultsAndEffectsAndSkipsQueries() {
        val logcat = """
            {"event":"started","name":"activate"}
            {"event":"command","name":"activate","performed":false}
            {"event":"command","name":"speech_state"}
            {"event":"command","name":"focused_node"}
            {"event":"speech","text":"Double-tap to activate","hint":true}
            {"event":"clicked"}
            {"event":"scrolled"}
            {"event":"scrolled","from":2,"to":8,"count":40}
            {"event":"window","package":"com.example","title":"Details"}
        """.trimIndent()

        assertEquals(
            listOf(
                TalkbackEvent.CommandStarted("activate"),
                TalkbackEvent.CommandHandled("activate", performed = false),
                TalkbackEvent.Speech("Double-tap to activate", isHint = true),
                TalkbackEvent.EffectObserved(CommandEffect.Clicked),
                TalkbackEvent.EffectObserved(CommandEffect.Scrolled()),
                TalkbackEvent.EffectObserved(CommandEffect.Scrolled(ScrollPosition(3, 9, 40))),
                TalkbackEvent.EffectObserved(CommandEffect.WindowChanged("Details")),
            ),
            RemoteEventParser.parseLogcat(logcat),
        )
    }

    @Test
    fun parsesTheFocusedNode() {
        val line = """I/TalkbackRemote(1): {"event":"focus","package":"com.example","class":"android.widget.Switch",""" +
            """"ancestorIds":["gift_wrap","checkout"],"contentDescription":"Gift wrap","bounds":[0,844,1440,1096],""" +
            """"clickable":true,"heading":false,"enabled":true,"checked":0}"""

        val expected = FocusedNode(
            packageName = "com.example",
            className = "android.widget.Switch",
            ancestorIds = listOf("gift_wrap", "checkout"),
            contentDescription = "Gift wrap",
            bounds = NodeBounds(0, 844, 1440, 1096),
            isClickable = true,
            checkedState = CheckedState.Unchecked,
        )
        assertEquals(
            RemoteEventParser.parseLogcat(line),
            listOf<TalkbackEvent>(TalkbackEvent.Focus(expected))
        )
    }

    @Test
    fun parsesEveryCheckedStateAndIgnoresUnknownOnes() {
        fun checkedStateFor(wireValue: Int): CheckedState? {
            val line = """I/TalkbackRemote(1): {"event":"focus","checked":$wireValue}"""
            return (RemoteEventParser.parseLogcat(line).single() as TalkbackEvent.Focus).node.checkedState
        }

        assertEquals(
            listOf(CheckedState.Unchecked, CheckedState.Checked, CheckedState.PartiallyChecked, null),
            (0..3).map(::checkedStateFor),
        )
    }

    @Test
    fun parsesPasswordFieldsAndIgnoresUnknownFields() {
        val line = """I/TalkbackRemote(1): {"event":"focus","text":"***","isPassword":true,"addedLater":"value"}"""

        assertEquals(
            RemoteEventParser.parseLogcat(line),
            listOf<TalkbackEvent>(TalkbackEvent.Focus(FocusedNode(text = "***", isPassword = true))),
        )
    }

    @Test
    fun unreadableFocusEventDoesNotStopTheFollowingEvents() {
        val logcat = """
            I/TalkbackRemote(1): {"event":"focus","bounds":"wrong type"}
            I/TalkbackRemote(1): {"event":"speech","text":"Pay"}
        """.trimIndent()

        assertEquals(listOf<TalkbackEvent>(TalkbackEvent.Speech("Pay")), RemoteEventParser.parseLogcat(logcat))
    }

    @Test
    fun focusWithoutDetailsStillParses() {
        val line = """I/TalkbackRemote(1): {"event":"focus","bounds":[1,2]}"""

        assertEquals(
            RemoteEventParser.parseLogcat(line),
            listOf<TalkbackEvent>(TalkbackEvent.Focus(FocusedNode()))
        )
    }
}
