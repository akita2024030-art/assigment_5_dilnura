package com.example.assigment_5_dilnura

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueViewModelTest {

    @Test
    fun testInitialState() {
        val viewModel = QueueViewModel()
        val state = viewModel.uiState.value

        assertFalse(state.isProcessing)
        assertEquals(0, state.queueCount)
        assertEquals(25, state.maxCapacity)
        assertFalse(state.isOverflow)
        assertEquals(0f, state.progressRatio, 0.01f)
    }

    @Test
    fun testProducerAccumulatesInPauseMode() = runBlocking {
        val viewModel = QueueViewModel()
        // Wait for producer to emit at least 2 orders (250ms interval)
        kotlinx.coroutines.delay(650)

        val state = viewModel.uiState.value
        assertTrue("Queue should have accumulated items", state.queueCount >= 2)
        assertFalse("Consumer should be paused initially", state.isProcessing)
    }

    @Test
    fun testStartPauseToggle() {
        val viewModel = QueueViewModel()
        assertFalse(viewModel.uiState.value.isProcessing)

        viewModel.toggleProcessing()
        assertTrue(viewModel.uiState.value.isProcessing)

        viewModel.toggleProcessing()
        assertFalse(viewModel.uiState.value.isProcessing)
    }

    @Test
    fun testProgressRatioAndOverflowCalculation() {
        val stateNormal = QueueUiState(queueCount = 10, maxCapacity = 25)
        assertEquals(0.4f, stateNormal.progressRatio, 0.01f)
        assertFalse(stateNormal.isOverflow)

        val stateOverflow = QueueUiState(queueCount = 28, maxCapacity = 25)
        assertEquals(1.12f, stateOverflow.progressRatio, 0.01f)
        assertTrue(stateOverflow.isOverflow)
    }

    @Test
    fun testResetQueue() = runBlocking {
        val viewModel = QueueViewModel()
        kotlinx.coroutines.delay(600)
        assertTrue(viewModel.uiState.value.queueCount > 0)

        viewModel.resetQueue()
        val resetState = viewModel.uiState.value
        assertEquals(0, resetState.queueCount)
        assertEquals(0, resetState.totalProduced)
        assertEquals(0, resetState.totalProcessed)
        assertFalse(resetState.isProcessing)
        assertTrue(resetState.recentOrders.isEmpty())
    }
}
