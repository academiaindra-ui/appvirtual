package com.example.telegramadmin.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateDetectorTest {

    @Test
    fun `arranca en estado inactivo`() {
        val detector = StateDetector()
        assertEquals(ProcessState.Idle, detector.detect())
    }

    @Test
    fun `transiciona correctamente a conectado`() {
        val detector = StateDetector()
        detector.onConnecting()
        assertEquals(ProcessState.Connecting, detector.detect())

        detector.onConnected("mi_bot")
        val state = detector.detect() as ProcessState.Connected
        assertEquals("mi_bot", state.botUsername)
    }

    @Test
    fun `transitionTo devuelve el estado anterior`() {
        val detector = StateDetector()
        detector.onPolling()
        val previous = detector.transitionTo(ProcessState.EvaluatingRules)
        assertEquals(ProcessState.Polling, previous)
        assertEquals(ProcessState.EvaluatingRules, detector.detect())
    }

    @Test
    fun `onError guarda el motivo`() {
        val detector = StateDetector()
        detector.onError("sin conexión")
        val state = detector.detect() as ProcessState.Error
        assertTrue(state.reason.contains("sin conexión"))
    }
}
