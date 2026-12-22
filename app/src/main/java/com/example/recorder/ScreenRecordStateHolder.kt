package com.example.recorder

import com.example.model.RecordingStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class RecordingSavedEvent(
    val isClip: Boolean,
    val fileName: String,
    val durationMs: Long,
    val bookmarksMs: List<Long> = emptyList()
)

object ScreenRecordStateHolder {
    private val _status = MutableStateFlow<RecordingStatus>(RecordingStatus.Idle)
    val status = _status.asStateFlow()

    private val _savedEvents = MutableSharedFlow<RecordingSavedEvent>(extraBufferCapacity = 4)
    val savedEvents = _savedEvents.asSharedFlow()

    private val _liveAudioLevel = MutableStateFlow(0f)
    val liveAudioLevel = _liveAudioLevel.asStateFlow()

    private val _activeBookmarks = MutableStateFlow<List<Long>>(emptyList())
    val activeBookmarks = _activeBookmarks.asStateFlow()

    private val _inkModeActive = MutableStateFlow(false)
    val inkModeActive = _inkModeActive.asStateFlow()

    fun updateStatus(newStatus: RecordingStatus) {
        _status.value = newStatus
        if (newStatus is RecordingStatus.Idle || newStatus is RecordingStatus.Error) {
            _liveAudioLevel.value = 0f
            _inkModeActive.value = false
        }
    }

    fun emitSaved(event: RecordingSavedEvent) {
        _savedEvents.tryEmit(event)
    }

    fun updateAudioLevel(level: Float) {
        _liveAudioLevel.value = level.coerceIn(0f, 1f)
    }

    fun clearActiveBookmarks() {
        _activeBookmarks.value = emptyList()
    }

    fun addActiveBookmark(elapsedMs: Long): List<Long> {
        val safeMs = elapsedMs.coerceAtLeast(0L)
        val current = _activeBookmarks.value
        if (current.lastOrNull()?.let { kotlin.math.abs(safeMs - it) < 600L } == true) {
            return current
        }
        val updated = (current + safeMs).takeLast(50)
        _activeBookmarks.value = updated
        return updated
    }

    fun setInkModeActive(active: Boolean) {
        _inkModeActive.value = active
    }
}
