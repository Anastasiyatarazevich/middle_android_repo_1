package ru.yandexpraktikum.cardsanimation.compose

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.FAN_ROTATION_START
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.FAN_ROTATION_TOTAL
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.STACK_ROTATION_START
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.STACK_ROTATION_TOTAL
import ru.yandexpraktikum.cardsanimation.model.CardData
import kotlin.math.abs

private data class CardSwapAnimationState(
    val isAnimating: Boolean = false,
    val animationStep: Int = 0
)

@Composable
fun AnimatedCardStack(cards: List<CardData>) {
    val cardCount = cards.size
    var isRotated by remember { mutableStateOf(false) }

    var currentCards by remember(cards) { mutableStateOf(cards) }
    var animationState by remember { mutableStateOf(CardSwapAnimationState()) }

    var movingCardId by remember { mutableStateOf<Int?>(null) }

    Box(
        modifier = Modifier
            .pointerInput(Unit) {
                var verticalDragOffset = 0f
                var horizontalDragOffset = 0f
                val threshold = viewConfiguration.touchSlop

                fun handleDragEnd() {
                    if (!animationState.isAnimating) {
                        val isVerticalDominant = abs(verticalDragOffset) > abs(horizontalDragOffset)
                        val isHorizontalDominant =
                            abs(horizontalDragOffset) > abs(verticalDragOffset)

                        when {
                            isVerticalDominant -> {
                                handleVerticalSwipe(
                                    verticalDragDistance = verticalDragOffset,
                                    threshold = threshold,
                                    onFanStateChange = { newFanState -> isRotated = newFanState }
                                )
                            }

                            isHorizontalDominant -> {
                                handleHorizontalSwipe(
                                    horizontalDragDistance = horizontalDragOffset,
                                    threshold = threshold,
                                    onCardsReorder = {
                                        movingCardId = currentCards.firstOrNull()?.imageResId
                                        animationState = animationState.copy(
                                            isAnimating = true,
                                            animationStep = 1
                                        )
                                    }
                                )
                            }
                        }
                    }
                    verticalDragOffset = 0f
                    horizontalDragOffset = 0f
                }

                detectDragGestures(
                    onDragStart = {
                        verticalDragOffset = 0f
                        horizontalDragOffset = 0f
                    },
                    onDragCancel = {
                        verticalDragOffset = 0f
                        horizontalDragOffset = 0f
                    },
                    onDragEnd = {
                        handleDragEnd()
                    }
                ) { _, dragAmount ->
                    verticalDragOffset += dragAmount.y
                    horizontalDragOffset += dragAmount.x
                }
            },
        contentAlignment = Alignment.Center
    ) {
        currentCards.forEachIndexed { i, cardData ->
            key(cardData.imageResId) {
                val targetRotation = calculateCardRotation(i, cardCount, isRotated)

                AnimatedCard(
                    cardIndex = i,
                    targetRotation = targetRotation,
                    cardData = cardData,
                    isMovingCard = cardData.imageResId == movingCardId,
                    isAnimating = animationState.isAnimating,
                    animationStep = animationState.animationStep,
                    onAnimationStepComplete = { completedStep ->
                        handleAnimationStepComplete(
                            step = completedStep,
                            isMovingCard = (cardData.imageResId == movingCardId),
                            onStepChange = { nextStep ->
                                if (nextStep == 3) {
                                    currentCards = reorderCards(currentCards)
                                }
                                animationState = animationState.copy(animationStep = nextStep)
                            },
                            onAnimationComplete = {
                                animationState =
                                    animationState.copy(isAnimating = false, animationStep = 0)
                                movingCardId = null
                            })
                    }
                )
            }
        }
    }
}

private fun handleVerticalSwipe(
    verticalDragDistance: Float,
    threshold: Float,
    onFanStateChange: (Boolean) -> Unit
) {
    if (verticalDragDistance < -threshold) {
        onFanStateChange(true)
    } else if (verticalDragDistance > threshold) {
        onFanStateChange(false)
    }
}

private fun handleHorizontalSwipe(
    horizontalDragDistance: Float,
    threshold: Float,
    onCardsReorder: () -> Unit
) {
    if (abs(horizontalDragDistance) > threshold) {
        onCardsReorder()
    }
}

private fun handleAnimationStepComplete(
    step: Int,
    isMovingCard: Boolean,
    onStepChange: (Int) -> Unit,
    onAnimationComplete: () -> Unit
) {
    if (isMovingCard) {
        when (step) {
            1 -> onStepChange(2)
            2 -> onStepChange(3)
            3 -> onAnimationComplete()
        }
    }
}

// Простая функция перестановки карт
private fun reorderCards(cards: List<CardData>): List<CardData> {
    return cards.drop(1) + cards.first()
}

//Метод для вычисления поворота карты в конкретной позиции
private fun calculateCardRotation(
    cardIndex: Int,
    cardCount: Int,
    isRotated: Boolean
): Float {
    if (cardCount <= 1) return 0f

    return if (isRotated) {
        val angleStep = FAN_ROTATION_TOTAL / (cardCount - 1)
        FAN_ROTATION_START - (cardIndex * angleStep)
    } else {
        val angleStep = STACK_ROTATION_TOTAL / (cardCount - 1)
        STACK_ROTATION_START - (cardIndex * angleStep)
    }
}