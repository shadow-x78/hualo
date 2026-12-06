package com.hualo.control

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

class UiKit(private val activity: Activity) {

    fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density).roundToInt()

    fun color(resourceId: Int): Int = activity.getColor(resourceId)

    fun card(): LinearLayout = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(color(R.color.surface), 18, color(R.color.stroke), 1)
        setPadding(dp(16), dp(16), dp(16), dp(16))
    }

    fun cardTitle(text: CharSequence): TextView =
        textView(text, 16f, color(R.color.text_primary), true)

    fun body(text: CharSequence): TextView =
        textView(text, 13f, color(R.color.text_secondary), false)

    fun label(text: CharSequence): TextView =
        textView(text, 14f, color(R.color.text_primary), false)

    fun caption(text: CharSequence): TextView =
        textView(text, 12f, color(R.color.text_secondary), false)

    fun field(hintResource: Int, initial: String = ""): EditText = EditText(activity).apply {
        hint = activity.getString(hintResource)
        setText(initial)
        textSize = 14f
        setTextColor(color(R.color.text_primary))
        setHintTextColor(color(R.color.text_secondary))
        background = rounded(color(R.color.field), 12, color(R.color.stroke), 1)
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }

    fun multilineField(hintResource: Int, initial: String = ""): EditText =
        field(hintResource, initial).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setSingleLine(false)
            minLines = 2
        }

    fun button(text: CharSequence, accent: Boolean = true): Button = Button(activity).apply {
        this.text = text
        isAllCaps = false
        textSize = 14f
        setTextColor(if (accent) color(R.color.on_accent) else color(R.color.text_primary))
        background = rounded(if (accent) color(R.color.accent) else color(R.color.field), 12)
        stateListAnimator = null
        minHeight = dp(44)
        setPadding(dp(16), 0, dp(16), 0)
    }

    fun textView(text: CharSequence, sizeSp: Float, textColor: Int, bold: Boolean): TextView =
        TextView(activity).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(textColor)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    fun rounded(fill: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 1): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            if (strokeColor != null) setStroke(dp(strokeDp), strokeColor)
        }

    fun matchWrap(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

    fun withTopMargin(height: Int, topMarginDp: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply {
            topMargin = dp(topMarginDp)
        }
}
