package com.fitplan.app.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RestState(val endAt: Long, val totalSec: Int, val label: String)

/** Rest timer shared by the workout UI and [RestTimerService] (which keeps it alive with the screen off). */
object RestTimer {
    private val _state = MutableStateFlow<RestState?>(null)
    val state: StateFlow<RestState?> = _state.asStateFlow()

    fun start(context: Context, seconds: Int, label: String) {
        val s = RestState(System.currentTimeMillis() + seconds * 1000L, seconds, label)
        _state.value = s
        val i = Intent(context, RestTimerService::class.java).setAction(RestTimerService.ACTION_START)
        runCatching { ContextCompat.startForegroundService(context, i) }
    }

    fun add(context: Context, deltaSec: Int) {
        val s = _state.value ?: return
        val end = (s.endAt + deltaSec * 1000L).coerceAtLeast(System.currentTimeMillis() + 1000)
        _state.value = s.copy(endAt = end, totalSec = (s.totalSec + deltaSec).coerceAtLeast(1))
        val i = Intent(context, RestTimerService::class.java).setAction(RestTimerService.ACTION_START)
        runCatching { ContextCompat.startForegroundService(context, i) }
    }

    fun stop(context: Context) {
        _state.value = null
        runCatching { context.startService(Intent(context, RestTimerService::class.java).setAction(RestTimerService.ACTION_STOP)) }
    }

    internal fun clear() {
        _state.value = null
    }
}
