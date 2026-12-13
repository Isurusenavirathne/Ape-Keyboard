package com.secure.sinhalakeyboard

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.emoji2.bundled.BundledEmojiCompatConfig
import androidx.emoji2.text.EmojiCompat
import com.secure.sinhalakeyboard.databinding.KeyboardViewBinding
import com.secure.sinhalakeyboard.emoji.EmojiAdapter
import com.secure.sinhalakeyboard.emoji.EmojiData
import com.secure.sinhalakeyboard.emoji.EmojiItem
import androidx.recyclerview.widget.GridLayoutManager
import com.secure.sinhalakeyboard.engine.PhoneticEngine
import com.secure.sinhalakeyboard.engine.SinhalaComposer
import com.secure.sinhalakeyboard.engine.SuggestionEngine
import com.secure.sinhalakeyboard.model.KeyModel
import com.secure.sinhalakeyboard.model.KeyType
import com.secure.sinhalakeyboard.model.LongPressItem
import com.secure.sinhalakeyboard.model.LongPressMap
import com.secure.sinhalakeyboard.ui.SinhalaKeyboardLayout

enum class ActiveLanguage {
    SINHALA_WIJESEKARA,
    SINHALA_PHONETIC,
    ENGLISH,
    SYMBOLS,
    SYMBOLS_PAGE_2
}

enum class ActivePanel {
    KEYBOARD,
    EMOJI,
    CLIPBOARD
}

class SinhalaIME : InputMethodService() {

    private lateinit var binding: KeyboardViewBinding
    private lateinit var prefs: KeyboardPreferences
    private val composer = SinhalaComposer()
    private val phoneticEngine = PhoneticEngine()
    private val suggestionEngine = SuggestionEngine()

    private var activeLanguage = ActiveLanguage.SINHALA_WIJESEKARA
    private var activePanel = ActivePanel.KEYBOARD
    private var isShiftActive = false
    private var isCapsLockActive = false
    private var isPasswordField = false
    private var lastShiftPressTime: Long = 0
    private var lastSpacePressTime: Long = 0

    private var vibrator: Vibrator? = null

    // Handlers for Continuous Repeat & Long-press
    private val mainHandler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null
    private var longPressRunnable: Runnable? = null
    private var isLongPressActive = false

    // Cache of key cell layouts per row to ensure 0ms lag
    private val row0Cells = mutableListOf<KeyCellHolder>()
    private val row1Cells = mutableListOf<KeyCellHolder>()
    private val row2Cells = mutableListOf<KeyCellHolder>()
    private val row3Cells = mutableListOf<KeyCellHolder>()
    private val row4Cells = mutableListOf<KeyCellHolder>()

    // Emoji State
    private var selectedEmojiCategory = "🕒 Recent"
    private lateinit var emojiAdapter: EmojiAdapter

    class KeyCellHolder(
        val root: FrameLayout,
        val mainText: TextView,
        val cornerHint: TextView
    )

    override fun onCreate() {
        super.onCreate()
        prefs = KeyboardPreferences(this)
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        
        try {
            EmojiCompat.init(BundledEmojiCompatConfig(this))
        } catch (_: Exception) {}
        
        EmojiData.init(this)
    }

    override fun onCreateInputView(): View {
        binding = KeyboardViewBinding.inflate(LayoutInflater.from(this))
        clearRowCellCaches()
        setupTopBar()
        setupEmojiPanel()
        setupClipboardPanel()
        applyTheme()
        updateLanguageTabs()
        showPanel(ActivePanel.KEYBOARD)
        renderKeyboardFast()
        return binding.root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        isShiftActive = false
        isCapsLockActive = false
        composer.reset()
        finishPhoneticComposing()
        hideLongPressBubble()

        if (activeLanguage == ActiveLanguage.SINHALA_WIJESEKARA || activeLanguage == ActiveLanguage.SINHALA_PHONETIC) {
            activeLanguage = if (prefs.sinhalaModeIndex == 1) ActiveLanguage.SINHALA_PHONETIC else ActiveLanguage.SINHALA_WIJESEKARA
        }

        // Check if sensitive password field
        isPasswordField = checkIsPasswordField(info)

        applyTheme()
        updateLanguageTabs()
        showPanel(ActivePanel.KEYBOARD)
        updateShiftStateForEnglish()
        renderKeyboardFast()
    }

    override fun onEvaluateFullscreenMode(): Boolean {
        return false
    }

    override fun onEvaluateInputViewShown(): Boolean {
        super.onEvaluateInputViewShown()
        return true
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (::binding.isInitialized) {
            clearRowCellCaches()
            showPanel(activePanel)
            renderKeyboardFast()
        }
    }

    private fun clearRowCellCaches() {
        row0Cells.clear()
        row1Cells.clear()
        row2Cells.clear()
        row3Cells.clear()
        row4Cells.clear()
        if (::binding.isInitialized) {
            binding.rowNumber.removeAllViews()
            binding.row1.removeAllViews()
            binding.row2.removeAllViews()
            binding.row3.removeAllViews()
            binding.row4.removeAllViews()
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (activeLanguage == ActiveLanguage.ENGLISH && !isCapsLockActive) {
            val info = currentInputEditorInfo ?: return
            val capsMode = currentInputConnection?.getCursorCapsMode(info.inputType) ?: 0
            val shouldBeShift = capsMode > 0
            if (isShiftActive != shouldBeShift) {
                isShiftActive = shouldBeShift
                renderKeyboardFast()
            }
        }
    }

    private fun updateShiftStateForEnglish() {
        if (activeLanguage == ActiveLanguage.ENGLISH && !isCapsLockActive) {
            val info = currentInputEditorInfo ?: return
            val capsMode = currentInputConnection?.getCursorCapsMode(info.inputType) ?: 0
            val shouldBeShift = capsMode > 0
            if (isShiftActive != shouldBeShift) {
                isShiftActive = shouldBeShift
                // Note: renderKeyboardFast will be called by caller or here. 
                // We shouldn't call it here to avoid double render if called before renderKeyboardFast.
            }
        }
    }

    private fun checkIsPasswordField(info: EditorInfo?): Boolean {
        if (info == null) return false
        val inputType = info.inputType
        val classType = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        return if (classType == InputType.TYPE_CLASS_TEXT) {
            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        } else if (classType == InputType.TYPE_CLASS_NUMBER) {
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        } else {
            false
        }
    }

    private fun captureSystemClipboard() {
        Thread {
            try {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                if (clipboard?.hasPrimaryClip() == true) {
                    clipboard.primaryClip?.let { clip ->
                        if (clip.itemCount > 0) {
                            val text = clip.getItemAt(0).coerceToText(this@SinhalaIME).toString()
                            if (text.isNotBlank()) {
                                prefs.addClipboardText(text)
                            }
                        }
                    }
                }
            } catch (_: Exception) {}
            
            mainHandler.post {
                if (activePanel == ActivePanel.CLIPBOARD) {
                    renderClipboardVerticalCards()
                }
            }
        }.start()
    }

    private fun setupTopBar() {
        // Emoji Button (Opens Full Emoji Panel)
        binding.btnTopEmoji.setOnClickListener {
            performHaptic()
            if (activePanel == ActivePanel.EMOJI) {
                showPanel(ActivePanel.KEYBOARD)
            } else {
                showPanel(ActivePanel.EMOJI)
            }
        }

        // Clipboard Button (Opens Full Clipboard Panel)
        binding.btnTopClipboard.setOnClickListener {
            performHaptic()
            if (activePanel == ActivePanel.CLIPBOARD) {
                showPanel(ActivePanel.KEYBOARD)
            } else {
                renderClipboardVerticalCards() // Render existing items immediately
                showPanel(ActivePanel.CLIPBOARD)
                if (!isPasswordField) captureSystemClipboard() // Async capture and re-render
            }
        }

        // Settings / More Options
        binding.btnTopMore.setOnClickListener {
            performHaptic()
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        }
    }

    // =========================================================================
    // PANEL SWITCHER (KEYBOARD <-> EMOJI <-> CLIPBOARD)
    // =========================================================================

    private fun handleSpacePress() {
        if (activeLanguage == ActiveLanguage.SINHALA_PHONETIC && phoneticEngine.getBuffer().isNotEmpty()) {
            val finalWord = phoneticEngine.convert(phoneticEngine.getBuffer())
            currentInputConnection?.commitText("$finalWord ", 1)
            phoneticEngine.clear()
            binding.candidateBarScroll.visibility = View.INVISIBLE
        } else {
            finishPhoneticComposing()
            currentInputConnection?.commitText(" ", 1)
        }
    }

    private fun finishPhoneticComposing() {
        if (phoneticEngine.getBuffer().isNotEmpty()) {
            val finalWord = phoneticEngine.convert(phoneticEngine.getBuffer())
            if (finalWord.isNotEmpty()) {
                currentInputConnection?.commitText(finalWord, 1)
            }
            phoneticEngine.clear()
        }
        binding.candidateBarScroll.visibility = View.INVISIBLE
    }

    private fun updateCandidateSuggestions(query: String) {
        if (query.isBlank()) {
            binding.candidateBarScroll.visibility = View.INVISIBLE
            return
        }

        val isSinhala = activeLanguage == ActiveLanguage.SINHALA_WIJESEKARA || activeLanguage == ActiveLanguage.SINHALA_PHONETIC
        val suggestions = suggestionEngine.getSuggestions(query, isSinhala)

        if (suggestions.isEmpty()) {
            binding.candidateBarScroll.visibility = View.INVISIBLE
            return
        }

        binding.candidateContainer.removeAllViews()
        binding.candidateBarScroll.visibility = View.VISIBLE

        for (word in suggestions) {
            val tv = TextView(this).apply {
                text = word
                textSize = 13.5f
                setTextColor(Color.WHITE)
                setBackgroundResource(R.drawable.pill_active_bg)
                setPadding(28, 6, 28, 6)
                gravity = Gravity.CENTER
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(8, 0, 8, 0)
                }
                layoutParams = params

                setOnClickListener {
                    performHaptic()
                    acceptSuggestion(word)
                }
            }
            binding.candidateContainer.addView(tv)
        }
    }

    private fun acceptSuggestion(word: String) {
        if (activeLanguage == ActiveLanguage.SINHALA_PHONETIC) {
            phoneticEngine.clear()
            currentInputConnection?.finishComposingText()
            currentInputConnection?.commitText("$word ", 1)
        } else {
            val before = currentInputConnection?.getTextBeforeCursor(20, 0)?.toString() ?: ""
            val lastWord = before.split(" ", "\n").lastOrNull() ?: ""
            if (lastWord.isNotEmpty()) {
                currentInputConnection?.deleteSurroundingText(lastWord.length, 0)
            }
            currentInputConnection?.commitText("$word ", 1)
        }
        binding.candidateBarScroll.visibility = View.INVISIBLE
    }

    private fun showPanel(panel: ActivePanel) {
        finishPhoneticComposing()
        activePanel = panel
        renderKeyboardFast()
        when (panel) {
            ActivePanel.KEYBOARD -> {
                binding.keysAreaWrapper.visibility = View.VISIBLE
                binding.emojiPanel.visibility = View.GONE
                binding.clipboardPanel.visibility = View.GONE
            }
            ActivePanel.EMOJI -> {
                binding.keysAreaWrapper.visibility = View.GONE
                binding.emojiPanel.visibility = View.VISIBLE
                binding.clipboardPanel.visibility = View.GONE
                selectedEmojiCategory = "🕒 Recent"
                renderEmojiCategoryTabs()
                loadEmojiGrid(selectedEmojiCategory)
            }
            ActivePanel.CLIPBOARD -> {
                binding.keysAreaWrapper.visibility = View.GONE
                binding.emojiPanel.visibility = View.GONE
                binding.clipboardPanel.visibility = View.VISIBLE
                renderClipboardVerticalCards()
            }
        }
    }

    // =========================================================================
    // 1. FULL EMOJI SYSTEM (Categories, Recents, Search, Skin Tones)
    // =========================================================================

    private fun setupEmojiPanel() {
        emojiAdapter = EmojiAdapter(this, prefs) { emoji ->
            performHaptic()
            currentInputConnection?.commitText(emoji, 1)
        }
        binding.emojiRecyclerView.layoutManager = GridLayoutManager(this, 9)
        binding.emojiRecyclerView.adapter = emojiAdapter

        // Return to ABC button
        binding.btnEmojiBackToAbc.setOnClickListener {
            performHaptic()
            showPanel(ActivePanel.KEYBOARD)
        }

        // Space inside Emoji panel
        binding.btnEmojiSpace.setOnClickListener {
            performHaptic()
            currentInputConnection?.commitText(" ", 1)
        }

        // Backspace inside Emoji panel
        binding.btnEmojiBackspace.setOnClickListener {
            performHaptic()
            currentInputConnection?.deleteSurroundingText(1, 0)
        }

        // Clear Search button
        binding.btnClearEmojiSearch.setOnClickListener {
            binding.etEmojiSearch.setText("")
            loadEmojiGrid(selectedEmojiCategory)
        }

        // Real-time Emoji Search
        binding.etEmojiSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim() ?: ""
                binding.btnClearEmojiSearch.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                if (q.isNotEmpty()) {
                    val results = EmojiData.search(q)
                    emojiAdapter.submitList(results)
                } else {
                    loadEmojiGrid(selectedEmojiCategory)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun renderEmojiCategoryTabs() {
        binding.emojiCategoryTabs.removeAllViews()

        // Categories: "🕒 Recent", "😀 Smileys", "👋 People", "🐶 Animals", etc.
        val tabCategories = listOf("🕒 Recent") + EmojiData.categories.keys.toList()

        for (cat in tabCategories) {
            val tabTv = TextView(this).apply {
                val iconOnly = cat.split(" ")[0]
                text = iconOnly
                textSize = 17f
                setPadding(20, 4, 20, 4)
                gravity = Gravity.CENTER

                if (cat == selectedEmojiCategory) {
                    setBackgroundResource(R.drawable.pill_active_bg)
                } else {
                    background = null
                }

                setOnClickListener {
                    performHaptic()
                    selectedEmojiCategory = cat
                    renderEmojiCategoryTabs()
                    binding.etEmojiSearch.setText("")
                    loadEmojiGrid(cat)
                }
            }
            binding.emojiCategoryTabs.addView(tabTv)
        }
    }

    private fun loadEmojiGrid(category: String) {
        if (category == "🕒 Recent") {
            val recents = prefs.getRecentEmojis()
            emojiAdapter.submitList(recents)
        } else {
            val items = EmojiData.categories[category] ?: emptyList()
            emojiAdapter.submitList(items)
        }
    }

    // =========================================================================
    // 2. FULL CLIPBOARD SYSTEM (Pinning, Deleting, Card Previews)
    // =========================================================================

    private fun setupClipboardPanel() {
        // Return to ABC button
        binding.btnClipboardBackToAbc.setOnClickListener {
            performHaptic()
            showPanel(ActivePanel.KEYBOARD)
        }

        // Clear Unpinned button
        binding.btnClipboardClearUnpinned.setOnClickListener {
            performHaptic()
            prefs.clearUnpinned()
            renderClipboardVerticalCards()
        }
    }

    private fun renderClipboardVerticalCards() {
        binding.clipboardItemsVerticalContainer.removeAllViews()
        val items = prefs.getClipboardItems()

        if (items.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "Clipboard is empty\n\nCopy text from any app and it will appear here safely on-device."
                setTextColor(Color.parseColor("#7A8D9F"))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(32, 64, 32, 64)
            }
            binding.clipboardItemsVerticalContainer.addView(emptyTv)
            return
        }

        for (item in items) {
            // Card Container
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = ContextCompat.getDrawable(context, if (item.isPinned) R.drawable.pill_active_bg else R.drawable.key_special_bg)
                setPadding(16, 12, 12, 12)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 4, 0, 4)
                }

                // Tap card to paste at cursor
                setOnClickListener {
                    performHaptic()
                    currentInputConnection?.commitText(item.text, 1)
                }
            }

            // Text Preview
            val textTv = TextView(this).apply {
                text = item.text
                textSize = 13.5f
                setTextColor(if (item.isPinned) Color.parseColor("#F5C542") else Color.WHITE)
                maxLines = 2
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
            }

            // Pin / Unpin Button
            val pinBtn = TextView(this).apply {
                text = if (item.isPinned) "📌" else "📍"
                textSize = 16f
                setPadding(14, 8, 14, 8)
                setOnClickListener {
                    performHaptic()
                    prefs.togglePin(item.id)
                    renderClipboardVerticalCards()
                }
            }

            // Delete Individual Button
            val delBtn = TextView(this).apply {
                text = "🗑️"
                textSize = 14f
                setPadding(12, 8, 8, 8)
                setOnClickListener {
                    performHaptic()
                    prefs.deleteItem(item.id)
                    renderClipboardVerticalCards()
                }
            }

            card.addView(textTv)
            card.addView(pinBtn)
            card.addView(delBtn)

            binding.clipboardItemsVerticalContainer.addView(card)
        }
    }



    // =========================================================================
    // 3. BACK BUTTON HANDLING (Section 18)
    // =========================================================================

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            // If Emoji or Clipboard panel is open, return to keyboard first!
            if (activePanel != ActivePanel.KEYBOARD) {
                showPanel(ActivePanel.KEYBOARD)
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    // =========================================================================
    // 4. MAIN SINHALA KEYBOARD SYSTEM (Preserved 100%)
    // =========================================================================

    private fun applyTheme() {
        when (prefs.themeIndex) {
            1 -> {
                binding.keyboardRoot.setBackgroundColor(Color.parseColor("#F0F3F6"))
                binding.topBar.setBackgroundColor(Color.parseColor("#E2E7ED"))
            }
            2 -> {
                binding.keyboardRoot.setBackgroundColor(Color.BLACK)
                binding.topBar.setBackgroundColor(Color.BLACK)
            }
            3 -> {
                binding.keyboardRoot.setBackgroundColor(Color.parseColor("#111822"))
                binding.topBar.setBackgroundColor(Color.parseColor("#0D131C"))
            }
            4 -> {
                val uriStr = prefs.customImageUri
                var loaded = false
                if (!uriStr.isNullOrEmpty()) {
                    try {
                        val uri = android.net.Uri.parse(uriStr)
                        val inputStream = contentResolver.openInputStream(uri)
                        val drawable = android.graphics.drawable.Drawable.createFromStream(inputStream, uriStr)
                        if (drawable != null) {
                            binding.keyboardRoot.background = drawable
                            loaded = true
                        }
                    } catch (_: Exception) {}
                }
                if (!loaded) {
                    binding.keyboardRoot.setBackgroundColor(Color.parseColor("#252C34"))
                }
                binding.topBar.setBackgroundColor(Color.parseColor("#CC182028"))
            }
            else -> {
                binding.keyboardRoot.setBackgroundColor(Color.parseColor("#252C34"))
                binding.topBar.setBackgroundColor(Color.parseColor("#20262E"))
            }
        }
    }

    private fun getPhoneticHintForKey(keyLabel: String, isShift: Boolean): String? {
        val label = if (isShift) keyLabel.uppercase() else keyLabel.lowercase()
        return when (label) {
            "z", "x" -> "ං"
            "H" -> "ඃ"
            else -> null
        }
    }

    private fun updateLanguageTabs() {
        // Toolbar language buttons removed, language is shown on the spacebar.
    }

    private fun renderKeyboardFast() {
        if (!::binding.isInitialized) return
        val density = resources.displayMetrics.density
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val baseRowHeightDp = if (isLandscape) {
            when (prefs.heightLevel) {
                0 -> 28
                1 -> 34
                2 -> 38
                3 -> 42
                else -> 34
            }
        } else {
            prefs.getRowHeightDp()
        }

        val rowHeightPx = (baseRowHeightDp * density).toInt()
        val numHeightPx = ((baseRowHeightDp - 6).coerceAtLeast(24) * density).toInt()

        binding.topBar.layoutParams.height = if (isLandscape) (32 * density).toInt() else (42 * density).toInt()
        binding.candidateBarWrapper.layoutParams.height = if (isLandscape) (26 * density).toInt() else (32 * density).toInt()

        binding.rowNumber.layoutParams.height = numHeightPx
        listOf(binding.row1, binding.row2, binding.row3, binding.row4).forEach { row ->
            row.layoutParams.height = rowHeightPx
        }

        // Keep Emoji & Clipboard panel height identical to Keyboard keys height to prevent window shrinking/jumping
        val totalKeysHeightPx = numHeightPx + (4 * rowHeightPx) + (6 * density).toInt()
        if (binding.emojiPanel.layoutParams.height != totalKeysHeightPx) {
            binding.emojiPanel.layoutParams.height = totalKeysHeightPx
            binding.clipboardPanel.layoutParams.height = totalKeysHeightPx
            binding.emojiPanel.requestLayout()
            binding.clipboardPanel.requestLayout()
        }

        bindRowViews(binding.rowNumber, row0Cells, SinhalaKeyboardLayout.numberRow, isNumberRow = true)

        val (r1, r2, r3, r4) = when (activeLanguage) {
            ActiveLanguage.SINHALA_WIJESEKARA -> listOf(
                SinhalaKeyboardLayout.topRow,
                SinhalaKeyboardLayout.secondRow,
                SinhalaKeyboardLayout.thirdRow,
                SinhalaKeyboardLayout.bottomRow
            )
            ActiveLanguage.SINHALA_PHONETIC -> listOf(
                SinhalaKeyboardLayout.englishRow1,
                SinhalaKeyboardLayout.englishRow2,
                SinhalaKeyboardLayout.englishRow3,
                SinhalaKeyboardLayout.englishBottomRow
            )
            ActiveLanguage.ENGLISH -> listOf(
                SinhalaKeyboardLayout.englishRow1,
                SinhalaKeyboardLayout.englishRow2,
                SinhalaKeyboardLayout.englishRow3,
                SinhalaKeyboardLayout.englishBottomRow
            )
            ActiveLanguage.SYMBOLS -> listOf(
                SinhalaKeyboardLayout.symbolsRow1,
                SinhalaKeyboardLayout.symbolsRow2,
                SinhalaKeyboardLayout.symbolsRow3,
                SinhalaKeyboardLayout.symbolsBottomRow
            )
            ActiveLanguage.SYMBOLS_PAGE_2 -> listOf(
                SinhalaKeyboardLayout.symbolsRow1Page2,
                SinhalaKeyboardLayout.symbolsRow2Page2,
                SinhalaKeyboardLayout.symbolsRow3Page2,
                SinhalaKeyboardLayout.symbolsBottomRow
            )
        }

        bindRowViews(binding.row1, row1Cells, r1)
        bindRowViews(binding.row2, row2Cells, r2)
        bindRowViews(binding.row3, row3Cells, r3)
        bindRowViews(binding.row4, row4Cells, r4)
    }

    private fun bindRowViews(
        container: LinearLayout,
        cachedCells: MutableList<KeyCellHolder>,
        keys: List<KeyModel>,
        isNumberRow: Boolean = false
    ) {
        val marginPx = (2 * resources.displayMetrics.density).toInt()
        val isBoxed = prefs.isBoxedStyle

        if (cachedCells.size != keys.size || container.childCount != keys.size) {
            container.removeAllViews()
            cachedCells.clear()

            for (key in keys) {
                val cellLayout = FrameLayout(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, key.weight).apply {
                        setMargins(marginPx, marginPx, marginPx, marginPx)
                    }
                }

                val mainTv = TextView(this).apply {
                    gravity = Gravity.CENTER
                    setTextColor(ContextCompat.getColor(context, R.color.key_text))
                    layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                }

                val hintTv = TextView(this).apply {
                    gravity = Gravity.TOP or Gravity.END
                    setTextColor(Color.parseColor("#7A8D9F"))
                    textSize = 9.5f
                    setPadding(0, 2, 4, 0)
                    layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                }

                cellLayout.addView(mainTv)
                cellLayout.addView(hintTv)

                container.addView(cellLayout)
                cachedCells.add(KeyCellHolder(cellLayout, mainTv, hintTv))
            }
        }

        for (i in keys.indices) {
            val key = keys[i]
            val cell = cachedCells[i]

            val displayText = if (key.type == KeyType.SPACE) {
                when (activeLanguage) {
                    ActiveLanguage.SINHALA_WIJESEKARA -> "සිංහල (Wijesekara)"
                    ActiveLanguage.SINHALA_PHONETIC -> "සිංහල (Singlish)"
                    ActiveLanguage.ENGLISH -> "English"
                    else -> " "
                }
            } else if (key.type == KeyType.SHIFT && isCapsLockActive) {
                "⇪"
            } else if (isShiftActive) {
                key.displayShift ?: key.shiftLabel
            } else {
                key.displayNormal ?: key.normalLabel
            }

            cell.mainText.text = displayText
            cell.mainText.textSize = when {
                isNumberRow -> 16f
                key.type == KeyType.SPACE -> 15f
                key.type == KeyType.ENTER || key.type == KeyType.SWITCH_TO_SYMBOLS || key.type == KeyType.SWITCH_TO_ABC -> 15f
                displayText.length > 2 -> 13f
                else -> 19f
            }

            val currentLongPress = if (isShiftActive) {
                LongPressMap.get(key.shiftLabel) ?: key.longPress
            } else {
                LongPressMap.get(key.normalLabel) ?: key.longPress
            }

            val phoneticHint = if (activeLanguage == ActiveLanguage.SINHALA_PHONETIC && key.type == KeyType.CHARACTER) {
                getPhoneticHintForKey(key.normalLabel, isShiftActive)
            } else null

            val hintText = currentLongPress?.displayLabel ?: phoneticHint

            if (hintText != null) {
                cell.cornerHint.visibility = View.VISIBLE
                cell.cornerHint.text = hintText
            } else {
                cell.cornerHint.visibility = View.GONE
            }

            val isLightTheme = prefs.themeIndex == 1
            val keyTextColor = if (isLightTheme) Color.parseColor("#1C232B") else ContextCompat.getColor(this, R.color.key_text)
            val hintTextColor = if (isLightTheme) Color.parseColor("#6A7D8F") else Color.parseColor("#7A8D9F")

            cell.mainText.setTextColor(keyTextColor)
            cell.cornerHint.setTextColor(hintTextColor)

            val bgRes = when (key.type) {
                KeyType.SPACE, KeyType.ENTER -> R.drawable.pill_active_bg
                KeyType.SHIFT -> if (isShiftActive) R.drawable.pill_active_bg else (if (isLightTheme) R.drawable.key_light_bg else (if (isBoxed) R.drawable.key_special_bg else R.drawable.key_normal_bg))
                else -> if (isLightTheme) R.drawable.key_light_bg else (if (isBoxed) R.drawable.key_special_bg else R.drawable.key_normal_bg)
            }
            cell.root.setBackgroundResource(bgRes)

            (cell.root.layoutParams as LinearLayout.LayoutParams).weight = key.weight
            attachTouchListeners(cell.root, key)
        }
    }

    private fun attachTouchListeners(view: View, key: KeyModel) {
        if (key.type == KeyType.BACKSPACE) {
            view.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        performHaptic()
                        handleBackspace()
                        startContinuousRepeat { handleBackspace() }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        stopContinuousRepeat()
                        true
                    }
                    else -> false
                }
            }
        } else if (key.type == KeyType.SPACE) {
            var downX = 0f
            var lastSwipeX = 0f
            var isSwiping = false
            var wasRepeated = false
            view.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        lastSwipeX = event.x
                        isSwiping = false
                        wasRepeated = false
                        performHaptic()
                        startContinuousRepeat { 
                            wasRepeated = true
                            handleSpacePress() 
                        }
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.x - downX
                        if (Math.abs(dx) > 30 * resources.displayMetrics.density) {
                            isSwiping = true
                            stopContinuousRepeat()
                        }
                        if (isSwiping) {
                            val step = 20 * resources.displayMetrics.density
                            if (event.x - lastSwipeX > step) {
                                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
                                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT))
                                lastSwipeX = event.x
                                performHaptic()
                            } else if (lastSwipeX - event.x > step) {
                                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
                                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT))
                                lastSwipeX = event.x
                                performHaptic()
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        stopContinuousRepeat()
                        if (!isSwiping && !wasRepeated && event.action == MotionEvent.ACTION_UP) {
                            val now = System.currentTimeMillis()
                            if (now - lastSpacePressTime < 400) {
                                val before = currentInputConnection?.getTextBeforeCursor(1, 0) ?: ""
                                if (before == " ") {
                                    currentInputConnection?.deleteSurroundingText(1, 0)
                                    currentInputConnection?.commitText(". ", 1)
                                } else {
                                    handleSpacePress()
                                }
                            } else {
                                handleSpacePress()
                            }
                            lastSpacePressTime = now
                        }
                        true
                    }
                    else -> false
                }
            }
        } else if (key.type == KeyType.SWITCH_TO_SYMBOLS) {
            view.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        isLongPressActive = false
                        cancelLongPress()

                        longPressRunnable = Runnable {
                            isLongPressActive = true
                            performHaptic()
                            showPanel(ActivePanel.EMOJI)
                        }
                        mainHandler.postDelayed(longPressRunnable!!, 380)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        cancelLongPress()
                        if (isLongPressActive) {
                            isLongPressActive = false
                        } else {
                            onKeyPressed(key)
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        cancelLongPress()
                        isLongPressActive = false
                        true
                    }
                    else -> false
                }
            }
        } else {
            val currentLongPress = if (isShiftActive) {
                LongPressMap.get(key.shiftLabel) ?: key.longPress
            } else {
                LongPressMap.get(key.normalLabel) ?: key.longPress
            }
            val hasLongPress = currentLongPress != null

            if (hasLongPress) {
                view.setOnTouchListener { v, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            isLongPressActive = false
                            cancelLongPress()

                            longPressRunnable = Runnable {
                                isLongPressActive = true
                                performHaptic()
                                showLongPressBubble(v, currentLongPress!!)
                            }
                            mainHandler.postDelayed(longPressRunnable!!, 380)
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            cancelLongPress()
                            hideLongPressBubble()

                            if (isLongPressActive) {
                                isLongPressActive = false
                                val output = currentLongPress!!.output
                                if (activeLanguage == ActiveLanguage.SINHALA_WIJESEKARA) {
                                    composer.handleInput(output, currentInputConnection)
                                } else {
                                    currentInputConnection?.commitText(output, 1)
                                }
                            } else {
                                onKeyPressed(key)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            cancelLongPress()
                            hideLongPressBubble()
                            isLongPressActive = false
                            true
                        }
                        else -> false
                    }
                }
            } else {
                view.setOnTouchListener { v, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            performHaptic()
                            if (key.type == KeyType.CHARACTER) {
                                val displayText = if (isShiftActive) key.displayShift ?: key.shiftLabel else key.displayNormal ?: key.normalLabel
                                showLongPressBubble(v, LongPressItem(displayText, ""))
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            hideLongPressBubble()
                            onKeyPressed(key)
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            hideLongPressBubble()
                            true
                        }
                        else -> false
                    }
                }
            }
        }
    }

    private fun showLongPressBubble(anchorView: View, item: LongPressItem) {
        if (!::binding.isInitialized) return
        val bubble = binding.longPressBubble
        bubble.text = item.displayLabel

        anchorView.post {
            val location = IntArray(2)
            anchorView.getLocationInWindow(location)

            val wrapperLocation = IntArray(2)
            binding.keysAreaWrapper.getLocationInWindow(wrapperLocation)

            val keyX = location[0] - wrapperLocation[0]
            val keyY = location[1] - wrapperLocation[1]

            val bubbleWidth = (56 * resources.displayMetrics.density).toInt()
            val bubbleHeight = (64 * resources.displayMetrics.density).toInt()

            val targetX = keyX + (anchorView.width - bubbleWidth) / 2
            val targetY = (keyY - bubbleHeight + (10 * resources.displayMetrics.density).toInt()).coerceAtLeast(0)

            bubble.x = targetX.toFloat()
            bubble.y = targetY.toFloat()
            bubble.visibility = View.VISIBLE
        }
    }

    private fun hideLongPressBubble() {
        if (!::binding.isInitialized) return
        binding.longPressBubble.visibility = View.GONE
    }

    private fun cancelLongPress() {
        longPressRunnable?.let { mainHandler.removeCallbacks(it) }
        longPressRunnable = null
    }

    private fun startContinuousRepeat(action: () -> Unit) {
        stopContinuousRepeat()
        repeatRunnable = object : Runnable {
            override fun run() {
                performHaptic()
                action()
                mainHandler.postDelayed(this, 40)
            }
        }
        mainHandler.postDelayed(repeatRunnable!!, 300)
    }

    private fun stopContinuousRepeat() {
        repeatRunnable?.let { mainHandler.removeCallbacks(it) }
        repeatRunnable = null
    }

    private fun onKeyPressed(key: KeyModel) {
        performHaptic()

        when (key.type) {
            KeyType.SHIFT -> {
                val now = System.currentTimeMillis()
                if (now - lastShiftPressTime < 400) {
                    isCapsLockActive = !isCapsLockActive
                    isShiftActive = isCapsLockActive
                } else {
                    isCapsLockActive = false
                    isShiftActive = !isShiftActive
                }
                lastShiftPressTime = now
                renderKeyboardFast()
            }
            KeyType.BACKSPACE -> {
                handleBackspace()
            }
            KeyType.ENTER -> {
                finishPhoneticComposing()
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
            KeyType.SWITCH_TO_SYMBOLS -> {
                finishPhoneticComposing()
                activeLanguage = ActiveLanguage.SYMBOLS
                isShiftActive = false
                renderKeyboardFast()
            }
            KeyType.SWITCH_TO_SYMBOLS_PAGE_2 -> {
                finishPhoneticComposing()
                activeLanguage = ActiveLanguage.SYMBOLS_PAGE_2
                isShiftActive = false
                renderKeyboardFast()
            }
            KeyType.SWITCH_TO_ABC -> {
                finishPhoneticComposing()
                activeLanguage = if (prefs.sinhalaModeIndex == 1) ActiveLanguage.SINHALA_PHONETIC else ActiveLanguage.SINHALA_WIJESEKARA
                isShiftActive = false
                renderKeyboardFast()
            }
            KeyType.GLOBE -> {
                finishPhoneticComposing()
                val preferredSinhalaMode = if (prefs.sinhalaModeIndex == 1) ActiveLanguage.SINHALA_PHONETIC else ActiveLanguage.SINHALA_WIJESEKARA
                activeLanguage = if (activeLanguage == ActiveLanguage.ENGLISH) {
                    preferredSinhalaMode
                } else {
                    ActiveLanguage.ENGLISH
                }
                isShiftActive = false
                updateLanguageTabs()
                renderKeyboardFast()
            }
            KeyType.CHARACTER, KeyType.ACTION -> {
                val output = if (isShiftActive) key.shiftOutput else key.normalOutput

                if (isShiftActive && !isCapsLockActive) {
                    isShiftActive = false
                    renderKeyboardFast()
                }

                if (activeLanguage == ActiveLanguage.SINHALA_PHONETIC) {
                    val ch = if (output.isNotEmpty()) output[0] else ' '
                    if (ch.isLetter()) {
                        val converted = phoneticEngine.appendChar(ch)
                        currentInputConnection?.setComposingText(converted, 1)
                        updateCandidateSuggestions(converted)
                    } else {
                        finishPhoneticComposing()
                        currentInputConnection?.commitText(output, 1)
                    }
                } else if (activeLanguage == ActiveLanguage.SINHALA_WIJESEKARA) {
                    composer.handleInput(output, currentInputConnection)
                    val before = currentInputConnection?.getTextBeforeCursor(15, 0)?.toString() ?: ""
                    val lastWord = before.split(" ", "\n").lastOrNull() ?: ""
                    updateCandidateSuggestions(lastWord)
                } else {
                    currentInputConnection?.commitText(output, 1)
                    val before = currentInputConnection?.getTextBeforeCursor(15, 0)?.toString() ?: ""
                    val lastWord = before.split(" ", "\n").lastOrNull() ?: ""
                    updateCandidateSuggestions(lastWord)
                }
            }
            KeyType.SPACE -> {
                handleSpacePress()
            }
            else -> {}
        }
    }

    private fun handleBackspace() {
        if (activeLanguage == ActiveLanguage.SINHALA_PHONETIC) {
            if (phoneticEngine.getBuffer().isNotEmpty()) {
                val converted = phoneticEngine.deleteLastChar()
                if (converted.isNotEmpty()) {
                    currentInputConnection?.setComposingText(converted, 1)
                    updateCandidateSuggestions(converted)
                } else {
                    currentInputConnection?.finishComposingText()
                    currentInputConnection?.commitText("", 1)
                    binding.candidateBarScroll.visibility = View.GONE
                }
                return
            }
        } else if (activeLanguage == ActiveLanguage.SINHALA_WIJESEKARA) {
            if (composer.handleBackspace(currentInputConnection)) {
                val before = currentInputConnection?.getTextBeforeCursor(15, 0)?.toString() ?: ""
                val lastWord = before.split(" ", "\n").lastOrNull() ?: ""
                updateCandidateSuggestions(lastWord)
                return
            }
        }
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
        val before = currentInputConnection?.getTextBeforeCursor(15, 0)?.toString() ?: ""
        val lastWord = before.split(" ", "\n").lastOrNull() ?: ""
        updateCandidateSuggestions(lastWord)
    }

    private fun performHaptic() {
        if (!prefs.isHapticEnabled) return
        try {
            val duration = prefs.hapticDuration.toLong()
            if (duration <= 0) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(duration)
            }
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        stopContinuousRepeat()
        cancelLongPress()
        super.onDestroy()
    }
}
