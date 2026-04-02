package ru.yandexpraktikum.cardsanimation.views

import android.content.res.Resources
import android.util.TypedValue

fun Float.dpToPx(): Float {
    return TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        this,
        Resources.getSystem().displayMetrics
    )
}