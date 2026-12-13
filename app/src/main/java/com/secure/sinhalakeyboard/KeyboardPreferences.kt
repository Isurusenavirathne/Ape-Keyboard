package com.secure.sinhalakeyboard

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class ClipboardItem(
    val id: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    var isPinned: Boolean = false
)

class KeyboardPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("ape_keyboard_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_HEIGHT = "pref_height_level"
        const val KEY_BOXED = "pref_boxed_style"
        const val KEY_HAPTIC_ENABLED = "pref_haptic_enabled"
        const val KEY_HAPTIC_DURATION = "pref_haptic_duration"
        const val KEY_THEME = "pref_active_theme"
        const val KEY_SINHALA_MODE = "pref_sinhala_mode"
        const val KEY_CUSTOM_IMAGE_URI = "pref_custom_image_uri"
        const val KEY_CLIPBOARD_JSON = "pref_clipboard_items_json"
        const val KEY_RECENT_EMOJIS = "pref_recent_emojis_json"
        const val KEY_CLIPBOARD_ENABLED = "pref_clipboard_enabled"
        const val MAX_CLIPBOARD_HISTORY = 20
        const val MAX_RECENT_EMOJIS = 36
    }

    var customImageUri: String?
        get() = prefs.getString(KEY_CUSTOM_IMAGE_URI, null)
        set(value) = prefs.edit().putString(KEY_CUSTOM_IMAGE_URI, value).apply()

    var sinhalaModeIndex: Int
        get() = prefs.getInt(KEY_SINHALA_MODE, 0)
        set(value) = prefs.edit().putInt(KEY_SINHALA_MODE, value).apply()

    var heightLevel: Int
        get() = prefs.getInt(KEY_HEIGHT, 1)
        set(value) = prefs.edit().putInt(KEY_HEIGHT, value).apply()

    var isBoxedStyle: Boolean
        get() = prefs.getBoolean(KEY_BOXED, false)
        set(value) = prefs.edit().putBoolean(KEY_BOXED, value).apply()

    var isHapticEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTIC_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, value).apply()

    var hapticDuration: Int
        get() = prefs.getInt(KEY_HAPTIC_DURATION, 16)
        set(value) = prefs.edit().putInt(KEY_HAPTIC_DURATION, value).apply()

    var themeIndex: Int
        get() = prefs.getInt(KEY_THEME, 0)
        set(value) = prefs.edit().putInt(KEY_THEME, value).apply()

    var isClipboardEnabled: Boolean
        get() = prefs.getBoolean(KEY_CLIPBOARD_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_CLIPBOARD_ENABLED, value).apply()

    fun getRowHeightDp(): Int {
        return when (heightLevel) {
            0 -> 44
            1 -> 52
            2 -> 60
            3 -> 68
            else -> 52
        }
    }

    // --- RECENT EMOJIS PERSISTENCE ---
    fun getRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, "[]") ?: "[]"
        val list = mutableListOf<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                list.add(arr.getString(i))
            }
        } catch (_: Exception) {}
        if (list.isEmpty()) {
            // Default high-frequency starters
            return listOf("😊", "😂", "❤️", "👍", "🔥", "🙏", "🇱🇰", "😍", "🎉", "👌", "😎", "☕")
        }
        return list
    }

    fun addRecentEmoji(emoji: String) {
        val current = getRecentEmojis().toMutableList()
        current.remove(emoji)
        current.add(0, emoji)
        val trimmed = current.take(MAX_RECENT_EMOJIS)

        val arr = JSONArray()
        for (e in trimmed) {
            arr.put(e)
        }
        prefs.edit().putString(KEY_RECENT_EMOJIS, arr.toString()).apply()
    }

    // --- SECURE LOCAL CLIPBOARD STORAGE (With Pinning & Max 20 Limit) ---
    fun getClipboardItems(): List<ClipboardItem> {
        val jsonStr = prefs.getString(KEY_CLIPBOARD_JSON, "[]") ?: "[]"
        val list = mutableListOf<ClipboardItem>()
        try {
            val arr = JSONArray(jsonStr)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    ClipboardItem(
                        id = obj.optString("id", "${System.currentTimeMillis()}_$i"),
                        text = obj.getString("text"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        isPinned = obj.optBoolean("isPinned", false)
                    )
                )
            }
        } catch (_: Exception) {}
        // Sort: Pinned items first, then by newest timestamp
        return list.sortedWith(compareByDescending<ClipboardItem> { it.isPinned }.thenByDescending { it.timestamp })
    }

    fun saveClipboardItems(items: List<ClipboardItem>) {
        val arr = JSONArray()
        for (item in items) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("timestamp", item.timestamp)
                put("isPinned", item.isPinned)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_CLIPBOARD_JSON, arr.toString()).apply()
    }

    fun addClipboardText(text: String) {
        if (!isClipboardEnabled || text.isBlank()) return
        val current = getClipboardItems().toMutableList()

        // Deduplicate: if exists, move to top
        val existingIndex = current.indexOfFirst { it.text == text }
        if (existingIndex >= 0) {
            val existing = current.removeAt(existingIndex)
            current.add(0, existing.copy(timestamp = System.currentTimeMillis()))
        } else {
            current.add(0, ClipboardItem(id = "${System.currentTimeMillis()}", text = text))
        }

        // Enforce history limit while safeguarding pinned items
        val pinned = current.filter { it.isPinned }
        val unpinned = current.filter { !it.isPinned }
        val maxUnpinnedAllowed = (MAX_CLIPBOARD_HISTORY - pinned.size).coerceAtLeast(5)
        val trimmedUnpinned = unpinned.take(maxUnpinnedAllowed)

        val merged = (pinned + trimmedUnpinned).sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }.thenByDescending { it.timestamp }
        )
        saveClipboardItems(merged)
    }

    fun togglePin(id: String) {
        val current = getClipboardItems().map {
            if (it.id == id) it.copy(isPinned = !it.isPinned) else it
        }
        saveClipboardItems(current)
    }

    fun deleteItem(id: String) {
        val current = getClipboardItems().filter { it.id != id }
        saveClipboardItems(current)
    }

    fun clearUnpinned() {
        val current = getClipboardItems().filter { it.isPinned }
        saveClipboardItems(current)
    }
}
