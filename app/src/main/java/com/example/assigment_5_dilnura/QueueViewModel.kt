package com.example.assigment_5_dilnura

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class OrderItem(
    val id: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class QueueUiState(
    val isProcessing: Boolean = false,
    val queueCount: Int = 0,
    val maxCapacity: Int = 25,
    val totalProduced: Int = 0,
    val totalProcessed: Int = 0,
    val lastProcessedId: Int? = null,
    val recentOrders: List<OrderItem> = emptyList()
) {
    val progressRatio: Float
        get() = (queueCount.toFloat() / maxCapacity.toFloat()).coerceAtLeast(0f)

    val isOverflow: Boolean
        get() = queueCount >= maxCapacity
}

class QueueViewModel(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(QueueUiState())
    val uiState: StateFlow<QueueUiState> = _uiState.asStateFlow()

    private val orderChannel = Channel<OrderItem>(Channel.UNLIMITED)
    private var orderCounter = 1000

    private var producerJob: Job? = null
    private var consumerJob: Job? = null

    init {
        startProducer()
        startConsumer()
    }

    fun toggleProcessing() {
        _uiState.update { currentState ->
            currentState.copy(isProcessing = !currentState.isProcessing)
        }
    }

    fun startProcessing() {
        _uiState.update { it.copy(isProcessing = true) }
    }

    fun pauseProcessing() {
        _uiState.update { it.copy(isProcessing = false) }
    }

    fun resetQueue() {
        while (orderChannel.tryReceive().isSuccess) {
            // Drain remaining items in channel
        }
        _uiState.update {
            QueueUiState(
                isProcessing = false,
                queueCount = 0,
                maxCapacity = 25,
                totalProduced = 0,
                totalProcessed = 0,
                lastProcessedId = null,
                recentOrders = emptyList()
            )
        }
    }

    private fun startProducer() {
        producerJob?.cancel()
        producerJob = viewModelScope.launch(dispatcher) {
            while (true) {
                delay(250) // Fixed delay of 250ms
                orderCounter++
                val newOrder = OrderItem(id = orderCounter)
                orderChannel.send(newOrder)

                _uiState.update { state ->
                    val updatedList = (state.recentOrders + newOrder).takeLast(10)
                    state.copy(
                        queueCount = state.queueCount + 1,
                        totalProduced = state.totalProduced + 1,
                        recentOrders = updatedList
                    )
                }
            }
        }
    }

    private fun startConsumer() {
        consumerJob?.cancel()
        consumerJob = viewModelScope.launch(dispatcher) {
            while (true) {
                if (_uiState.value.isProcessing) {
                    // Receive from channel
                    val order = orderChannel.receive()
                    // Random delay between 100 ms and 250 ms
                    val processingDelay = Random.nextLong(100, 250)
                    delay(processingDelay)

                    _uiState.update { state ->
                        val newCount = (state.queueCount - 1).coerceAtLeast(0)
                        val updatedList = state.recentOrders.filterNot { it.id == order.id }
                        state.copy(
                            queueCount = newCount,
                            totalProcessed = state.totalProcessed + 1,
                            lastProcessedId = order.id,
                            recentOrders = updatedList
                        )
                    }
                } else {
                    // Suspends briefly when paused to allow state changes without consuming
                    delay(50)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        producerJob?.cancel()
        consumerJob?.cancel()
        orderChannel.close()
    }
}
