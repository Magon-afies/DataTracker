package com.crestpoint.datatracker.files.viewers

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView

/**
 * Displays live text on screen over the video preview stage.
 * posIndex: 0 = Top, 1 = Middle, 2 = Bottom
 * sizePct: 4..15 mapped to crisp readable preview sp
 */
class TextOverlayStageView(context: Context) : FrameLayout(context) {

    private val captionView = TextView(context).apply {
        setTextColor(Color.WHITE)
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(28, 12, 28, 12)
        background = GradientDrawable().apply {
            setColor(0x88000000.toInt())
            cornerRadius = 18f
        }
        visibility = GONE
    }

    init {
        isClickable = false
        isFocusable = false
        addView(
            captionView,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                setMargins(32, 32, 32, 36)
            }
        )
    }

    fun updateText(
        text: String,
        posIndex: Int = 2,
        sizePct: Int = 7,
        color: Int = Color.WHITE,
        showPillBackground: Boolean = true
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            captionView.visibility = GONE
            return
        }

        captionView.text = clean
        captionView.setTextColor(color)
        val sp = (11f + (sizePct.coerceIn(4, 15) - 4) * 1.6f)
        captionView.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)

        captionView.background = if (showPillBackground) {
            GradientDrawable().apply {
                setColor(0x88000000.toInt())
                cornerRadius = 18f
            }
        } else {
            null
        }

        val lp = (captionView.layoutParams as LayoutParams).apply {
            gravity = when (posIndex) {
                0 -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
                1 -> Gravity.CENTER
                else -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
            setMargins(32, 32, 32, 36)
        }
        captionView.layoutParams = lp
        captionView.visibility = VISIBLE
    }
}
