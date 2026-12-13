package com.secure.sinhalakeyboard.engine

import android.view.inputmethod.InputConnection

class WijesekaraEngine {

    // Tracks if a Kombuwa is pending to be attached to the following consonant
    private var pendingKombuwa: String? = null

    // Unicode characters
    companion object {
        const val KOMBUWA = "ෙ"
        const val KOMBU_DEKA = "ෛ"
        const val HAL_LAKUNA = "්"
        const val ZWJ = "\u200D" // Zero Width Joiner

        // Sanyaka consonants (ඳ, ඟ, ඦ, ඬ)
        val sanyakaMap = mapOf(
            "ද" to "ඳ",
            "ග" to "ඟ",
            "ජ" to "ඦ",
            "ඩ" to "ඬ"
        )
    }

    fun handleKeyPress(char: String, inputConnection: InputConnection?): Boolean {
        if (inputConnection == null) return false

        // 1. Check if user typed Kombuwa or Kombu Deka (Dead key behavior)
        if (char == KOMBUWA || char == KOMBU_DEKA) {
            pendingKombuwa = char
            // Show preview or hold until consonant arrives
            return true
        }

        // 2. If a Kombuwa was pending and now a consonant is typed:
        // Reorder: Consonant + Kombuwa (Unicode compliance)
        if (pendingKombuwa != null) {
            val kombu = pendingKombuwa!!
            pendingKombuwa = null

            if (isSinhalaConsonant(char)) {
                // Proper Unicode sequence: Consonant + Kombuwa
                inputConnection.commitText(char + kombu, 1)
                return true
            } else {
                // If user typed something non-consonant, flush both
                inputConnection.commitText(kombu + char, 1)
                return true
            }
        }

        // 3. Special handling for Rakaransaya (Shift + Hal lakuna = ්‍ර)
        if (char == "්‍ර") {
            // In Unicode: ් + ZWJ + ර
            inputConnection.commitText(HAL_LAKUNA + ZWJ + "ර", 1)
            return true
        }

        // 4. Special handling for Yansaya (Shift + ය = ්‍ය)
        if (char == "්‍ය") {
            // In Unicode: ් + ZWJ + ය
            inputConnection.commitText(HAL_LAKUNA + ZWJ + "ය", 1)
            return true
        }

        // Standard commit
        inputConnection.commitText(char, 1)
        return true
    }

    fun handleBackspace(inputConnection: InputConnection?): Boolean {
        if (pendingKombuwa != null) {
            pendingKombuwa = null
            return true
        }
        return false // let standard backspace execute
    }

    fun reset() {
        pendingKombuwa = null
    }

    private fun isSinhalaConsonant(c: String): Boolean {
        if (c.isEmpty()) return false
        val code = c[0].code
        // Sinhala Consonant Unicode range: 0x0D9A to 0x0DC6
        return code in 0x0D9A..0x0DC6
    }
}
