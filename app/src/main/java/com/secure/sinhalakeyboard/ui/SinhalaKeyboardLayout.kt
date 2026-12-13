package com.secure.sinhalakeyboard.ui

import com.secure.sinhalakeyboard.model.KeyModel
import com.secure.sinhalakeyboard.model.KeyType
import com.secure.sinhalakeyboard.model.LongPressMap

object SinhalaKeyboardLayout {

    private fun clean(mark: String): String = mark

    // Number Row (1 2 3 4 5 6 7 8 9 0)
    val numberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").mapIndexed { i, n ->
        KeyModel(
            id = "num_$i",
            normalLabel = n,
            normalOutput = n,
            shiftLabel = n,
            shiftOutput = n,
            type = KeyType.CHARACTER,
            weight = 1.0f
        )
    }

    // TOP ROW (10 Keys)
    // Normal: ු (long-press: ්‍ර), අ, ැ, ර, එ, හ (long-press: ඥ), ම, ස, ද (long-press: ඳ), ච
    // Shift:  ූ (long-press: ර්‍), උ, ෑ, ඍ, ඔ, ශ, ඹ, ෂ, ධ, ඡ
    val topRow = listOf(
        KeyModel("k_0_0", "ු", "ු", "ූ", "ූ", displayNormal = clean("ු"), displayShift = clean("ූ"), longPress = LongPressMap.get("ු")),
        KeyModel("k_0_1", "අ", "අ", "උ", "උ"),
        KeyModel("k_0_2", "ැ", "ැ", "ෑ", "ෑ", displayNormal = clean("ැ"), displayShift = clean("ෑ")),
        KeyModel("k_0_3", "ර", "ර", "ඍ", "ඍ"),
        KeyModel("k_0_4", "එ", "එ", "ඔ", "ඔ"),
        KeyModel("k_0_5", "හ", "හ", "ශ", "ශ", longPress = LongPressMap.get("හ")),
        KeyModel("k_0_6", "ම", "ම", "ඹ", "ඹ"),
        KeyModel("k_0_7", "ස", "ස", "ෂ", "ෂ"),
        KeyModel("k_0_8", "ද", "ද", "ධ", "ධ", longPress = LongPressMap.get("ද")),
        KeyModel("k_0_9", "ච", "ච", "ඡ", "ඡ")
    )

    // SECOND ROW (10 Keys)
    // Normal: ් (long-press: ZWJ), ි, ා, ෙ, ට, ය, ව, න, ක (long-press: ඤ), ත
    // Shift:  ෟ (long-press: ෳ), ී, ෘ, ෆ, ඨ, ්‍ය (Yansaya), ළු, ණ, ඛ, ථ
    val secondRow = listOf(
        KeyModel("k_1_0", "්", "්", "ෟ", "ෟ", displayNormal = clean("්"), displayShift = clean("ෟ"), longPress = LongPressMap.get("්")),
        KeyModel("k_1_1", "ි", "ි", "ී", "ී", displayNormal = clean("ි"), displayShift = clean("ී")),
        KeyModel("k_1_2", "ා", "ා", "ෘ", "ෘ", displayNormal = clean("ා"), displayShift = clean("ෘ")),
        KeyModel("k_1_3", "ෙ", "ෙ", "ෆ", "ෆ", displayNormal = clean("ෙ")),
        KeyModel("k_1_4", "ට", "ට", "ඨ", "ඨ"),
        KeyModel("k_1_5", "ය", "ය", "්‍ය", "\u200D\u0DBF", displayShift = "්‍ය"),
        KeyModel("k_1_6", "ව", "ව", "ළු", "ළු"),
        KeyModel("k_1_7", "න", "න", "ණ", "ණ"),
        KeyModel("k_1_8", "ක", "ක", "ඛ", "ඛ", longPress = LongPressMap.get("ක")),
        KeyModel("k_1_9", "ත", "ත", "ථ", "ථ")
    )

    // THIRD ROW (10 Keys)
    // Normal: SHIFT, ං (long-press: ඃ), ජ (long-press: ඦ), ඩ (long-press: ඬ), ඉ, බ, ප, ල (shift: ළ, long-press: ඏ), ග (long-press: ඟ), BACKSPACE
    // Shift:  SHIFT, ඃ, ඦ, ඬ, ඊ, භ, ඵ, ළ, ඝ, BACKSPACE
    val thirdRow = listOf(
        KeyModel("k_2_shift", "⇧", "", "⇧", "", type = KeyType.SHIFT, weight = 1.15f),
        KeyModel("k_2_2", "ං", "ං", "ඃ", "ඃ", displayNormal = clean("ං"), displayShift = clean("ඃ"), longPress = LongPressMap.get("ං")),
        KeyModel("k_2_3", "ජ", "ජ", "ඦ", "ඦ", longPress = LongPressMap.get("ජ")),
        KeyModel("k_2_4", "ඩ", "ඩ", "ඬ", "ඬ", longPress = LongPressMap.get("ඩ")),
        KeyModel("k_2_5", "ඉ", "ඉ", "ඊ", "ඊ"),
        KeyModel("k_2_6", "බ", "බ", "භ", "භ"),
        KeyModel("k_2_7", "ප", "ප", "ඵ", "ඵ"),
        KeyModel("k_2_8", "ල", "ල", "ළ", "ළ", longPress = LongPressMap.get("ළ")),
        KeyModel("k_2_9", "ග", "ග", "ඝ", "ඝ", longPress = LongPressMap.get("ග")),
        KeyModel("k_2_bksp", "⌫", "", "⌫", "", type = KeyType.BACKSPACE, weight = 1.15f)
    )

    private val emojiHintItem = com.secure.sinhalakeyboard.model.LongPressItem("😀", "FUNC_EMOJI")

    // BOTTOM UTILITY ROW (6 Keys)
    val bottomRow = listOf(
        KeyModel("k_3_sym", "?123", "", "?123", "", type = KeyType.SWITCH_TO_SYMBOLS, weight = 1.25f, longPress = emojiHintItem),
        KeyModel("k_3_globe", "🌐", "", "🌐", "", type = KeyType.GLOBE, weight = 1.0f),
        KeyModel("k_3_comma", ",", ",", ",", ",", weight = 0.9f),
        KeyModel("k_3_space", "සිංහල", " ", "සිංහල", " ", type = KeyType.SPACE, weight = 4.4f),
        KeyModel("k_3_period", ".", ".", ".", ".", weight = 0.9f),
        KeyModel("k_3_enter", "↵", "\n", "↵", "\n", type = KeyType.ENTER, weight = 1.35f)
    )

    // ENGLISH QWERTY LAYOUT
    val englishRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").mapIndexed { i, c ->
        KeyModel("en_1_$i", c, c, c.uppercase(), c.uppercase())
    }
    val englishRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").mapIndexed { i, c ->
        KeyModel("en_2_$i", c, c, c.uppercase(), c.uppercase())
    }
    val englishRow3 = listOf(
        KeyModel("en_shift", "⇧", "", "⇧", "", type = KeyType.SHIFT, weight = 1.3f)
    ) + listOf("z", "x", "c", "v", "b", "n", "m").mapIndexed { i, c ->
        KeyModel("en_3_$i", c, c, c.uppercase(), c.uppercase())
    } + listOf(
        KeyModel("en_bksp", "⌫", "", "⌫", "", type = KeyType.BACKSPACE, weight = 1.3f)
    )
    val englishBottomRow = listOf(
        KeyModel("en_sym", "?123", "", "?123", "", type = KeyType.SWITCH_TO_SYMBOLS, weight = 1.25f, longPress = emojiHintItem),
        KeyModel("en_globe", "🌐", "", "🌐", "", type = KeyType.GLOBE, weight = 1.0f),
        KeyModel("en_comma", ",", ",", ",", ",", weight = 0.9f),
        KeyModel("en_space", "English", " ", "English", " ", type = KeyType.SPACE, weight = 4.4f),
        KeyModel("en_period", ".", ".", ".", ".", weight = 0.9f),
        KeyModel("en_enter", "↵", "\n", "↵", "\n", type = KeyType.ENTER, weight = 1.35f)
    )

    // SYMBOLS LAYOUT PAGE 1
    val symbolsRow1 = listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/").mapIndexed { i, s ->
        KeyModel("sym_1_$i", s, s, s, s)
    }
    val symbolsRow2 = listOf("*", "\"", "'", ":", ";", "!", "?", "_", "=", "\\").mapIndexed { i, s ->
        KeyModel("sym_2_$i", s, s, s, s)
    }
    val symbolsRow3 = listOf(
        KeyModel("sym_toggle", "1/2", "", "1/2", "", type = KeyType.SWITCH_TO_SYMBOLS_PAGE_2, weight = 1.3f)
    ) + listOf("~", "`", "|", "<", ">", "{", "}").mapIndexed { i, s ->
        KeyModel("sym_3_$i", s, s, s, s)
    } + listOf(
        KeyModel("sym_bksp", "⌫", "", "⌫", "", type = KeyType.BACKSPACE, weight = 1.3f)
    )

    // SYMBOLS LAYOUT PAGE 2
    val symbolsRow1Page2 = listOf("©", "®", "™", "✓", "°", "•", "±", "÷", "×", "¶").mapIndexed { i, s ->
        KeyModel("sym2_1_$i", s, s, s, s)
    }
    val symbolsRow2Page2 = listOf("£", "€", "¥", "¢", "₹", "§", "∆", "√", "∞", "π").mapIndexed { i, s ->
        KeyModel("sym2_2_$i", s, s, s, s)
    }
    val symbolsRow3Page2 = listOf(
        KeyModel("sym2_toggle", "2/2", "", "2/2", "", type = KeyType.SWITCH_TO_SYMBOLS, weight = 1.3f)
    ) + listOf("←", "↑", "↓", "→", "♠", "♥", "♦").mapIndexed { i, s ->
        KeyModel("sym2_3_$i", s, s, s, s)
    } + listOf(
        KeyModel("sym2_bksp", "⌫", "", "⌫", "", type = KeyType.BACKSPACE, weight = 1.3f)
    )

    val symbolsBottomRow = listOf(
        KeyModel("sym_abc", "ABC", "", "ABC", "", type = KeyType.SWITCH_TO_ABC, weight = 1.25f),
        KeyModel("sym_globe", "🌐", "", "🌐", "", type = KeyType.GLOBE, weight = 1.0f),
        KeyModel("sym_comma", ",", ",", ",", ",", weight = 0.9f),
        KeyModel("sym_space", " ", " ", " ", " ", type = KeyType.SPACE, weight = 4.4f),
        KeyModel("sym_period", ".", ".", ".", ".", weight = 0.9f),
        KeyModel("sym_enter", "↵", "\n", "↵", "\n", type = KeyType.ENTER, weight = 1.35f)
    )
}
