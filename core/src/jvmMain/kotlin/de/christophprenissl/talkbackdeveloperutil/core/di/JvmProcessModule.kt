package de.christophprenissl.talkbackdeveloperutil.core.di

import de.christophprenissl.talkbackdeveloperutil.core.data.process.JvmProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessStreamer
import org.koin.dsl.binds
import org.koin.dsl.module

val jvmProcessModule = module {
    single { JvmProcessRunner() } binds arrayOf(ProcessRunner::class, ProcessStreamer::class)
}
