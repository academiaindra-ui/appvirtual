package com.example.telegramadmin.engine

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Publica los [EngineEvent] que produce el motor para que la pantalla de
 * monitoreo los consuma en tiempo real.
 *
 * Usa un buffer acotado con [BufferOverflow.DROP_OLDEST]: si nadie está
 * observando (por ejemplo, la app está en segundo plano) los eventos más
 * viejos se descartan en vez de acumularse en memoria o bloquear al motor
 * esperando que alguien los consuma. El registro persistente y confiable
 * de la actividad sigue siendo Room (vía [ActivityLogger]); este bus es
 * solo para la experiencia en vivo del panel de monitoreo.
 */
class EngineEventBus {

    private val _events = MutableSharedFlow<EngineEvent>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val events: SharedFlow<EngineEvent> = _events.asSharedFlow()

    fun publish(event: EngineEvent) {
        _events.tryEmit(event)
    }
}
