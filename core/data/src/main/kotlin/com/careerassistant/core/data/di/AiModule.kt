package com.careerassistant.core.data.di

import com.careerassistant.core.data.ai.DefaultAiRepository
import com.careerassistant.core.data.ai.RetryPolicy
import com.careerassistant.core.data.ai.demo.DemoAiProvider
import com.careerassistant.core.domain.repository.AiRepository
import com.careerassistant.core.network.ai.AiConfig
import com.careerassistant.core.network.ai.AiProvider
import com.careerassistant.core.network.ai.ProxyAiProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Chooses the AI provider. This is the only place that knows which one is in use:
 * swapping it changes nothing in repositories, use cases or screens.
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class AiModule {

    @Binds
    @Singleton
    abstract fun bindAiRepository(impl: DefaultAiRepository): AiRepository

    companion object {
        @Provides
        @Singleton
        fun provideAiProvider(
            demo: Provider<DemoAiProvider>,
            proxy: Provider<ProxyAiProvider>,
        ): AiProvider = if (AiConfig.useProxy) proxy.get() else demo.get()

        @Provides
        fun provideRetryPolicy(): RetryPolicy = RetryPolicy()
    }
}
