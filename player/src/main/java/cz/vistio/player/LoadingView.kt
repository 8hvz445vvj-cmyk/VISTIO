package cz.vistio.player

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/** Clona s názvem kanálu, dokud se přehrávač nepřipraví. */
internal class LoadingView(context: Context) : LinearLayout(context) {
    private val name = text(40f, Color.WHITE).apply { typeface = Typeface.DEFAULT_BOLD }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Color.parseColor("#070A12"))
        val space = (20 * resources.displayMetrics.density).toInt()
        addView(name)
        addView(
            ProgressBar(context).apply {
                indeterminateTintList = ColorStateList.valueOf(Color.parseColor("#2DD4BF"))
                setPadding(0, space, 0, space)
            },
        )
        addView(text(15f, Color.parseColor("#9AA6B8")).apply { setText(R.string.loading_player) })
    }

    fun show(channel: String) {
        name.text = channel
        visibility = View.VISIBLE
    }

    private fun text(size: Float, color: Int) = TextView(context).apply {
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
    }
}
