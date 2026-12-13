package com.secure.sinhalakeyboard.ui

import com.secure.sinhalakeyboard.model.KeyModel
import com.secure.sinhalakeyboard.model.KeyType

object KeyLayouts {

    // Helper to suppress Android's dotted circle (◌ / \u25CC) on combining vowel signs
    private fun cleanMark(mark: String): String = "\u200C$mark"
    
    private fun KeyItem(
        primaryText: String,
        secondaryText: String,
        type: KeyType = KeyType.CHARACTER,
        weight: Float = 1.0f,
        displayPrimary: String? = null,
        displayShifted: String? = null
    ): KeyModel = KeyModel(
        id = java.util.UUID.randomUUID().toString(),
        normalLabel = primaryText,
        normalOutput = primaryText,
        shiftLabel = secondaryText,
        shiftOutput = secondaryText,
        type = type,
        weight = weight,
        displayNormal = displayPrimary,
        displayShift = displayShifted
    )

    // --- ROW 0: NUMBER ROW (Present across all layouts) ---
    val numberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map {
        KeyItem(it, it, KeyType.CHARACTER, 1.0f)
    }

    // --- WIJESEKARA LAYOUT (Custom Layout) ---
    val wijesekaraRow1 = listOf(
        KeyItem("ු", "ූ", displayPrimary = cleanMark("ු"), displayShifted = cleanMark("ූ")),
        KeyItem("අ", "උ"),
        KeyItem("ැ", "ෑ", displayPrimary = cleanMark("ැ"), displayShifted = cleanMark("ෑ")),
        KeyItem("ර", "ඍ"),
        KeyItem("එ", "ඔ"),
        KeyItem("හ", "ශ"),
        KeyItem("ම", "ඹ"),
        KeyItem("ස", "ෂ"),
        KeyItem("ද", "ධ"),
        KeyItem("ච", "ඡ")
    )

    val wijesekaraRow2 = listOf(
        KeyItem("්", "ෟ", displayPrimary = cleanMark("්"), displayShifted = cleanMark("ෟ")),
        KeyItem("ි", "ී", displayPrimary = cleanMark("ි"), displayShifted = cleanMark("ී")),
        KeyItem("ා", "ෘ", displayPrimary = cleanMark("ා"), displayShifted = cleanMark("ෘ")),
        KeyItem("ෙ", "ෆ", displayPrimary = cleanMark("ෙ")),
        KeyItem("ට", "ඨ"),
        KeyItem("ය", "\u200D\u0DBF", displayShifted = "්‍ය"), // Yansaya: ZWJ + ය
        KeyItem("ව", "ළු"),
        KeyItem("න", "ණ"),
        KeyItem("ක", "ඛ"),
        KeyItem("ත", "ථ")
    )

    val wijesekaraRow3 = listOf(
        KeyItem("⇧", "", KeyType.SHIFT, 1.2f),
        KeyItem("'", "ඥ"),
        KeyItem("ං", "ඃ", displayPrimary = cleanMark("ං"), displayShifted = cleanMark("ඃ")),
        KeyItem("ජ", "ඦ"),
        KeyItem("ඩ", "ඬ"),
        KeyItem("ඉ", "ඊ"),
        KeyItem("බ", "භ"),
        KeyItem("ප", "ඵ"),
        KeyItem("ල", "ළ"),
        KeyItem("ග", "ඝ"),
        KeyItem("⌫", "", KeyType.BACKSPACE, 1.3f)
    )

    // Row 4: ?123, 🌐, comma, Spacebar ("සිංහල"), period, Return (↵)
    val wijesekaraRow4 = listOf(
        KeyItem("?123", "", KeyType.SWITCH_TO_SYMBOLS, 1.2f),
        KeyItem("🌐", "", KeyType.GLOBE, 1.1f),
        KeyItem(",", "", KeyType.CHARACTER, 0.9f),
        KeyItem("සිංහල", "", KeyType.SPACE, 4.2f),
        KeyItem(".", "", KeyType.CHARACTER, 0.9f),
        KeyItem("↵", "", KeyType.ENTER, 1.3f)
    )

    // --- ENGLISH (QWERTY) LAYOUT ---
    val englishRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { KeyItem(it, it.uppercase()) }
    val englishRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { KeyItem(it, it.uppercase()) }
    val englishRow3 = listOf(
        KeyItem("⇧", "", KeyType.SHIFT, 1.3f),
        KeyItem("z", "Z"),
        KeyItem("x", "X"),
        KeyItem("c", "C"),
        KeyItem("v", "V"),
        KeyItem("b", "B"),
        KeyItem("n", "N"),
        KeyItem("m", "M"),
        KeyItem("⌫", "", KeyType.BACKSPACE, 1.3f)
    )
    val englishRow4 = listOf(
        KeyItem("?123", "", KeyType.SWITCH_TO_SYMBOLS, 1.2f),
        KeyItem("🌐", "", KeyType.GLOBE, 1.1f),
        KeyItem(",", "", KeyType.CHARACTER, 0.9f),
        KeyItem("English", "", KeyType.SPACE, 4.2f),
        KeyItem(".", "", KeyType.CHARACTER, 0.9f),
        KeyItem("↵", "", KeyType.ENTER, 1.3f)
    )

    // --- SYMBOLS LAYOUT ---
    val symbolsRow1 = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/").map { KeyItem(it, it) }
    val symbolsRow2 = listOf("*", "\"", "'", ":", ";", "!", "?", "_", "=", "\\").map { KeyItem(it, it) }
    val symbolsRow3 = listOf(
        KeyItem("1/2", "", KeyType.MODE_CHANGE, 1.3f),
        KeyItem("~", "~"),
        KeyItem("`", "`"),
        KeyItem("|", "|"),
        KeyItem("<", "<"),
        KeyItem(">", ">"),
        KeyItem("{", "{"),
        KeyItem("}", "}"),
        KeyItem("⌫", "", KeyType.BACKSPACE, 1.3f)
    )
    val symbolsRow4 = listOf(
        KeyItem("ABC", "", KeyType.SWITCH_TO_ABC, 1.2f),
        KeyItem("🌐", "", KeyType.GLOBE, 1.1f),
        KeyItem(",", "", KeyType.CHARACTER, 0.9f),
        KeyItem(" ", "", KeyType.SPACE, 4.2f),
        KeyItem(".", "", KeyType.CHARACTER, 0.9f),
        KeyItem("↵", "", KeyType.ENTER, 1.3f)
    )
}
