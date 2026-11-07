package com.careerassistant.core.common.dispatchers

import javax.inject.Qualifier

/**
 * Qualifier for injecting coroutine dispatchers so that production code never
 * references [kotlinx.coroutines.Dispatchers] directly and tests can swap them.
 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class Dispatcher(val dispatcher: AppDispatcher)

enum class AppDispatcher {
    Default,
    IO,
}
