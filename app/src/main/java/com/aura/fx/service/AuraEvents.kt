package com.aura.fx.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface AuraEvent {
    data class Notification(val pkg: String, val title: String, val text: String, val color: Int, val isCall: Boolean) : AuraEvent
    data class CallerName(val name: String) : AuraEvent
    data object ListenerConnected : AuraEvent
}

/** In-process bus between the notification listener and the effects service. */
object AuraEvents {
    private val _events = MutableSharedFlow<AuraEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<AuraEvent> = _events
    fun emit(e: AuraEvent) { _events.tryEmit(e) }

    /** Lets the volume-panel tile and gestures reach the running service. */
    val panelRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    /** Set when the panel was asked for before the service was listening; the service checks it on start. */
    @Volatile var pendingPanel = false

    /** Whether the service is running, for the home screen. */
    val serviceRunning = MutableStateFlow(false)
    val running: StateFlow<Boolean> = serviceRunning
}
