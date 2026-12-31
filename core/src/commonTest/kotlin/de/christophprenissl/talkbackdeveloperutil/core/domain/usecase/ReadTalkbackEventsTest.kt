package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.CommandEffect
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.LoggedEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.ScrollPosition
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEvent
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.TalkbackEventType
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadTalkbackEventsTest {
    private val speech = LoggedEvent(TalkbackEvent.Speech("Search"))
    private val hint = LoggedEvent(TalkbackEvent.Speech("Double-tap to activate", isHint = true))
    private val firstScroll = LoggedEvent(TalkbackEvent.EffectObserved(CommandEffect.Scrolled()))
    private val lastScroll =
        LoggedEvent(TalkbackEvent.EffectObserved(CommandEffect.Scrolled(ScrollPosition(3, 9, 40))))

    private fun TestScope.talkback() = FakeTalkbackRepository(backgroundScope).apply {
        events = listOf(speech, hint, firstScroll, lastScroll)
    }

    private fun useCase(talkback: FakeTalkbackRepository) =
        ReadTalkbackEvents(ResolveDevice(FakeDeviceRepository(listOf(readyDevice("emu")))), talkback)

    @Test
    fun repeatedScrollsCollapseToTheLast() = runTest {
        assertEquals(Outcome.Success(listOf(speech, hint, lastScroll)), useCase(talkback())())
    }

    @Test
    fun keepsOnlyTheRequestedTypes() = runTest {
        assertEquals(
            Outcome.Success(listOf(speech)),
            useCase(talkback())(types = setOf(TalkbackEventType.Speech)),
        )
    }

    @Test
    fun limitKeepsTheNewestEvents() = runTest {
        assertEquals(Outcome.Success(listOf(lastScroll)), useCase(talkback())(limit = 1))
    }

    @Test
    fun clearHappensAfterReading() = runTest {
        val talkback = talkback()

        useCase(talkback)(clear = true)

        assertEquals(listOf("clearEvents emu"), talkback.calls)
    }
}
