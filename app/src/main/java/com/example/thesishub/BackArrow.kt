package com.example.thesishub

import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

// Adds a back arrow at the top-left corner of the screen, in line with the screen title.
// Call it right after setContentView(). Tapping the arrow closes the screen.
fun AppCompatActivity.addBackArrow() {
    val density = resources.displayMetrics.density
    val size = (56 * density).toInt()        // touch area
    val padding = (12 * density).toInt()     // arrow icon is 32dp inside the 56dp area

    val button = ImageButton(this)
    button.setImageResource(R.drawable.ic_arrow_back)
    button.scaleType = ImageView.ScaleType.FIT_CENTER
    button.setPadding(padding, padding, padding, padding)
    button.contentDescription = "Back"

    // Round ripple when tapped
    val outValue = TypedValue()
    theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, outValue, true)
    button.setBackgroundResource(outValue.resourceId)

    button.setOnClickListener { finish() }

    // The screen content already starts below the status bar, so no extra top offset is needed.
    // 4dp from the top puts the arrow's centre on the same line as the 24sp title.
    val params = FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.START)
    params.topMargin = (4 * density).toInt()
    params.leftMargin = (4 * density).toInt()

    findViewById<ViewGroup>(android.R.id.content).addView(button, params)
}
