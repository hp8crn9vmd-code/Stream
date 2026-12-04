package com.stream.app

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Placeholder screen until the real UI lands (STEP 9). Keeps the app buildable from day one. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val title = TextView(this).apply {
            setText(R.string.placeholder_title)
            textSize = 32f
            setTextColor(getColor(R.color.stream_paper))
        }
        val body = TextView(this).apply {
            setText(R.string.placeholder_body)
            textSize = 16f
            setTextColor(getColor(R.color.stream_paper))
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
            addView(title)
            addView(body)
        })
    }
}
