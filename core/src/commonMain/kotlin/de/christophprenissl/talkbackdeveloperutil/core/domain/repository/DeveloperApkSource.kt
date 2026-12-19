package de.christophprenissl.talkbackdeveloperutil.core.domain.repository

import de.christophprenissl.talkbackdeveloperutil.core.domain.Outcome

interface DeveloperApkSource {
    suspend fun localPath(): Outcome<String>
}
