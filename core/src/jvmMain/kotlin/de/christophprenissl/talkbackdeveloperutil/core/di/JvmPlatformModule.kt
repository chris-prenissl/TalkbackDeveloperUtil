package de.christophprenissl.talkbackdeveloperutil.core.di

import de.christophprenissl.talkbackdeveloperutil.core.data.mcp.BundledMcpServerInstaller
import de.christophprenissl.talkbackdeveloperutil.core.data.process.JvmProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import de.christophprenissl.talkbackdeveloperutil.core.data.settings.PreferencesSettingsRepository
import de.christophprenissl.talkbackdeveloperutil.core.data.talkback.BundledDeveloperApkSource
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.DeveloperApkSource
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.McpServerInstaller
import de.christophprenissl.talkbackdeveloperutil.core.domain.repository.SettingsRepository
import org.koin.dsl.binds
import org.koin.dsl.module

val jvmPlatformModule = module {
    single { JvmProcessRunner() } binds arrayOf(ProcessRunner::class, ProcessStreamer::class)
    single<SettingsRepository> { PreferencesSettingsRepository() }
    single<DeveloperApkSource> { BundledDeveloperApkSource(get()) }
    single<McpServerInstaller> { BundledMcpServerInstaller() }
}
