package com.careerassistant.core.testing

import app.cash.turbine.ReceiveTurbine

/**
 * Awaits the next item that is not transient. StateFlow conflates values, so whether a
 * short-lived state (e.g. Loading) is observed depends on dispatcher timing; tests should
 * assert on the state the screen settles in rather than on every intermediate value.
 */
suspend fun <T> ReceiveTurbine<T>.awaitSettledItem(isTransient: (T) -> Boolean): T {
    var item = awaitItem()
    while (isTransient(item)) item = awaitItem()
    return item
}
