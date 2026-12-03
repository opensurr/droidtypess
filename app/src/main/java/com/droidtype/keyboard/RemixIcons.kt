package com.droidtype.keyboard

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView

/** Loads the official Remix Icon font when the GitHub workflow has staged it. */
object RemixIcons {
    private var loaded = false
    private var font: Typeface? = null
    private var glyphs: Map<String, Int> = emptyMap()

    private fun load(context: Context) {
        if (loaded) return
        loaded = true
        try {
            font = Typeface.createFromAsset(context.assets, "fonts/remixicon.ttf")
            val map = mutableMapOf<String, Int>()
            context.assets.open("fonts/remixicon-map.txt").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val pair = line.split('=', limit = 2)
                    if (pair.size == 2) pair[1].toIntOrNull(16)?.let { map[pair[0]] = it }
                }
            }
            glyphs = map
        } catch (_: Exception) {
            font = null
            glyphs = emptyMap()
        }
    }

    fun apply(context: Context, view: TextView, name: String, fallback: String) {
        load(context)
        val code = glyphs[name]
        if (font != null && code != null) {
            view.typeface = font
            view.text = String(Character.toChars(code))
        } else {
            view.text = fallback
        }
    }
}
