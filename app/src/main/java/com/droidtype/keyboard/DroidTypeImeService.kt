package com.droidtype.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.InputType
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

class DroidTypeImeService : InputMethodService() {
    private lateinit var root: FrameLayout
    private lateinit var surface: LinearLayout
    private lateinit var keyArea: LinearLayout
    private lateinit var suggestionRow: LinearLayout
    private lateinit var backgroundImage: ImageView
    private lateinit var shadeOverlay: View
    private lateinit var confetti: ConfettiOverlay
    private var shift = false
    private var numericMode = false
    private var emojiMode = false
    private var toneGenerator: ToneGenerator? = null
    private var customPlayer: MediaPlayer? = null

    private val colors get() = DroidPrefs.themeColors(this)

    override fun onCreateInputView(): View {
        root = FrameLayout(this).apply {
            setBackgroundColor(colors.keyboard)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        backgroundImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.92f
        }
        root.addView(backgroundImage, FrameLayout.LayoutParams(-1, -1))
        shadeOverlay = View(this).apply { setBackgroundColor(withAlpha(colors.surfaceOverlay, 48)); visibility = View.GONE }
        root.addView(shadeOverlay, FrameLayout.LayoutParams(-1, -1))

        surface = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = surfaceBackground()
            setPadding(dp(6), dp(5), dp(6), dp(7))
        }
        val grip = TextView(this).apply {
            text = "━"
            textSize = 15f
            setTextColor(withAlpha(colors.text, 105))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(2))
            contentDescription = "Drag keyboard left or right"
            setOnTouchListener { _, event -> handleGripDrag(event); true }
        }
        surface.addView(grip, LinearLayout.LayoutParams(-1, dp(11)))

        // Compact Gboard-style utility strip. Attachment shortcuts are intentionally omitted.
        val tools = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(2))
        }
        tools.addView(tool("Themes", "magic-line", "✦") { openSettings() }, LinearLayout.LayoutParams(0, dp(34), 1f))
        if (DroidPrefs.bool(this, DroidPrefs.EMOJI_KEY, true)) {
            tools.addView(tool("Emoji", "emotion-happy-line", "☺") { toggleEmoji() }, LinearLayout.LayoutParams(0, dp(34), 1f))
        }
        tools.addView(tool("Paste", "clipboard-line", "▤") { pasteClipboard() }, LinearLayout.LayoutParams(0, dp(34), 1f))
        tools.addView(tool("Switch keyboard", "keyboard-line", "⌨") {
            try { switchToNextInputMethod(false) } catch (_: Exception) { }
        }, LinearLayout.LayoutParams(0, dp(34), 1f))
        tools.addView(tool("Settings", "settings-3-line", "⚙") { openSettings() }, LinearLayout.LayoutParams(0, dp(34), 1f))
        surface.addView(tools)

        suggestionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(1), dp(2), dp(5))
        }
        surface.addView(suggestionRow, LinearLayout.LayoutParams(-1, dp(30)))

        keyArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        surface.addView(keyArea)
        val params = FrameLayout.LayoutParams(dp(400), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        root.addView(surface, params)
        confetti = ConfettiOverlay(this)
        root.addView(confetti, FrameLayout.LayoutParams(-1, -1))

        loadBackground()
        root.post { applySurfacePlacement() }
        rebuildKeys()
        updateSuggestions()
        return root
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        val inputClass = attribute?.inputType?.and(InputType.TYPE_MASK_CLASS)
        numericMode = inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE
        val variation = attribute?.inputType?.and(InputType.TYPE_MASK_VARIATION) ?: 0
        val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        emojiMode = false
        if (isPassword) DroidPrefs.put(this, "runtime_password", true) else DroidPrefs.put(this, "runtime_password", false)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        shift = false
        root.setBackgroundColor(colors.keyboard)
        shadeOverlay.setBackgroundColor(colors.surfaceOverlay)
        surface.background = surfaceBackground()
        rebuildKeys()
        loadBackground()
        root.post { applySurfacePlacement() }
        updateSuggestions()
    }

    override fun onDestroy() {
        customPlayer?.release()
        customPlayer = null
        toneGenerator?.release()
        toneGenerator = null
        super.onDestroy()
    }

    private fun tool(title: String, glyphName: String, fallback: String, action: () -> Unit): View {
        return TextView(this).apply {
            textSize = 19f
            setTextColor(colors.accent)
            gravity = Gravity.CENTER
            contentDescription = title
            background = rounded(withAlpha(colors.key, 100), dp(10).toFloat())
            RemixIcons.apply(this@DroidTypeImeService, this, glyphName, fallback)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                animateKey(this)
                action()
            }
        }
    }

    private fun pasteClipboard() {
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val item = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
            val value = item?.coerceToText(this)?.toString().orEmpty()
            if (value.isNotBlank()) commit(value)
        } catch (_: Exception) { }
    }

    private fun openSettings() {
        try { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { }
    }

    private fun toggleEmoji() {
        emojiMode = !emojiMode
        rebuildKeys()
    }

    private fun loadBackground() {
        if (!::backgroundImage.isInitialized) return
        val uriText = DroidPrefs.text(this, DroidPrefs.BACKGROUND_URI, "")
        if (uriText.isBlank()) {
            backgroundImage.setImageDrawable(null)
            backgroundImage.visibility = View.GONE
            shadeOverlay.visibility = View.GONE
            surface.background = surfaceBackground()
            return
        }
        try {
            contentResolver.openInputStream(Uri.parse(uriText)).use { stream ->
                val bitmap = stream?.let { BitmapFactory.decodeStream(it) }
                backgroundImage.setImageBitmap(bitmap)
            }
            backgroundImage.visibility = View.VISIBLE
            shadeOverlay.visibility = View.VISIBLE
            shadeOverlay.setBackgroundColor(withAlpha(colors.surfaceOverlay, 48))
            if (Build.VERSION.SDK_INT >= 31) {
                val radius = DroidPrefs.int(this, DroidPrefs.BLUR, 16).toFloat().coerceIn(0f, 40f)
                backgroundImage.setRenderEffect(if (radius > 0f) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP) else null)
            }
            surface.background = surfaceBackground()
        } catch (_: Exception) {
            backgroundImage.setImageDrawable(null)
            backgroundImage.visibility = View.GONE
            shadeOverlay.visibility = View.GONE
            surface.background = surfaceBackground()
        }
    }

    private fun applySurfacePlacement() {
        if (!::surface.isInitialized || !::root.isInitialized || root.width <= 0) return
        val percentage = DroidPrefs.int(this, DroidPrefs.KEYBOARD_WIDTH, 96).coerceIn(60, 100)
        val width = (root.width * percentage / 100f).roundToInt()
        val alignment = DroidPrefs.text(this, DroidPrefs.ALIGNMENT, "Center")
        val gravity = when (alignment) {
            "Left" -> Gravity.BOTTOM or Gravity.START
            "Right" -> Gravity.BOTTOM or Gravity.END
            else -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }
        surface.layoutParams = (surface.layoutParams as? FrameLayout.LayoutParams
            ?: FrameLayout.LayoutParams(width, -2, gravity)).apply {
            this.width = width
            this.gravity = gravity
        }
        surface.requestLayout()
    }

    private fun handleGripDrag(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (root.width > 0) {
                    val location = IntArray(2)
                    root.getLocationOnScreen(location)
                    val x = (event.rawX - location[0]) / root.width.toFloat()
                    val side = when {
                        x < 0.34f -> "Left"
                        x > 0.66f -> "Right"
                        else -> "Center"
                    }
                    if (side != DroidPrefs.text(this, DroidPrefs.ALIGNMENT, "Center")) {
                        DroidPrefs.put(this, DroidPrefs.ALIGNMENT, side)
                        applySurfacePlacement()
                    }
                }
            }
            MotionEvent.ACTION_UP -> performHapticFeedback()
        }
    }

    private fun rebuildKeys() {
        if (!::keyArea.isInitialized) return
        keyArea.removeAllViews()
        val isPassword = DroidPrefs.bool(this, "runtime_password", false)
        suggestionRow.visibility = if (DroidPrefs.bool(this, DroidPrefs.PREDICTION, true) && !isPassword && !numericMode && !emojiMode) View.VISIBLE else View.GONE

        if (emojiMode) {
            val emojiRows = listOf(
                "😀 😃 😄 😁 😆 😅 😂 🙂 🙃 😉 😍 🥰",
                "🥳 😎 🤔 😴 😭 😡 😇 🤩 🫶 ❤️ 💜 ✨",
                "👍 👎 👏 🙌 🙏 💯 🔥 🎉 🌈 ⭐ 🚀 💡"
            )
            val emojiHeight = dp(DroidPrefs.int(this, DroidPrefs.KEY_HEIGHT, 43).coerceIn(34, 54))
            emojiRows.forEach { row ->
                val list = row.split(" ").filter { it.isNotBlank() }
                addKeyRow(list.map { key(it, 1f) { commit(it) } }, emojiHeight)
            }
            addKeyRow(listOf(
                key("ABC", 1.3f) { emojiMode = false; rebuildKeys() },
                key("space", 4f) { commit(" ") },
                key("⌫", 1.3f) { backspace() }
            ), emojiHeight)
            return
        }

        if (numericMode) {
            val numericHeight = dp(DroidPrefs.int(this, DroidPrefs.KEY_HEIGHT, 43).coerceIn(34, 54))
            addKeyRow("1234567890".map { key(it.toString(), 1f) { commit(it.toString()) } }, numericHeight)
            addKeyRow(listOf("@", "#", "$", "%", "&", "-", "+", "(", ")").map { key(it, 1f) { commit(it) } }, numericHeight)
            addKeyRow(listOf("*", "/", ":", ";", "!", "?", "\"", "'", "⌫").map { label ->
                if (label == "⌫") key(label, 1.2f, "delete-back-2-line") { backspace() } else key(label, 1f) { commit(label) }
            }, numericHeight)
            addBottomRow()
            return
        }

        val keyHeight = dp(DroidPrefs.int(this, DroidPrefs.KEY_HEIGHT, 43).coerceIn(34, 54))
        if (DroidPrefs.bool(this, DroidPrefs.NUMBER_ROW, true)) {
            addKeyRow("1234567890".map { key(it.toString(), 1f) { commit(it.toString()) } }, (keyHeight - dp(5)).coerceAtLeast(dp(29)))
        }
        val first = "qwertyuiop".map { ch -> key(if (shift) ch.uppercase() else ch.toString(), 1f) { commit(if (shift) ch.uppercase() else ch.toString()); shift = false } }
        val second = "asdfghjkl".map { ch -> key(if (shift) ch.uppercase() else ch.toString(), 1f) { commit(if (shift) ch.uppercase() else ch.toString()); shift = false } }
        val third = mutableListOf(key("⇧", 1.35f, "arrow-up-line") { shift = !shift; rebuildKeys() })
        "zxcvbnm".forEach { ch -> third.add(key(if (shift) ch.uppercase() else ch.toString(), 1f) { commit(if (shift) ch.uppercase() else ch.toString()); shift = false }) }
        third.add(key("⌫", 1.35f, "delete-back-2-line") { backspace() })
        addKeyRow(first, keyHeight)
        addKeyRow(second, keyHeight, horizontalInset = dp(12))
        addKeyRow(third, keyHeight)
        addBottomRow()
        updateSuggestions()
    }

    private data class KeySpec(val label: String, val weight: Float, val glyph: String? = null, val action: () -> Unit)

    private fun key(label: String, weight: Float, glyph: String? = null, action: () -> Unit) = KeySpec(label, weight, glyph, action)

    private fun addKeyRow(keys: List<KeySpec>, height: Int, horizontalInset: Int = 0) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(horizontalInset, dp(2), horizontalInset, dp(3))
        }
        keys.forEach { spec ->
            val keyView = TextView(this).apply {
                text = spec.label
                gravity = Gravity.CENTER
                textSize = if (spec.label.length > 2) 10f else DroidPrefs.int(this@DroidTypeImeService, DroidPrefs.KEY_TEXT_SIZE, 17).toFloat().coerceIn(14f, 22f)
                setTextColor(if (spec.glyph != null || spec.label in listOf("⇧", "⌫", "?123", "ABC", "↵")) colors.accent else colors.text)
                includeFontPadding = false
                tag = when (spec.label) {
                    "English (US)" -> "space"
                    "↵", "Go", "Send", "Next", "⌕" -> "enter"
                    else -> null
                }
                background = keyBackground()
                elevation = if (DroidPrefs.text(this@DroidTypeImeService, DroidPrefs.KEY_STYLE, "Soft") == "Soft") dp(1).toFloat() else 0f
                isClickable = true
                isFocusable = true
                spec.glyph?.let { RemixIcons.apply(this@DroidTypeImeService, this, it, spec.label) }
                setOnClickListener {
                    animateKey(this)
                    performHapticFeedback()
                    playKeySound()
                    spec.action()
                }
            }
            val lp = LinearLayout.LayoutParams(0, height, spec.weight).apply {
                val gap = dp(DroidPrefs.int(this@DroidTypeImeService, DroidPrefs.KEY_GAP, 2).coerceIn(0, 5))
                marginStart = gap
                marginEnd = gap
            }
            row.addView(keyView, lp)
        }
        keyArea.addView(row, LinearLayout.LayoutParams(-1, height + dp(5)))
    }

    private fun addBottomRow() {
        val bottom = mutableListOf<KeySpec>()
        bottom += key(if (numericMode) "ABC" else "?123", 1.25f) { numericMode = !numericMode; rebuildKeys() }
        bottom += key(",", 0.75f) { commit(",") }
        bottom += key("English (US)", 3.5f) { commit(" "); shift = false }
        bottom += key(".", 0.75f) { commit(".") }
        bottom += key(actionLabel(), 1.25f) { performEnter() }
        val bottomHeight = dp((DroidPrefs.int(this, DroidPrefs.KEY_HEIGHT, 43) + 3).coerceIn(37, 57))
        addKeyRow(bottom, bottomHeight)
    }

    private fun surfaceBackground(): GradientDrawable {
        val hasPhoto = DroidPrefs.text(this, DroidPrefs.BACKGROUND_URI, "").isNotBlank()
        val alpha = if (hasPhoto) 188 else 246
        return rounded(withAlpha(colors.keyboard, alpha), dp(20).toFloat(), 0x22FFFFFF, dp(1))
    }

    private fun keyBackground(): GradientDrawable {
        val opacity = DroidPrefs.int(this, DroidPrefs.KEY_OPACITY, 100).coerceIn(40, 100)
        val fill = withAlpha(colors.key, opacity * 255 / 100)
        val style = DroidPrefs.text(this, DroidPrefs.KEY_STYLE, "Soft")
        val radius = when (style) {
            "Square" -> dp(5).toFloat()
            "Pill" -> dp(24).toFloat()
            else -> dp(DroidPrefs.int(this, DroidPrefs.KEY_ROUNDNESS, 10).coerceIn(4, 28)).toFloat()
        }
        return when (style) {
            "Outline" -> rounded(withAlpha(colors.key, opacity * 255 / 100), radius, withAlpha(colors.accent, 150), dp(1))
            else -> rounded(fill, radius)
        }
    }

    private fun actionLabel(): String {
        return when (currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
            EditorInfo.IME_ACTION_GO -> "Go"
            EditorInfo.IME_ACTION_SEARCH -> "⌕"
            EditorInfo.IME_ACTION_SEND -> "Send"
            EditorInfo.IME_ACTION_NEXT -> "Next"
            else -> "↵"
        }
    }

    private fun animateKey(view: View) {
        when (DroidPrefs.text(this, DroidPrefs.ANIMATION, "Pop")) {
            "Pop" -> view.animate().scaleX(0.88f).scaleY(0.88f).setDuration(65).withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
            }.start()
            "Bounce" -> view.animate().translationY(-dp(5).toFloat()).setDuration(75).withEndAction {
                view.animate().translationY(0f).setDuration(110).start()
            }.start()
            "Confetti" -> if (view.contentDescription == "confetti-key") confetti.burst()
        }
        if (DroidPrefs.text(this, DroidPrefs.ANIMATION, "Pop") == "Confetti" && (view.tag == "space" || view.tag == "enter")) confetti.burst()
    }

    @Suppress("DEPRECATION")
    private fun performHapticFeedback() {
        if (!DroidPrefs.bool(this, DroidPrefs.HAPTICS, true)) return
        try {
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) {
                val duration = DroidPrefs.int(this, DroidPrefs.HAPTIC_STRENGTH, 12).coerceIn(4, 25).toLong()
                vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                val duration = DroidPrefs.int(this, DroidPrefs.HAPTIC_STRENGTH, 12).coerceIn(4, 25).toLong()
                vibrator.vibrate(duration)
            }
        } catch (_: Exception) { }
    }

    private fun playKeySound() {
        if (!DroidPrefs.bool(this, DroidPrefs.SOUNDS, true)) return
        val custom = DroidPrefs.text(this, DroidPrefs.CUSTOM_SOUND_URI, "")
        if (custom.isNotBlank()) {
            try {
                customPlayer?.release()
                customPlayer = MediaPlayer.create(this, Uri.parse(custom))?.apply {
                    setVolume(0.28f, 0.28f)
                    setOnCompletionListener { player -> player.release(); if (customPlayer === player) customPlayer = null }
                    start()
                }
                if (customPlayer != null) return
            } catch (_: Exception) { }
        }
        try {
            if (toneGenerator == null) toneGenerator = ToneGenerator(AudioManager.STREAM_SYSTEM, 28)
            val tone = when (DroidPrefs.text(this, DroidPrefs.SOUND_STYLE, "Soft")) {
                "Pop" -> ToneGenerator.TONE_PROP_ACK
                "Mechanical" -> ToneGenerator.TONE_PROP_BEEP
                "Bubble" -> ToneGenerator.TONE_PROP_PROMPT
                else -> ToneGenerator.TONE_PROP_NACK
            }
            toneGenerator?.startTone(tone, 28)
        } catch (_: Exception) { }
    }

    private fun commit(value: String) {
        currentInputConnection?.commitText(value, 1)
        updateSuggestions()
    }

    private fun backspace() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(2, 0)
        if (!before.isNullOrEmpty() && before.length >= 2 && Character.isSurrogatePair(before[before.length - 2], before[before.length - 1])) {
            ic.deleteSurroundingText(2, 0)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        updateSuggestions()
    }

    private fun performEnter() {
        val ic = currentInputConnection ?: return
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        when (action) {
            EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_SEARCH, EditorInfo.IME_ACTION_SEND,
            EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_DONE -> ic.performEditorAction(action)
            else -> ic.commitText("\n", 1)
        }
        updateSuggestions()
    }

    private fun updateSuggestions() {
        if (!::suggestionRow.isInitialized) return
        suggestionRow.removeAllViews()
        if (!DroidPrefs.bool(this, DroidPrefs.PREDICTION, true) || numericMode || emojiMode || DroidPrefs.bool(this, "runtime_password", false)) {
            suggestionRow.visibility = View.GONE
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        val prefix = Regex("[\\p{L}']+$").find(before)?.value.orEmpty()
        if (prefix.isBlank()) {
            suggestionRow.visibility = View.GONE
            return
        }
        suggestionRow.visibility = View.VISIBLE
        val candidates = SuggestionEngine.suggest(prefix)
        if (candidates.isEmpty()) {
            suggestionRow.visibility = View.GONE
            return
        }
        candidates.forEachIndexed { index, word ->
            val label = TextView(this).apply {
                text = word
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(if (index == 1) colors.accent else colors.text)
                setOnClickListener {
                    val ic = currentInputConnection ?: return@setOnClickListener
                    if (prefix.isNotEmpty()) ic.deleteSurroundingText(prefix.length, 0)
                    ic.commitText(if (prefix.isNotEmpty()) "$word " else "$word ", 1)
                    updateSuggestions()
                }
            }
            suggestionRow.addView(label, LinearLayout.LayoutParams(0, -1, 1f))
        }
        if (prefix.isNotEmpty()) {
            val divider = View(this).apply { setBackgroundColor(0x33444466) }
            suggestionRow.addView(divider, LinearLayout.LayoutParams(dp(1), dp(17)))
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
}
