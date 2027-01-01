package app.hijriwallpaper

import android.app.Activity
import android.view.View

/** Draws behind the system bars and keeps [content] clear of them. */
@Suppress("DEPRECATION")
fun Activity.drawBehindBars(vararg content: View, padTop: Boolean = false) {
    window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    for (view in content) {
        val top = view.paddingTop
        val bottom = view.paddingBottom
        view.setOnApplyWindowInsetsListener { _, insets ->
            view.setPaddingRelative(
                view.paddingStart,
                top + if (padTop) insets.systemWindowInsetTop else 0,
                view.paddingEnd,
                bottom + insets.systemWindowInsetBottom,
            )
            insets
        }
    }
}
