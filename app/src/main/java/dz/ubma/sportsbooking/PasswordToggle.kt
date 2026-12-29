package dz.ubma.sportsbooking

import android.annotation.SuppressLint
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import androidx.core.content.ContextCompat

@SuppressLint("ClickableViewAccessibility")
fun EditText.setupPasswordToggle(
    iconShow: Int = R.drawable.ic_visibility,
    iconHide: Int = R.drawable.ic_visibility_off
) {
    var passwordVisible = false

    fun render() {
        // حفظ موضع المؤشر والخط
        val start = selectionStart
        val end = selectionEnd
        val currentTypeface = typeface

        // إظهار أو إخفاء كلمة المرور
        transformationMethod = if (passwordVisible) {
            HideReturnsTransformationMethod.getInstance()
        } else {
            PasswordTransformationMethod.getInstance()
        }

        // استعادة الخط والمؤشر
        typeface = currentTypeface
        if (start >= 0 && end >= 0) {
            setSelection(start, end)
        }

        // الاحتفاظ بأيقونة القفل وتحديث أيقونة العين فقط
        val currentDrawables = compoundDrawablesRelative

        val eyeDrawable = ContextCompat.getDrawable(
            context,
            if (passwordVisible) iconHide else iconShow
        )

        setCompoundDrawablesRelativeWithIntrinsicBounds(
            currentDrawables[0],
            currentDrawables[1],
            eyeDrawable,
            currentDrawables[3]
        )
    }

    // تحديد الضغط على أيقونة العين
    fun isOnIcon(event: MotionEvent): Boolean {
        val icon = compoundDrawablesRelative[2] ?: return false
        val slack = 8 * resources.displayMetrics.density
        val iconWidth = icon.bounds.width()

        return if (layoutDirection == View.LAYOUT_DIRECTION_RTL) {
            event.x <= paddingStart + iconWidth + slack
        } else {
            event.x >= width - paddingEnd - iconWidth - slack
        }
    }

    // الحالة الأولية: كلمة المرور مخفية
    render()

    setOnTouchListener { v, event ->
        when (event.action) {
            MotionEvent.ACTION_DOWN -> isOnIcon(event)

            MotionEvent.ACTION_UP -> {
                if (isOnIcon(event)) {
                    passwordVisible = !passwordVisible
                    render()
                    v.performClick()
                    true
                } else {
                    false
                }
            }

            else -> false
        }
    }
}
