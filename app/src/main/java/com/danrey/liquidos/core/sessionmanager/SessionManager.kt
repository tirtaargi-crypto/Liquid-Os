package com.danrey.liquidos.core.sessionmanager

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.danrey.liquidos.engine.overlay.LiquidService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SessionState {
    data object Idle : SessionState
    /** [activeLabel] is non-null only while a selected app is in front and glass is showing. */
    data class Running(val activePackage: String?, val activeLabel: String?) : SessionState
}

/** Single source of truth for the engine lifecycle; the service publishes, the UI observes. */
object SessionManager {
    private val _state = MutableStateFlow<SessionState>(SessionState.Idle)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun start(context: Context) {
        ContextCompat.startForegroundService(
            context, Intent(context, LiquidService::class.java).setAction(LiquidService.ACTION_START)
        )
    }

    fun stop(context: Context) {
        if (_state.value is SessionState.Running) {
            context.startService(Intent(context, LiquidService::class.java).setAction(LiquidService.ACTION_STOP))
        }
    }

    fun publish(state: SessionState) { _state.value = state }
}
