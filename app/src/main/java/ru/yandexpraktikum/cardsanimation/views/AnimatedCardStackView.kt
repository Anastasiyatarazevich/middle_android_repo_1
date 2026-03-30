package ru.yandexpraktikum.cardsanimation.views

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.ANIMATION_DURATION
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.ANIMATION_DURATION_LONG
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.BASE_ELEVATION_DP
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.CARD_HEIGHT_DP
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.CARD_WIDTH_DP
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.ELEVATION_BOOST_DP
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.FAN_ROTATION_START
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.FAN_ROTATION_TOTAL
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.STACK_ROTATION_START
import ru.yandexpraktikum.cardsanimation.CardAnimationConfig.STACK_ROTATION_TOTAL
import ru.yandexpraktikum.cardsanimation.model.CardData
import kotlin.math.abs

class AnimatedCardStackView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var cardDataList: List<CardData> = emptyList()
    private val cards = mutableListOf<AnimatedCardView>()
    private var isRotated = false

    private var verticalDragOffset = 0f
    private var horizontalDragOffset = 0f


    private val threshold =
        ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val flingVelocityThreshold =
        ViewConfiguration.get(context).scaledMinimumFlingVelocity.toFloat()

    private var isAnimating = false
    private var animationStep = 0


    private val gestureDetector =
        GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {

            override fun onDown(e: MotionEvent): Boolean {
                horizontalDragOffset = 0f
                verticalDragOffset = 0f
                return true
            }

            override fun onScroll(
                e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float
            ): Boolean {
                horizontalDragOffset -= distanceX
                verticalDragOffset -= distanceY
                return true
            }

            override fun onFling(
                e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float
            ): Boolean {
                if (isAnimating) return true

                val isVertical = abs(verticalDragOffset) > abs(horizontalDragOffset)
                if (isVertical) {
                    if (velocityY < -flingVelocityThreshold) {
                        isRotated = true
                        updateCardPositions()
                    } else if (velocityY > flingVelocityThreshold) {
                        isRotated = false
                        updateCardPositions()
                    }
                } else {
                    if (abs(velocityX) > flingVelocityThreshold && !isRotated) {
                        handleHorizontalSwipe()
                    }
                }
                return true
            }
        })

    private fun handleDragEnd() {
        if (isAnimating) return

        val isVertical = abs(verticalDragOffset) > abs(horizontalDragOffset)

        if (isVertical) {
            if (verticalDragOffset < -threshold) {
                isRotated = true
                updateCardPositions()
            } else if (verticalDragOffset > threshold) {
                isRotated = false
                updateCardPositions()
            }
        } else {
            if (abs(horizontalDragOffset) > threshold && !isRotated) {
                handleHorizontalSwipe()
            }
        }
        verticalDragOffset = 0f
        horizontalDragOffset = 0f
    }

    fun setCards(newCardDataList: List<CardData>) {
        cardDataList = newCardDataList
        setupCards()
    }

    private fun setupCards() {
        clearCards()
        cardDataList.forEachIndexed { index, cardData ->
            val cardView = AnimatedCardView(context).apply {
                setCardData(cardData)
                setStackPosition(index)
            }
            cards.add(cardView)
            addView(cardView)
        }
        isRotated = false
        updateCardPositions()
    }

    private fun clearCards() {
        cards.clear()
        removeAllViews()
    }

    private fun updateCardPositions() {
        cards.forEachIndexed { index, cardView ->
            val targetRotation = calculateFinalRotation(index)

            val duration = if (isAnimating) {
                ANIMATION_DURATION
            } else {
                ANIMATION_DURATION_LONG
            }

            val cardWidth = CARD_WIDTH_DP.dpToPx()
            val cardHeight = CARD_HEIGHT_DP.dpToPx()
            val sharedX = width / 2f - cardWidth / 2f
            val sharedY = height / 2f - cardHeight / 2f

            cardView.x = sharedX
            cardView.y = sharedY

            cardView.pivotX = cardWidth / 2f
            cardView.pivotY = cardHeight
            cardView.animateToRotation(targetRotation, duration)
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) {
            updateCardPositions()
        }
    }

    private fun startCardSwapAnimation(bottomCard: AnimatedCardView) {
        if (isAnimating) return

        isAnimating = true
        animationStep = 1

        bottomCard.moveCardRight {
            animationStep = 2
            bringCardToFront(bottomCard)
            bottomCard.moveCardToTop {
                animationStep = 3
                reorderCardsData()
                animateAllCardsToFinalPositions()
            }
        }
    }

    private fun reorderCardsData() {
        val reorderedCards = cardDataList.drop(1) + cardDataList.first()
        cardDataList = reorderedCards

        val bottomCardView = cards.removeAt(0)
        cards.add(bottomCardView)

        cards.forEachIndexed { index, cardView ->
            cardView.setCardData(cardDataList[index])
        }
    }

    private fun animateAllCardsToFinalPositions() {
        var completedAnimations = 0
        val totalAnimations = cards.size

        cards.forEachIndexed { index, cardView ->
            val finalRotation = calculateFinalRotation(index)

            cardView.adjustToFinalPosition(finalRotation, index) {
                completedAnimations++
                if (completedAnimations == totalAnimations) {
                    finalizeCardPositions()
                }
            }
        }
    }

    private fun calculateFinalRotation(cardIndex: Int): Float {
        val cardCount = cards.size
        return if (isRotated) {
            val angleStep = if (cardCount > 1) {
                FAN_ROTATION_TOTAL / (cardCount - 1)
            } else 0f
            FAN_ROTATION_START - (cardIndex * angleStep)
        } else {
            val angleStep = if (cardCount > 1) STACK_ROTATION_TOTAL / (cardCount - 1) else 0f
            STACK_ROTATION_START - (cardIndex * angleStep)
        }
    }

    private fun finalizeCardPositions() {
        cards.forEachIndexed { index, card ->
            card.setStackPosition(index)
            val correctRotation = calculateFinalRotation(index)
            card.rotation = correctRotation
        }

        isAnimating = false
        animationStep = 0
    }

    private fun bringCardToFront(card: AnimatedCardView) {
        card.bringToFront()
        val maxElevation = (BASE_ELEVATION_DP + cards.size + ELEVATION_BOOST_DP).dpToPx()
        card.cardView.cardElevation = maxElevation
    }


    private fun handleHorizontalSwipe() {
        val bottomCard = cards.firstOrNull() ?: return
        startCardSwapAnimation(bottomCard)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        var handled = gestureDetector.onTouchEvent(event)

        if (event.action == MotionEvent.ACTION_UP) {
            if (!handled) {
                handleDragEnd()
            } else {
                verticalDragOffset = 0f
                horizontalDragOffset = 0f
            }
            handled = true
        }

        return handled || super.onTouchEvent(event)
    }
}