package com.nyx.assistant.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AssistantUiStateTest {

    @Test
    fun defaultStateIsIdleAndHasNoError() {
        val state = AssistantUiState()

        assertEquals(AssistantPhase.IDLE, state.phase)
        assertEquals("", state.transcript)
        assertEquals("", state.response)
        assertEquals(null, state.errorMessage)
        assertFalse(state.isOnline)
    }
}
