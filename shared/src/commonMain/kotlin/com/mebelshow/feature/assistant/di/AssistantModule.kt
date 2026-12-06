package com.mebelshow.feature.assistant.di

import com.mebelshow.feature.assistant.domain.AssistantRepository
import com.mebelshow.feature.assistant.infrastructure.KtorAssistantRepository
import com.mebelshow.feature.assistant.presentation.AssistantViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val assistantModule = module {
    single<AssistantRepository> { KtorAssistantRepository(get()) }
    viewModelOf(::AssistantViewModel)
}
