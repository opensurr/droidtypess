package com.droidtype.keyboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var page: LinearLayout
    private var scrollContainer: ScrollView? = null
    private val pageBackground = Color.rgb(245, 247, 251)
    private val cardColor = Color.WHITE
    private val ink = Color.rgb(29, 38, 53)
    private val muted = Color.rgb(111, 123, 143)
    private val accent get() = DroidPrefs.themeColors(this).accent
    private val requestBackground = 4101
    private val requestSound = 4102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = pageBackground
        window.navigationBarColor = pageBackground
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        buildPage()
    }

    override fun onResume() {
        super.onResume()
        if (::page.isInitialized) updateStatus()
    }

    private fun buildPage() {
        val previousScrollY = scrollContainer?.scrollY ?: 0
        val scroll = ScrollView(this).apply {
            setBackgroundColor(pageBackground)
            isFillViewport = true
            clipToPadding = false
        }
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(34))
        }
        scroll.addView(page, ViewGroup.LayoutParams(-1, -2))
        scrollContainer = scroll
        setContentView(scroll)

        addHeader()
        addHeroPreview()
        addSetupCard()

        sectionLabel("PERSONALIZE", "Make the keyboard feel right")
        addAppearanceCard()
        addLayoutCard()

        sectionLabel("TYPING", "Helpful tools that stay on your device")
        addTypingCard()

        sectionLabel("FEEL", "Tune every tap")
        addSoundCard()
        addPrivacyCard()

        page.addView(label("DROIDTYPE  ·  BUILT FOR YOUR HANDS", 10f, muted, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, dp(4))
        })
        updateStatus()
        scroll.post { scroll.scrollTo(0, previousScrollY) }
    }

    private fun addHeader() {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val icon = ImageView(this).apply {
            setImageResource(R.drawable.droidtype_icon)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.WHITE, dp(15).toFloat())
            clipToOutline = true
        }
        header.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))

        val names = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, 0, 0)
        }
        names.addView(label("DroidType", 21f, ink, true))
        names.addView(label("Keyboard studio", 12f, muted))
        header.addView(names, LinearLayout.LayoutParams(0, -2, 1f))

        val version = label("BETA", 10f, accent, true).apply {
            gravity = Gravity.CENTER
            background = rounded(withAlpha(accent, 24), dp(20).toFloat())
            setPadding(dp(11), dp(7), dp(11), dp(7))
        }
        header.addView(version)
        page.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(18) })
    }

    private fun addHeroPreview() {
        val hero = card().apply {
            setPadding(dp(17), dp(17), dp(17), dp(14))
        }
        hero.addView(label("YOUR KEYBOARD, YOUR WAY", 10f, accent, true))
        hero.addView(label("A calmer way to type.", 23f, ink, true).apply {
            setPadding(0, dp(6), 0, dp(4))
        })
        hero.addView(label("A familiar layout with the details tuned by you.", 12f, muted))

        val preview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(DroidPrefs.themeColors(this@MainActivity).keyboard, dp(16).toFloat())
            setPadding(dp(7), dp(8), dp(7), dp(8))
        }
        addPreviewRow(preview, "1  2  3  4  5  6  7  8  9  0")
        addPreviewRow(preview, "Q  W  E  R  T  Y  U  I  O  P")
        addPreviewRow(preview, "A  S  D  F  G  H  J  K  L")
        addPreviewRow(preview, "⇧   Z  X  C  V  B  N  M   ⌫")
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, 0)
        }
        listOf("?123" to 1f, "," to .7f, "English (US)" to 3.5f, "." to .7f, "↵" to 1f).forEach { (text, weight) ->
            val keyView = label(text, if (text.length > 2) 9f else 11f, ink, text == "↵").apply {
                gravity = Gravity.CENTER
                setTextColor(DroidPrefs.themeColors(this@MainActivity).text)
                background = rounded(DroidPrefs.themeColors(this@MainActivity).key, dp(7).toFloat())
                setPadding(dp(2), dp(7), dp(2), dp(7))
            }
            bottom.addView(keyView, LinearLayout.LayoutParams(0, -2, weight).apply {
                marginStart = dp(2)
                marginEnd = dp(2)
            })
        }
        preview.addView(bottom)
        hero.addView(preview, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        page.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(13) })
    }

    private fun addPreviewRow(parent: LinearLayout, text: String) {
        val theme = DroidPrefs.themeColors(this)
        val row = label(text, 10f, theme.text, true).apply {
            gravity = Gravity.CENTER
            background = rounded(theme.key, dp(7).toFloat())
            setPadding(dp(3), dp(7), dp(3), dp(7))
        }
        parent.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(4)
        })
    }

    private fun addSetupCard() {
        val c = card()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val textBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textBlock.addView(label("Keyboard setup", 15f, ink, true))
        val status = label("Checking…", 12f, muted).apply { tag = "setup_status"; setPadding(0, dp(4), 0, 0) }
        textBlock.addView(status)
        row.addView(textBlock, LinearLayout.LayoutParams(0, -2, 1f))
        val dot = label("●", 12f, Color.rgb(64, 169, 119), true)
        row.addView(dot)
        c.addView(row)

        c.addView(label("Enable DroidType, then choose it as your current keyboard.", 12f, muted).apply {
            setPadding(0, dp(7), 0, dp(12))
        })
        c.addView(primaryButton("Enable keyboard") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        c.addView(secondaryButton("Choose DroidType") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(8) })
        page.addView(c, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
    }

    private fun updateStatus() {
        val enabled = (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .enabledInputMethodList.any { it.packageName == packageName }
        val selectedId = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty()
        val selected = selectedId.contains(packageName)
        page.findViewWithTag<TextView>("setup_status")?.apply {
            text = when {
                selected -> "Selected and ready"
                enabled -> "Enabled · choose it to start typing"
                else -> "Not enabled yet"
            }
            setTextColor(if (selected) Color.rgb(44, 145, 100) else if (enabled) accent else muted)
        }
    }

    private fun sectionLabel(title: String, subtitle: String) {
        page.addView(label(title, 10f, accent, true).apply {
            setPadding(dp(2), dp(14), 0, dp(4))
        })
        page.addView(label(subtitle, 12f, muted).apply {
            setPadding(dp(2), 0, 0, dp(10))
        })
    }

    private fun addAppearanceCard() {
        val c = card()
        c.addView(label("Color theme", 14f, ink, true))
        val themes = listOf(
            "Classic" to 0xFFE8ECF4.toInt(),
            "Midnight" to 0xFF171B26.toInt(),
            "Ocean" to 0xFFE7F1F7.toInt(),
            "Lilac" to 0xFFF0EBF8.toInt(),
            "Mint" to 0xFFE9F3EC.toInt(),
            "Rose" to 0xFFF8EAF0.toInt(),
            "Sand" to 0xFFF3EEE5.toInt()
        )
        val themeStrip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val selectedTheme = DroidPrefs.text(this, DroidPrefs.THEME, "Classic")
        themes.forEach { (name, color) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(7), dp(7), dp(7), dp(6))
                background = rounded(if (name == selectedTheme) withAlpha(accent, 26) else Color.TRANSPARENT, dp(12).toFloat(), if (name == selectedTheme) accent else Color.TRANSPARENT, dp(1))
                isClickable = true
                setOnClickListener {
                    DroidPrefs.put(this@MainActivity, DroidPrefs.THEME, name)
                    buildPage()
                }
            }
            val swatch = View(this).apply {
                background = rounded(color, dp(20).toFloat(), 0x22000000, dp(1))
            }
            item.addView(swatch, LinearLayout.LayoutParams(dp(30), dp(30)))
            item.addView(label(name, 9f, if (name == selectedTheme) accent else muted, name == selectedTheme).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(5), 0, 0)
            })
            themeStrip.addView(item, LinearLayout.LayoutParams(dp(66), -2).apply { marginEnd = dp(4) })
        }
        val themeScroll = android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(themeStrip)
        }
        c.addView(themeScroll, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        addDivider(c)
        c.addView(label("Background image", 14f, ink, true))
        c.addView(label("Use a photo as the keyboard backdrop. This is only a keyboard theme background—not a chat attachment feature.", 11f, muted).apply {
            setPadding(0, dp(4), 0, dp(8))
        })
        c.addView(secondaryButton("Choose background photo") { pickBackground() })
        c.addView(tertiaryButton("Remove background photo") {
            DroidPrefs.put(this, DroidPrefs.BACKGROUND_URI, "")
            Toast.makeText(this, "Keyboard background removed", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, dp(39)).apply { topMargin = dp(7) })
        addSlider(c, "Background blur", DroidPrefs.BLUR, 0, 40, 16, "")
        addSlider(c, "Key transparency", DroidPrefs.KEY_OPACITY, 40, 100, 100, "%")

        addDivider(c)
        c.addView(label("Keycap shape", 14f, ink, true))
        addChoiceStrip(c, listOf("Soft", "Square", "Outline", "Pill"), DroidPrefs.text(this, DroidPrefs.KEY_STYLE, "Soft")) {
            DroidPrefs.put(this, DroidPrefs.KEY_STYLE, it)
        }
        addSlider(c, "Corner roundness", DroidPrefs.KEY_ROUNDNESS, 4, 28, 10, "")
        page.addView(c, cardParams())
    }

    private fun addLayoutCard() {
        val c = card()
        c.addView(label("Keyboard position", 14f, ink, true))
        addChoiceStrip(c, listOf("Left", "Center", "Right"), DroidPrefs.text(this, DroidPrefs.ALIGNMENT, "Center")) {
            DroidPrefs.put(this, DroidPrefs.ALIGNMENT, it)
        }
        addSlider(c, "Keyboard width", DroidPrefs.KEYBOARD_WIDTH, 60, 100, 96, "%")
        addSlider(c, "Key height", DroidPrefs.KEY_HEIGHT, 34, 54, 43, " dp")
        addSlider(c, "Space between keys", DroidPrefs.KEY_GAP, 0, 5, 2, " dp")
        addSlider(c, "Letter size", DroidPrefs.KEY_TEXT_SIZE, 14, 22, 17, " sp")
        addDivider(c)
        addSwitch(c, "Number row", "Keep 1–0 above the letters", DroidPrefs.NUMBER_ROW, true)
        addSwitch(c, "Emoji shortcut", "Show the emoji button in the top toolbar", DroidPrefs.EMOJI_KEY, true)
        c.addView(label("Tip: drag the small handle above the keyboard to switch between left, center, and right alignment.", 11f, muted).apply {
            setPadding(0, dp(7), 0, 0)
        })
        page.addView(c, cardParams())
    }

    private fun addTypingCard() {
        val c = card()
        addSwitch(c, "Word suggestions", "Show three local suggestions while typing", DroidPrefs.PREDICTION, true)
        c.addView(label("Suggestions use a small built-in English word list. Your keystrokes are not sent to a server.", 11f, muted).apply {
            setPadding(0, dp(6), 0, 0)
        })
        page.addView(c, cardParams())
    }

    private fun addSoundCard() {
        val c = card()
        c.addView(label("Key press animation", 13f, ink, true))
        addChoiceStrip(c, listOf("Pop", "Bounce", "Confetti", "None"), DroidPrefs.text(this, DroidPrefs.ANIMATION, "Pop")) {
            DroidPrefs.put(this, DroidPrefs.ANIMATION, it)
        }
        addDivider(c)
        addSwitch(c, "Key sounds", "Play a soft tone on each key", DroidPrefs.SOUNDS, true)
        addSwitch(c, "Haptic feedback", "A short vibration on key press", DroidPrefs.HAPTICS, true)
        c.addView(label("Sound style", 13f, ink, true).apply { setPadding(0, dp(8), 0, dp(5)) })
        addSpinner(c, listOf("Soft", "Pop", "Mechanical", "Bubble"), DroidPrefs.text(this, DroidPrefs.SOUND_STYLE, "Soft")) {
            DroidPrefs.put(this, DroidPrefs.SOUND_STYLE, it)
        }
        addSlider(c, "Vibration duration", DroidPrefs.HAPTIC_STRENGTH, 4, 25, 12, " ms")
        c.addView(secondaryButton("Import custom sound") { pickSound() }, LinearLayout.LayoutParams(-1, dp(43)).apply { topMargin = dp(9) })
        c.addView(label("Open sound libraries", 13f, ink, true).apply { setPadding(0, dp(12), 0, dp(5)) })
        addExternalLink(c, "Kenney · CC0 sounds", "https://kenney.nl/assets")
        addExternalLink(c, "OpenGameArt · sound effects", "https://opengameart.org/art-search-advanced?keys=interface+sound")
        addExternalLink(c, "Freesound · CC0 search", "https://freesound.org/search/?q=keyboard&f=license:%22Creative+Commons+0%22")
        page.addView(c, cardParams())
    }

    private fun addPrivacyCard() {
        val c = card()
        c.addView(label("Privacy", 14f, ink, true))
        c.addView(label("DroidType works offline for typing and predictions. It does not request Internet access or collect typed text. A custom background and custom sound remain stored on your device.", 11f, muted).apply {
            setPadding(0, dp(5), 0, dp(10))
        })
        c.addView(tertiaryButton("Reset all customizations") {
            AlertDialog.Builder(this)
                .setTitle("Reset DroidType?")
                .setMessage("This restores the default theme, layout, animations, sounds, and typing settings.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset") { _, _ ->
                    DroidPrefs.prefs(this).edit().clear().apply()
                    buildPage()
                }
                .show()
        })
        page.addView(c, cardParams())
    }

    private fun addSwitch(parent: LinearLayout, title: String, subtitle: String, key: String, fallback: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(7), 0, dp(7))
        }
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(label(title, 13f, ink, true))
        labels.addView(label(subtitle, 10f, muted).apply { setPadding(0, dp(3), 0, 0) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        val toggle = Switch(this).apply {
            isChecked = DroidPrefs.bool(this@MainActivity, key, fallback)
            thumbTintList = ColorStateList.valueOf(if (isChecked) accent else Color.rgb(195, 202, 213))
            trackTintList = ColorStateList.valueOf(withAlpha(accent, 70))
            setOnCheckedChangeListener { _, checked ->
                DroidPrefs.put(this@MainActivity, key, checked)
                thumbTintList = ColorStateList.valueOf(if (checked) accent else Color.rgb(195, 202, 213))
            }
        }
        row.addView(toggle)
        parent.addView(row, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addChoiceStrip(parent: LinearLayout, choices: List<String>, selected: String, onPick: (String) -> Unit) {
        val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        choices.forEach { choice ->
            val active = choice == selected
            val chip = label(choice, 11f, if (active) Color.WHITE else muted, active).apply {
                gravity = Gravity.CENTER
                background = rounded(if (active) accent else Color.rgb(242, 244, 248), dp(12).toFloat())
                setPadding(dp(13), dp(10), dp(13), dp(10))
                isClickable = true
                isFocusable = true
                setOnClickListener { onPick(choice); buildPage() }
            }
            strip.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginEnd = dp(5)
            })
        }
        parent.addView(strip, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(9)
            bottomMargin = dp(4)
        })
    }

    private fun addSlider(
        parent: LinearLayout,
        title: String,
        key: String,
        min: Int,
        max: Int,
        fallback: Int,
        suffix: String
    ) {
        val minimum = min
        val maximum = max
        val currentValue = DroidPrefs.int(this, key, fallback).coerceIn(minimum, maximum)
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(label(title, 12f, muted), LinearLayout.LayoutParams(0, -2, 1f))
        val valueLabel = label("$currentValue$suffix", 11f, ink, true)
        top.addView(valueLabel)
        parent.addView(top, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val seek = SeekBar(this).apply {
            this.max = maximum - minimum
            progress = currentValue - minimum
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = progress + minimum
                    valueLabel.text = "$value$suffix"
                    if (fromUser) DroidPrefs.put(this@MainActivity, key, value)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        parent.addView(seek, LinearLayout.LayoutParams(-1, dp(34)))
    }

    private fun addSpinner(parent: LinearLayout, values: List<String>, selected: String, onPick: (String) -> Unit) {
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, values).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            background = rounded(Color.rgb(242, 244, 248), dp(11).toFloat())
            setPadding(dp(10), 0, dp(10), 0)
            setSelection(values.indexOf(selected).coerceAtLeast(0))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    onPick(values[position])
                }
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            }
        }
        parent.addView(spinner, LinearLayout.LayoutParams(-1, dp(43)))
    }

    private fun addExternalLink(parent: LinearLayout, title: String, url: String) {
        parent.addView(tertiaryButton("↗  $title") {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            catch (_: Exception) { Toast.makeText(this, "No browser available", Toast.LENGTH_SHORT).show() }
        }, LinearLayout.LayoutParams(-1, dp(38)).apply { topMargin = dp(6) })
    }

    private fun addDivider(parent: LinearLayout) {
        parent.addView(View(this).apply { setBackgroundColor(Color.rgb(235, 238, 244)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(15); bottomMargin = dp(13) })
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(cardColor, dp(18).toFloat(), 0x100E1B2B, dp(1))
        setPadding(dp(15), dp(15), dp(15), dp(15))
    }

    private fun cardParams() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }

    private fun primaryButton(text: String, action: () -> Unit) = button(text, accent, Color.WHITE, action)
    private fun secondaryButton(text: String, action: () -> Unit) = button(text, Color.rgb(239, 242, 248), ink, action)
    private fun tertiaryButton(text: String, action: () -> Unit) = button(text, Color.TRANSPARENT, muted, action)

    private fun button(text: String, color: Int, textColor: Int, action: () -> Unit): TextView = label(text, 12f, textColor, true).apply {
        gravity = Gravity.CENTER
        background = rounded(color, dp(12).toFloat())
        setPadding(dp(12), dp(12), dp(12), dp(12))
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) = textView(this, text, size, color, bold)

    private fun pickBackground() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try { startActivityForResult(intent, requestBackground) }
        catch (_: Exception) { Toast.makeText(this, "No image picker found", Toast.LENGTH_SHORT).show() }
    }

    private fun pickSound() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try { startActivityForResult(intent, requestSound) }
        catch (_: Exception) { Toast.makeText(this, "No audio picker found", Toast.LENGTH_SHORT).show() }
    }

    @Deprecated("Document picker result callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        catch (_: Exception) { }
        when (requestCode) {
            requestBackground -> {
                DroidPrefs.put(this, DroidPrefs.BACKGROUND_URI, uri.toString())
                Toast.makeText(this, "Background saved", Toast.LENGTH_SHORT).show()
            }
            requestSound -> {
                DroidPrefs.put(this, DroidPrefs.CUSTOM_SOUND_URI, uri.toString())
                Toast.makeText(this, "Custom sound saved", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)
}
