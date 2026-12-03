package com.droidtype.keyboard

import android.content.Context

object DroidPrefs {
    private const val FILE = "droidtype_settings"
    const val THEME = "theme"
    const val BACKGROUND_URI = "background_uri"
    const val BLUR = "blur"
    const val ANIMATION = "animation"
    const val ALIGNMENT = "alignment"
    const val KEYBOARD_WIDTH = "keyboard_width"
    const val HAPTICS = "haptics"
    const val HAPTIC_STRENGTH = "haptic_strength"
    const val SOUNDS = "sounds"
    const val SOUND_STYLE = "sound_style"
    const val CUSTOM_SOUND_URI = "custom_sound_uri"
    const val PREDICTION = "prediction"
    const val NUMBER_ROW = "number_row"
    const val EMOJI_KEY = "emoji_key"
    const val KEY_ROUNDNESS = "key_roundness"
    const val KEY_STYLE = "key_style"
    const val KEY_HEIGHT = "key_height"
    const val KEY_GAP = "key_gap"
    const val KEY_TEXT_SIZE = "key_text_size"
    const val KEY_OPACITY = "key_opacity"

    fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    fun text(context: Context, key: String, fallback: String) = prefs(context).getString(key, fallback) ?: fallback
    fun int(context: Context, key: String, fallback: Int) = prefs(context).getInt(key, fallback)
    fun bool(context: Context, key: String, fallback: Boolean) = prefs(context).getBoolean(key, fallback)
    fun put(context: Context, key: String, value: String) = prefs(context).edit().putString(key, value).apply()
    fun put(context: Context, key: String, value: Int) = prefs(context).edit().putInt(key, value).apply()
    fun put(context: Context, key: String, value: Boolean) = prefs(context).edit().putBoolean(key, value).apply()

    fun themeColors(context: Context): ThemeColors = when (text(context, THEME, "Classic")) {
        "Sunset" -> ThemeColors(0xFFF8EAF0.toInt(), 0xFFFFFFFF.toInt(), 0xFFB96687.toInt(), 0xFF432B35.toInt(), 0xAAF3DDE6.toInt())
        "Forest" -> ThemeColors(0xFFE9F3EC.toInt(), 0xFFFFFFFF.toInt(), 0xFF4D916D.toInt(), 0xFF263B2E.toInt(), 0xAADDECE2.toInt())
        "Light" -> ThemeColors(0xFFE8ECF4.toInt(), 0xFFFFFFFF.toInt(), 0xFF7185A9.toInt(), 0xFF252D3A.toInt(), 0xAAE1E6F0.toInt())
        "Midnight" -> ThemeColors(0xFF171B26.toInt(), 0xFF293142.toInt(), 0xFFB5A7FF.toInt(), 0xFFF5F6FB.toInt(), 0xAA111521.toInt())
        "Ocean" -> ThemeColors(0xFFE7F1F7.toInt(), 0xFFFFFFFF.toInt(), 0xFF438CAA.toInt(), 0xFF203744.toInt(), 0xAAE0EDF4.toInt())
        "Lilac" -> ThemeColors(0xFFF0EBF8.toInt(), 0xFFFFFFFF.toInt(), 0xFF8B70C5.toInt(), 0xFF322A42.toInt(), 0xAAE8DFF2.toInt())
        "Mint" -> ThemeColors(0xFFE9F3EC.toInt(), 0xFFFFFFFF.toInt(), 0xFF4D916D.toInt(), 0xFF263B2E.toInt(), 0xAADDECE2.toInt())
        "Rose" -> ThemeColors(0xFFF8EAF0.toInt(), 0xFFFFFFFF.toInt(), 0xFFB96687.toInt(), 0xFF432B35.toInt(), 0xAAF3DDE6.toInt())
        "Sand" -> ThemeColors(0xFFF3EEE5.toInt(), 0xFFFFFFFF.toInt(), 0xFF96764F.toInt(), 0xFF3E352A.toInt(), 0xAAEAE1D2.toInt())
        else -> ThemeColors(0xFFE8ECF4.toInt(), 0xFFFFFFFF.toInt(), 0xFF7185A9.toInt(), 0xFF252D3A.toInt(), 0xAAE1E6F0.toInt())
    }
}

data class ThemeColors(
    val keyboard: Int,
    val key: Int,
    val accent: Int,
    val text: Int,
    val surfaceOverlay: Int
)
