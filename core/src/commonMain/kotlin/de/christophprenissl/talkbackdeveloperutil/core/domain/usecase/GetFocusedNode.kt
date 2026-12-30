package de.christophprenissl.talkbackdeveloperutil.core.domain.usecase

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.flatMap
import de.christophprenissl.talkbackdeveloperutil.core.domain.model.FocusedNode
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.TalkbackRepository

class GetFocusedNode(
    private val resolveDevice: ResolveDevice,
    private val talkbackRepository: TalkbackRepository,
) {
    companion object {
        const val DEFAULT_ANCESTOR_DEPTH = 1
        const val MAX_ANCESTOR_DEPTH = 50
    }

    suspend operator fun invoke(
        serial: String? = null,
        ancestorDepth: Int = DEFAULT_ANCESTOR_DEPTH,
    ): Outcome<FocusedNode?> =
        resolveDevice(serial).flatMap { resolvedSerial ->
            talkbackRepository.focusedNode(resolvedSerial, ancestorDepth.coerceIn(0, MAX_ANCESTOR_DEPTH))
        }
}
