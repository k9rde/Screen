package com.example.recorder

import com.example.model.RecordingStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class RecordingSavedEvent(
    val isClip: Boolean,
    val fileName: String,
    val durationMs: Long
)

object ScreenRecordStateHolder {
    private val _status = MutableStateFlow<RecordingStatus>(RecordingStatus.Idle)
    val status = _status.asStateFlow()

    private val _savedEvents = MutableSharedFlow<RecordingSavedEvent>(extraBufferCapacity = 4)
    val savedEvents = _savedEvents.asSharedFlow()

    fun updateStatus(newStatus: RecordingStatus) {
        _status.value = newStatus
    }

    fun emitSaved(event: RecordingSavedEvent) {
        _savedEvents.tryEmit(event)
    }
}
