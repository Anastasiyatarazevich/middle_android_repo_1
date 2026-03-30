package ru.yandexpraktikum.cardsanimation.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.ANIMATION_DURATION
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.ANIMATION_DURATION_LONG
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.BASE_ELEVATION_DP
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.CARD_HEIGHT_DP
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.CARD_WIDTH_DP
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.MOVE_DISTANCE_DP
import ru.yandexpraktikum.cardsanimation.model.CardData
import kotlin.math.cos
import kotlin.math.sin

private const val CORNER_RADIUS_DP = 16
private const val Z_INDEX_TOP = 1000f

@Composable
fun AnimatedCard(
    cardIndex: Int,
    cardData: CardData,
    targetRotation: Float,
    isMovingCard: Boolean = false,
    isAnimating: Boolean = false,
    animationStep: Int = 0,
    onAnimationStepComplete: ((Int) -> Unit)? = null
) {
    val density = LocalDensity.current

    val animatedRotation by animateFloatAsState(
        targetValue = when {
            animationStep == 3 -> targetRotation
            isAnimating -> targetRotation
            else -> targetRotation
        },
        animationSpec = tween(durationMillis = if (animationStep == 3) ANIMATION_DURATION.toInt() else ANIMATION_DURATION_LONG.toInt()),
        finishedListener = {
            if (animationStep == 3 && isAnimating) onAnimationStepComplete?.invoke(3)
        },
        label = "rotation"
    )

    val animatedTranslationX by animateFloatAsState(
        targetValue = when {
            isAnimating && animationStep == 1 && isMovingCard -> {
                val moveDistance = with(density) { MOVE_DISTANCE_DP.dp.toPx() }
                val rotationRad = Math.toRadians(targetRotation.toDouble())
                (moveDistance * cos(rotationRad)).toFloat()
            }

            else -> 0f
        },

        animationSpec = tween(durationMillis = ANIMATION_DURATION.toInt()),
        finishedListener = {
            if (isAnimating && isMovingCard) {
                when (animationStep) {
                    1 -> onAnimationStepComplete?.invoke(1)
                    2 -> onAnimationStepComplete?.invoke(2)
                }
            }
        },
        label = "translationX"
    )

    val animatedTranslationY by animateFloatAsState(
        targetValue = when {
            isAnimating && animationStep == 1 && isMovingCard -> {
                val moveDistance = with(density) { MOVE_DISTANCE_DP.dp.toPx() }
                val rotationRad = Math.toRadians(targetRotation.toDouble())
                moveDistance * sin(rotationRad).toFloat()
            }

            else -> 0f
        },

        animationSpec = tween(durationMillis = ANIMATION_DURATION.toInt()),
        label = "translationY"
    )

    val shouldBringToFront = isAnimating && animationStep >= 2 && isMovingCard


    Card(
        modifier = Modifier
            .size(width = CARD_WIDTH_DP.dp, height = CARD_HEIGHT_DP.dp)
            .graphicsLayer {
                translationX = if (isAnimating) animatedTranslationX else 0f
                translationY = if (isAnimating) animatedTranslationY else 0f
                rotationZ = animatedRotation
                transformOrigin = TransformOrigin(0.5f, 1.0f)
            }.let { modifier ->
                if (shouldBringToFront) {
                    modifier.zIndex(Z_INDEX_TOP)
                } else {
                    modifier
                }
            },
        shape = RoundedCornerShape(CORNER_RADIUS_DP.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = (BASE_ELEVATION_DP + cardIndex).dp
        )

    ) {
        Image(
            modifier = Modifier.fillMaxSize(),
            painter = painterResource(cardData.imageResId),
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
    }
}