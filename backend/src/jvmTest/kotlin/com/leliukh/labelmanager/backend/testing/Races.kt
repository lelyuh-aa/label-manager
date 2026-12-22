package com.leliukh.labelmanager.backend.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

/**
 * Starts two blocks at the same moment on different threads and waits for both.
 *
 * @param first one block
 * @param second the other block
 * @return the outcome of each block
 */
suspend fun <A, B> race(
    first: suspend () -> A,
    second: suspend () -> B,
): Pair<Result<A>, Result<B>> =
    withContext(Dispatchers.Default) {
        val a = async { runCatching { first() } }
        val b = async { runCatching { second() } }
        a.await() to b.await()
    }

/**
 * Starts blocks at the same moment on different threads and waits for all of them.
 *
 * @param blocks the blocks
 * @return the outcome of each block, in the order of [blocks]
 */
suspend fun <T> raceAll(blocks: List<suspend () -> T>): List<Result<T>> =
    withContext(Dispatchers.Default) {
        blocks.map { block -> async { runCatching { block() } } }.awaitAll()
    }
