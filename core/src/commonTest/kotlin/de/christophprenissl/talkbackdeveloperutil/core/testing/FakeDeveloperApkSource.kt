package de.christophprenissl.talkbackdeveloperutil.core.testing

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeveloperApkSource

class FakeDeveloperApkSource(var outcome: Outcome<String> = Outcome.Success("/bundled.apk")) : DeveloperApkSource {
    override suspend fun localPath(): Outcome<String> = outcome
}
