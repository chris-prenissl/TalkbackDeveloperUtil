package de.christophprenissl.talkbackdeveloperutil.mcp

import org.koin.dsl.module

val mcpModule = module {
    single { TalkbackTools(get(), get(), get(), get(), get(), get()) }
}
