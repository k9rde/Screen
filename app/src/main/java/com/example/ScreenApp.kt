package com.example

import android.app.Application
import android.content.Intent
import android.os.Process
import kotlin.system.exitProcess

class ScreenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val intent = Intent(this, CrashRecoveryActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(CrashRecoveryActivity.EXTRA_ERROR_MESSAGE, throwable.localizedMessage ?: throwable.javaClass.simpleName)
                }
                startActivity(intent)
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }.onFailure {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
}
