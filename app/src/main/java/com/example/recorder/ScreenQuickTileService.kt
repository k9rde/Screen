package com.example.recorder

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.model.RecordingStatus

class ScreenQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val current = ScreenRecordStateHolder.status.value
        when (current) {
            is RecordingStatus.Recording -> {
                val stopIntent = Intent(this, ScreenRecordService::class.java).apply {
                    action = ScreenRecordService.ACTION_STOP_RECORD
                }
                startService(stopIntent)
            }
            is RecordingStatus.ReplayActive -> {
                val saveIntent = Intent(this, ScreenRecordService::class.java).apply {
                    action = ScreenRecordService.ACTION_SAVE_CLIP
                }
                startService(saveIntent)
            }
            else -> {
                val launchIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_TRIGGER_RECORD, true)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val pi = PendingIntent.getActivity(
                        this,
                        99,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    startActivityAndCollapse(pi)
                } else {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(launchIntent)
                }
            }
        }
        refreshTileState()
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        when (ScreenRecordStateHolder.status.value) {
            is RecordingStatus.Recording -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "إيقاف التسجيل"
            }
            is RecordingStatus.ReplayActive -> {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "حفظ المقطع"
            }
            else -> {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "تسجيل الشاشة"
            }
        }
        tile.updateTile()
    }
}
