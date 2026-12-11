package com.example.assigment_5_dilnura

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OrderQueueScreen(
    viewModel: QueueViewModel = remember { QueueViewModel() }
) {
    val uiState by viewModel.uiState.collectAsState()

    val progressFraction = (uiState.queueCount.toFloat() / uiState.maxCapacity.toFloat()).coerceAtLeast(0f)
    val percentageInt = (progressFraction * 100).toInt()

    // Determine progress bar color based on percentage
    // 0 - 33% -> green
    // 34 - 66% -> yellow
    // 67 - 100% -> red
    // 100%+ -> overflow state
    val targetColor = when {
        uiState.isOverflow -> Color(0xFFD32F2F) // Red for Overflow
        percentageInt <= 33 -> Color(0xFF4CAF50) // Green
        percentageInt <= 66 -> Color(0xFFFFC107) // Yellow
        else -> Color(0xFFE53935)               // Red
    }

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "ProgressBarColor"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceAtMost(1f),
        animationSpec = tween(durationMillis = 300),
        label = "ProgressValue"
    )

    // Pulsing animation for Overflow state (100% capacity exceeded)
    val infiniteTransition = rememberInfiniteTransition(label = "OverflowAnimation")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // --- Header Section ---
            Text(
                text = "Order Queue Outpost",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            val descriptionText = if (!uiState.isProcessing) {
                "Press Play to start processing orders"
            } else {
                "Processing active: Consumer reading orders"
            }

            Text(
                text = descriptionText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))

            // --- Queue Progress Card & Overflow Visual ---
            val overflowModifier = if (uiState.isOverflow) {
                Modifier
                    .scale(pulseScale)
                    .border(2.dp, Color(0xFFD32F2F), RoundedCornerShape(16.dp))
            } else {
                Modifier
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(overflowModifier),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.isOverflow) Color(0xFFFFEBEE) else MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Queue: ${uiState.queueCount}/${uiState.maxCapacity}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.isOverflow) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                        )

                        // Status Badge
                        val badgeText = when {
                            uiState.isOverflow -> "OVERFLOW"
                            uiState.isProcessing -> "PROCESSING"
                            else -> "PAUSED"
                        }
                        val badgeBg = when {
                            uiState.isOverflow -> Color(0xFFD32F2F)
                            uiState.isProcessing -> Color(0xFF388E3C)
                            else -> Color(0xFF757575)
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeBg)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Dynamic Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.LightGray.copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(animatedColor.copy(alpha = 0.85f), animatedColor)
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$percentageInt%",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = animatedColor
                        )

                        Text(
                            text = if (uiState.isOverflow) "Capacity Exceeded!" else "${uiState.maxCapacity - uiState.queueCount} slots remaining",
                            fontSize = 12.sp,
                            color = if (uiState.isOverflow) Color(0xFFD32F2F) else Color.Gray
                        )
                    }

                    // Overflow Warning Banner inside card
                    if (uiState.isOverflow) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFCDD2))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "⚠️ Queue Overflow! Consumer paused while producer accumulates orders.",
                                color = Color(0xFFB71C1C),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // --- Start / Pause and Reset Control Buttons ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { viewModel.toggleProcessing() },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isProcessing) Color(0xFFE53935) else Color(0xFF2E7D32)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (uiState.isProcessing) {
                            // Pause Icon (two vertical bars)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height(18.dp)
                                        .background(Color.White, RoundedCornerShape(2.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height(18.dp)
                                        .background(Color.White, RoundedCornerShape(2.dp))
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Pause",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        } else {
                            // Play Icon (triangle)
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val path = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(size.width, size.height / 2f)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                drawPath(path, Color.White)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Start",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Reset Button
                OutlinedButton(
                    onClick = { viewModel.resetQueue() },
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Reset",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // --- Real-time Metrics Section ---
            Text(
                text = "System Performance",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Producer Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Producer",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = "250 ms",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Produced: ${uiState.totalProduced}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Consumer Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Consumer",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Text(
                            text = "100 - 250 ms",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Processed: ${uiState.totalProcessed}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- Recent Queue Flow Visualizer ---
            if (uiState.recentOrders.isNotEmpty()) {
                Text(
                    text = "Live Queue Flow (Recent Orders)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.recentOrders, key = { it.id }) { item ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(animatedColor.copy(alpha = 0.15f))
                                .border(1.dp, animatedColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "#${item.id}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = animatedColor
                            )
                        }
                    }
                }
            }
        }
    }
}
