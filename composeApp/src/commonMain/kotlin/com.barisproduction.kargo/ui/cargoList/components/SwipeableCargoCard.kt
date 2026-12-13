package com.barisproduction.kargo.ui.cargoList.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import com.barisproduction.kargo.ui.theme.KargoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import kotlin.time.Duration.Companion.milliseconds

private const val REVEAL_THRESHOLD_FRACTION = 0.4f
private const val FLING_VELOCITY_THRESHOLD = 600f
private const val PEEK_WIDTH_FRACTION = 0.20f
private const val PEEK_MAX_ACTION_FRACTION = 0.65f

@Composable
fun SwipeableCargoCard(
    isRevealed: Boolean,
    playPeekHint: Boolean = false,
    peekDelayMillis: Long = 0L,
    onExpanded: () -> Unit,
    onCollapsed: () -> Unit,
    onSwipeStart: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (isCardRevealed: Boolean, collapse: () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var actionWidthPx by remember { mutableFloatStateOf(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val currentOffsetX: () -> Float = { if (isDragging) dragOffsetX else offsetX.value }

    val snapSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }

    LaunchedEffect(isRevealed, actionWidthPx, playPeekHint) {
        if (!playPeekHint && !isDragging && actionWidthPx > 0f) {
            val targetOffset = if (isRevealed) -actionWidthPx else 0f
            if (offsetX.value != targetOffset) {
                offsetX.animateTo(targetOffset, snapSpec)
            }
        }
    }

    LaunchedEffect(playPeekHint) {
        if (playPeekHint && !isRevealed && !isDragging) {
            delay(peekDelayMillis.milliseconds)
            snapshotFlow { cardWidthPx > 0f && actionWidthPx > 0f }.first { it }
            if (!isRevealed && !isDragging) {
                val peekOffset = -(cardWidthPx * PEEK_WIDTH_FRACTION)
                    .coerceAtMost(actionWidthPx * PEEK_MAX_ACTION_FRACTION)
                offsetX.animateTo(
                    targetValue = peekOffset,
                    animationSpec = tween(
                        durationMillis = 220,
                        easing = FastOutSlowInEasing,
                    ),
                )
                offsetX.animateTo(
                    targetValue = 0f,
                    animationSpec = snapSpec,
                )
            }
        }
    }

    val collapse: () -> Unit = {
        onCollapsed()
        scope.launch {
            if (isDragging) {
                offsetX.snapTo(dragOffsetX)
                isDragging = false
            }
            offsetX.animateTo(0f, snapSpec)
        }
    }

    val dragState = rememberDraggableState { delta ->
        if (actionWidthPx > 0f) {
            dragOffsetX = (dragOffsetX + delta).coerceIn(-actionWidthPx, 0f)
        }
    }

    val actionsEnabled by remember(isRevealed) {
        derivedStateOf {
            actionWidthPx > 0f && (-currentOffsetX() / actionWidthPx) > 0.1f
        }
    }

    val isCardOpen by remember(isRevealed) {
        derivedStateOf {
            isRevealed || currentOffsetX() < -10f
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        SwipeButtonBackground(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = if (actionWidthPx > 0f) {
                        (-currentOffsetX() / actionWidthPx).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                },
            actionsEnabled = actionsEnabled,
            onActionsMeasured = { width -> actionWidthPx = width },
            onEditClick = {
                collapse()
                onEditClick()
            },
            onDeleteClick = {
                collapse()
                onDeleteClick()
            },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    cardWidthPx = size.width.toFloat()
                }
                .graphicsLayer {
                    translationX = currentOffsetX()
                }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStarted = {
                        scope.launch { offsetX.stop() }
                        dragOffsetX = offsetX.value
                        isDragging = true
                        onSwipeStart()
                    },
                    onDragStopped = { velocity ->
                        val finalDragOffset = dragOffsetX
                        if (actionWidthPx <= 0f) {
                            isDragging = false
                            return@draggable
                        }

                        val shouldReveal = when {
                            velocity > FLING_VELOCITY_THRESHOLD -> false
                            velocity < -FLING_VELOCITY_THRESHOLD -> true
                            else -> (finalDragOffset < -actionWidthPx * REVEAL_THRESHOLD_FRACTION)
                        }

                        val targetOffset = if (shouldReveal) -actionWidthPx else 0f
                        if (shouldReveal) {
                            onExpanded()
                        } else {
                            onCollapsed()
                        }

                        scope.launch {
                            offsetX.snapTo(finalDragOffset)
                            isDragging = false
                            offsetX.animateTo(targetOffset, snapSpec)
                        }
                    },
                )
        ) {
            content(isCardOpen, collapse)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SwipeableCargoCardPreview() {
    KargoTheme {
        SwipeableCargoCard(
            isRevealed = false,
            onExpanded = {},
            onCollapsed = {},
            onSwipeStart = {},
            onEditClick = {},
            onDeleteClick = {},
        ) { _, _ ->
            CargoItemCard(
                title = "Kulaklık Siparişi",
                trackingNumber = "1234567890",
                courierName = "Yurtiçi Kargo",
                imageUrl = "",
                dateAdded = "2 saat önce",
                onClick = {},
            )
        }
    }
}
