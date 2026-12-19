package de.christophprenissl.talkbackdeveloperutil.core.di

import de.christophprenissl.talkbackdeveloperutil.core.data.process.JvmProcessRunner
import de.christophprenissl.talkbackdeveloperutil.core.data.process.ProcessRunner
import org.koin.dsl.module

val jvmProcessModule = module {
    single<ProcessRunner> { JvmProcessRunner() }
}
