package com.secure.sinhalakeyboard.emoji

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class EmojiItem(
    val emoji: String,
    val keywords: List<String> = emptyList(),
    val supportsSkinTone: Boolean = false
)

object EmojiData {

    // Unicode Skin Tone Modifiers
    val skinToneModifiers = listOf(
        "\uD83C\uDFFB", // Light
        "\uD83C\uDFFC", // Medium-Light
        "\uD83C\uDFFD", // Medium
        "\uD83C\uDFFE", // Medium-Dark
        "\uD83C\uDFFF"  // Dark
    )

    fun applySkinTone(baseEmoji: String, toneIndex: Int): String {
        if (toneIndex !in skinToneModifiers.indices) return baseEmoji
        // Unicode combining: base emoji + skin modifier
        return baseEmoji + skinToneModifiers[toneIndex]
    }

    var categories: Map<String, List<EmojiItem>> = emptyMap()
    private val allEmojis = mutableListOf<EmojiItem>()

    // Map official groups to our tab names
    private val groupMap = mapOf(
        "Smileys & Emotion" to "😀 Smileys",
        "People & Body" to "👋 People",
        "Animals & Nature" to "🐶 Animals",
        "Food & Drink" to "🍔 Food",
        "Travel & Places" to "🚗 Travel",
        "Activities" to "⚽ Activities",
        "Objects" to "💡 Objects",
        "Symbols" to "🔣 Symbols",
        "Flags" to "🇱🇰 Flags"
    )

    fun init(context: Context) {
        if (categories.isNotEmpty()) return
        Thread {
            try {
                val inputStream = context.assets.open("emojis_official.json")
                val jsonString = inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(jsonString)

                val parsedCategories = mutableMapOf<String, MutableList<EmojiItem>>()
                val parsedAll = mutableListOf<EmojiItem>()

                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val emojiStr = obj.getString("e")
                    val officialGroup = obj.getString("c")
                    val supportsSkin = obj.getBoolean("s")

                    val kArr = obj.getJSONArray("k")
                    val keywords = mutableListOf<String>()
                    for (j in 0 until kArr.length()) {
                        keywords.add(kArr.getString(j))
                    }

                    val item = EmojiItem(emojiStr, keywords, supportsSkin)
                    parsedAll.add(item)

                    val groupName = groupMap[officialGroup] ?: "🔣 Symbols"
                    if (!parsedCategories.containsKey(groupName)) {
                        parsedCategories[groupName] = mutableListOf()
                    }
                    parsedCategories[groupName]!!.add(item)
                }

                categories = parsedCategories
                allEmojis.addAll(parsedAll)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    fun search(query: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()

        val results = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        for (item in allEmojis) {
            if (item.keywords.any { it.contains(q) } || item.emoji.contains(q)) {
                if (!seen.contains(item.emoji)) {
                    seen.add(item.emoji)
                    results.add(item.emoji)
                }
            }
        }
        return results
    }
}
