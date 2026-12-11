package com.leliukh.labelmanager.backend.data

import com.leliukh.labelmanager.backend.domain.models.ActivityEvent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * A [BackendStore] that tells which labels got new activity events.
 *
 * The signal is sent after the transaction is stored, so whoever reacts to it finds the events; a
 * transaction that is rolled back sends none. Sending never waits for the listeners.
 *
 * @param store keeps the state
 */
internal class SignalingBackendStore(private val store: BackendStore) : BackendStore {

    private val mutableNewActivity =
        MutableSharedFlow<Set<String>>(extraBufferCapacity = Channel.UNLIMITED)

    /** Ids of the labels with new events, once per transaction that created any. */
    val newActivity: SharedFlow<Set<String>> = mutableNewActivity.asSharedFlow()

    override suspend fun <T> read(block: StoreReader.() -> T): T = store.read(block)

    /** The ids are collected anew on every run of the block: a database may repeat it. */
    override suspend fun <T> write(block: StoreWriter.() -> T): T {
        var labelIds = emptySet<String>()
        val result =
            store.write {
                val writer = RecordingWriter(this)
                writer.block().also { labelIds = writer.labelIds }
            }
        if (labelIds.isNotEmpty()) mutableNewActivity.tryEmit(labelIds)
        return result
    }

    private class RecordingWriter(private val writer: StoreWriter) : StoreWriter by writer {

        val labelIds = mutableSetOf<String>()

        override fun saveActivity(event: ActivityEvent) {
            writer.saveActivity(event)
            labelIds += event.labelId
        }
    }
}
