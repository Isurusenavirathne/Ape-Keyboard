package com.secure.sinhalakeyboard.model

data class LongPressItem(
    val displayLabel: String,
    val output: String,
    val isSpecialFunction: Boolean = false
)

object LongPressMap {

    const val RAKARANSHAYA_CODE = "FUNC_RAKARANSHAYA"
    const val REPA_CODE = "FUNC_REPA"
    const val ZWJ_CODE = "\u200D"

    /**
     * Complete official Smart Wijesekara long-press system.
     * Maps base keys to their long-press characters / sequences.
     */
    val mappings: Map<String, LongPressItem> = mapOf(
        // Sanyaka consonants
        "ග" to LongPressItem("ඟ", "ඟ"),
        "ජ" to LongPressItem("ඦ", "ඦ"),
        "ඩ" to LongPressItem("ඬ", "ඬ"),
        "ද" to LongPressItem("ඳ", "ඳ"),

        // Special consonants
        "හ" to LongPressItem("ඥ", "ඥ"),
        "ක" to LongPressItem("ඤ", "ඤ"),

        // Rakaransaya (් + ZWJ + ර)
        "ු" to LongPressItem("්‍ර", RAKARANSHAYA_CODE, isSpecialFunction = true),

        // Repa (ර + ් + ZWJ)
        "ූ" to LongPressItem("ර්‍", REPA_CODE, isSpecialFunction = true),

        // Visargaya
        "ං" to LongPressItem("ඃ", "ඃ"),

        // Special vowel / archaic letters
        "ළ" to LongPressItem("ඏ", "ඏ"),
        "ෟ" to LongPressItem("ෳ", "ෳ"),

        // Zero Width Joiner (U+200D) on Hal Lakuna
        "්" to LongPressItem("ZWJ", ZWJ_CODE, isSpecialFunction = true),

        // English Long Press
        "a" to LongPressItem("à", "à"),
        "A" to LongPressItem("À", "À"),
        "e" to LongPressItem("é", "é"),
        "E" to LongPressItem("É", "É"),
        "i" to LongPressItem("í", "í"),
        "I" to LongPressItem("Í", "Í"),
        "o" to LongPressItem("ó", "ó"),
        "O" to LongPressItem("Ó", "Ó"),
        "u" to LongPressItem("ú", "ú"),
        "U" to LongPressItem("Ú", "Ú"),
        "c" to LongPressItem("ç", "ç"),
        "C" to LongPressItem("Ç", "Ç"),
        "n" to LongPressItem("ñ", "ñ"),
        "N" to LongPressItem("Ñ", "Ñ")
    )

    fun get(key: String): LongPressItem? = mappings[key]
}
