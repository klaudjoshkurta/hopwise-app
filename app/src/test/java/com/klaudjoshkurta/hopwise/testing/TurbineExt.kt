package com.klaudjoshkurta.hopwise.testing

import app.cash.turbine.ReceiveTurbine

/**
 * StateFlow conflates fast updates, so tests wait for the state they care about instead of
 * asserting every intermediate emission.
 */
suspend inline fun <T, reified R : T> ReceiveTurbine<T>.awaitItemOfType(): R {
    while (true) {
        val item = awaitItem()
        if (item is R) return item
    }
}

suspend fun <T> ReceiveTurbine<T>.awaitItemMatching(predicate: (T) -> Boolean): T {
    while (true) {
        val item = awaitItem()
        if (predicate(item)) return item
    }
}
