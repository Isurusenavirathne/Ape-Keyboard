package com.secure.sinhalakeyboard.engine

import android.view.inputmethod.InputConnection
import com.secure.sinhalakeyboard.model.LongPressMap

class SinhalaComposer {

    private var pendingKombuwa = false
    private var pendingKombuDeka = false

    companion object {
        const val KOMBUWA = "\u0DD9"      // ෙ
        const val AELAPILLA = "\u0DCF"    // ා
        const val HAL_LAKUNA = "\u0DCA"   // ්
        const val DIGA_KOMBUWA = "\u0DDA" // ේ
        const val KOMBU_AELA = "\u0DDC"   // ො
        const val KOMBU_AELA_HAL = "\u0DDD" // ෝ
        const val KOMBU_DEKA = "\u0DDB"   // ෛ
        const val GAYANUKITTA = "\u0DDF"  // ෟ
        const val KOMBU_GAYAN = "\u0DDE"  // ෞ
        const val AETAPILLA = "\u0DD0"    // ැ
        const val DIGA_AETAPILLA = "\u0DD1" // ෑ
        const val ISPILLA = "\u0DD2"      // ි
        const val DIGA_ISPILLA = "\u0DD3" // ී
        const val PAPILLA = "\u0DD4"      // ු
        const val DIGA_PAPILLA = "\u0DD6" // ූ
        const val GAYANUKITTA_RU = "\u0DD8" // ෘ
        const val LETTER_FA = "\u0DC6"    // ෆ
        const val ZWJ = "\u200D"
        const val YA = "\u0DBF"            // ය
        const val RA = "\u0DBB"            // ර

        // Independent Vowels (Swara)
        const val SWARA_A = "\u0D85"      // අ
        const val SWARA_AA = "\u0D86"     // ආ
        const val SWARA_AE = "\u0D87"     // ඇ
        const val SWARA_AAE = "\u0D88"    // ඈ
        const val SWARA_I = "\u0D89"      // ඉ
        const val SWARA_II = "\u0D8A"     // ඊ
        const val SWARA_U = "\u0D8B"      // උ
        const val SWARA_UU = "\u0D8C"     // ඌ
        const val SWARA_RI = "\u0D8D"     // ඍ
        const val SWARA_RII = "\u0D8E"    // ඎ
        const val SWARA_E = "\u0D91"      // එ
        const val SWARA_EE = "\u0D92"     // ඒ
        const val SWARA_AI = "\u0D93"     // ඓ
        const val SWARA_O = "\u0D94"      // ඔ
        const val SWARA_OO = "\u0D95"     // ඕ
        const val SWARA_AU = "\u0D96"     // ඖ
    }

    fun handleInput(output: String, ic: InputConnection?): Boolean {
        if (ic == null) return false

        // 1. Long-press Rakaransaya (from long-press 'ු')
        if (output == LongPressMap.RAKARANSHAYA_CODE) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.isNotEmpty()) {
                val lastChar = before.last().toString()
                if (lastChar == HAL_LAKUNA) {
                    // Preceded by hal lakuna: e.g. ක් + Rakaransaya -> ක්‍ර
                    ic.commitText("$ZWJ$RA", 1)
                } else if (isSinhalaConsonant(lastChar)) {
                    // Preceded by consonant: e.g. ක + Rakaransaya -> ක්‍ර
                    ic.commitText("$HAL_LAKUNA$ZWJ$RA", 1)
                } else {
                    ic.commitText("$HAL_LAKUNA$ZWJ$RA", 1)
                }
            } else {
                ic.commitText("$HAL_LAKUNA$ZWJ$RA", 1)
            }
            return true
        }

        // 2. Long-press Repa (from long-press 'ූ')
        if (output == LongPressMap.REPA_CODE) {
            // Repa sequence in Unicode: ර + ් + ZWJ (\u0DBB\u0DCA\u200D)
            ic.commitText("$RA$HAL_LAKUNA$ZWJ", 1)
            return true
        }

        // 3. Long-press ZWJ (from long-press '්')
        if (output == LongPressMap.ZWJ_CODE) {
            // Inserts invisible Zero-Width Joiner so user can construct bandi akuru (e.g. ක් + ZWJ + ෂ = ක්ෂ)
            ic.commitText(ZWJ, 1)
            return true
        }

        // 4. Check if user typed Kombuwa alone or Kombuwa + Kombuwa (Kombu Deka)
        if (output == KOMBUWA) {
            if (pendingKombuwa) {
                // User typed ෙ + ෙ before consonant -> Kombu Deka (ෛ)
                pendingKombuwa = false
                pendingKombuDeka = true
                ic.deleteSurroundingText(1, 0)
                ic.commitText(KOMBU_DEKA, 1)
                return true
            }
            pendingKombuwa = true
            ic.commitText(KOMBUWA, 1)
            return true
        }

        // 4.5. If Kombu Deka was pending:
        if (pendingKombuDeka) {
            pendingKombuDeka = false
            if (isSinhalaConsonant(output)) {
                ic.deleteSurroundingText(1, 0)
                // Correct Unicode sequence: Consonant + Kombu Deka
                ic.commitText(output + KOMBU_DEKA, 1)
                return true
            }
        }

        // 5. If Kombuwa was pending:
        if (pendingKombuwa) {
            pendingKombuwa = false
            if (isSinhalaConsonant(output)) {
                ic.deleteSurroundingText(1, 0)
                // Correct Unicode sequence: Consonant + Kombuwa
                ic.commitText(output + KOMBUWA, 1)
                return true
            } else if (isSinhalaSwara(output)) {
                ic.deleteSurroundingText(1, 0)
                val mapped = mapPendingKombuwaWithSwara(output)
                ic.commitText(mapped, 1)
                return true
            } else {
                // If it's not a consonant/swara, the previously committed Kombuwa stays, 
                // and we just fall through to commit the new output.
            }
        }

        // 6. Yansaya key pressed (Shift + 6)
        if (output == "$ZWJ$YA" || output == "$HAL_LAKUNA$ZWJ$YA") {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.isNotEmpty()) {
                val lastChar = before.last().toString()
                if (lastChar == HAL_LAKUNA) {
                    ic.commitText("$ZWJ$YA", 1)
                } else if (isSinhalaConsonant(lastChar)) {
                    ic.commitText("$HAL_LAKUNA$ZWJ$YA", 1)
                } else {
                    ic.commitText("$HAL_LAKUNA$ZWJ$YA", 1)
                }
            } else {
                ic.commitText("$HAL_LAKUNA$ZWJ$YA", 1)
            }
            return true
        }

        // 7. Check preceding text for Compound Vowel Combinations & Rakaransaya
        val before = ic.getTextBeforeCursor(3, 0)?.toString() ?: ""
        if (before.isNotEmpty()) {
            val lastChar = before.last().toString()

            // Rakaransaya auto-composition: Consonant + ් + ර -> Consonant + ් + ZWJ + ර (ක්‍ර, ප්‍ර, ශ්‍ර, ත්‍ර)
            if (lastChar == HAL_LAKUNA && output == RA) {
                ic.commitText("$ZWJ$RA", 1)
                return true
            }

            // Compound Kombuwa + Hal Lakuna -> Diga Kombuwa: කෙ + ් = කේ
            if (lastChar == KOMBUWA && output == HAL_LAKUNA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(DIGA_KOMBUWA, 1)
                return true
            }

            // Compound Kombuwa + Aelapilla -> Kombuwa saha aelapilla: කෙ + ා = කො
            if (lastChar == KOMBUWA && output == AELAPILLA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(KOMBU_AELA, 1)
                return true
            }

            // Compound Kombuwa saha aelapilla + Hal Lakuna -> Kombu aela hal: කො + ් = කෝ
            if (lastChar == KOMBU_AELA && output == HAL_LAKUNA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(KOMBU_AELA_HAL, 1)
                return true
            }

            // Compound Kombuwa + Gayanukitta -> Kombu gayan: කෙ + ෟ = කෞ
            if (lastChar == KOMBUWA && (output == GAYANUKITTA || output == LETTER_FA)) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(KOMBU_GAYAN, 1)
                return true
            }

            // Compound Aetapilla + Hal Lakuna -> Diga Aetapilla: කැ + ් = කෑ
            if (lastChar == AETAPILLA && output == HAL_LAKUNA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(DIGA_AETAPILLA, 1)
                return true
            }

            // Compound Ispilla + Hal Lakuna -> Diga Ispilla: කි + ් = කී
            if (lastChar == ISPILLA && output == HAL_LAKUNA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(DIGA_ISPILLA, 1)
                return true
            }

            // Compound Papilla + Hal Lakuna -> Diga Papilla: කු + ් = කූ
            if (lastChar == PAPILLA && output == HAL_LAKUNA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(DIGA_PAPILLA, 1)
                return true
            }

            // --- SWARA + PILLAM COMPOUND RULES ---

            // එ (U+0D91) + ් -> ඒ (U+0D92)
            if (lastChar == SWARA_E && output == HAL_LAKUNA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_EE, 1)
                return true
            }

            // එ (U+0D91) + ෟ / ෆ -> ඓ (U+0D93)
            if (lastChar == SWARA_E && (output == GAYANUKITTA || output == LETTER_FA)) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_AI, 1)
                return true
            }

            // අ (U+0D85) + ා -> ආ (U+0D86)
            if (lastChar == SWARA_A && output == AELAPILLA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_AA, 1)
                return true
            }

            // අ (U+0D85) + ැ -> ඇ (U+0D87)
            if (lastChar == SWARA_A && output == AETAPILLA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_AE, 1)
                return true
            }

            // අ (U+0D85) + ෑ -> ඈ (U+0D88)
            if (lastChar == SWARA_A && output == DIGA_AETAPILLA) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_AAE, 1)
                return true
            }

            // ඇ (U+0D87) + ා / ් -> ඈ (U+0D88)
            if (lastChar == SWARA_AE && (output == AELAPILLA || output == HAL_LAKUNA)) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_AAE, 1)
                return true
            }

            // උ (U+0D8B) + ෆ / ෟ / ් / ා -> ඌ (U+0D8C)
            if (lastChar == SWARA_U && (output == LETTER_FA || output == GAYANUKITTA || output == HAL_LAKUNA || output == AELAPILLA)) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_UU, 1)
                return true
            }

            // ඔ (U+0D94) + ෆ / ් -> ඕ (U+0D95)
            if (lastChar == SWARA_O && (output == LETTER_FA || output == HAL_LAKUNA)) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_OO, 1)
                return true
            }

            // ඔ (U+0D94) + ෟ / ා -> ඖ (U+0D96)
            if (lastChar == SWARA_O && (output == GAYANUKITTA || output == AELAPILLA)) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_AU, 1)
                return true
            }

            // ඉ (U+0D89) + ි / ී / ් -> ඊ (U+0D8A)
            if (lastChar == SWARA_I && (output == ISPILLA || output == DIGA_ISPILLA || output == HAL_LAKUNA)) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_II, 1)
                return true
            }

            // ඍ (U+0D8D) + ෘ -> ඎ (U+0D8E)
            if (lastChar == SWARA_RI && output == GAYANUKITTA_RU) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(SWARA_RII, 1)
                return true
            }
        }

        // Default commit
        ic.commitText(output, 1)
        return true
    }

    /**
     * Smart Backspace: Safely removes Sinhala combining grapheme clusters,
     * ZWJ sequences (Yansaya, Rakaransaya, Bandi Akuru), and compound vowel signs.
     */
    fun handleBackspace(ic: InputConnection?): Boolean {
        if (ic == null) return false

        if (pendingKombuDeka) {
            pendingKombuDeka = false
            return ic.deleteSurroundingText(1, 0)
        }

        if (pendingKombuwa) {
            pendingKombuwa = false
            return ic.deleteSurroundingText(1, 0)
        }

        val before = ic.getTextBeforeCursor(4, 0)?.toString() ?: ""
        if (before.isEmpty()) {
            return ic.deleteSurroundingText(1, 0)
        }

        // If text ends with ZWJ sequence (e.g. ් + ZWJ + ර/ය -> 3 code points)
        if (before.length >= 3 && before[before.length - 2] == ZWJ[0]) {
            ic.deleteSurroundingText(2, 0)
            return true
        }

        // If text ends with Compound Vowel (කෝ -> backspace reverts to කො)
        if (before.endsWith(KOMBU_AELA_HAL)) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(KOMBU_AELA, 1)
            return true
        }

        // If text ends with කො -> backspace reverts to කෙ
        if (before.endsWith(KOMBU_AELA)) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(KOMBUWA, 1)
            return true
        }

        // If text ends with කේ -> backspace reverts to කෙ
        if (before.endsWith(DIGA_KOMBUWA)) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(KOMBUWA, 1)
            return true
        }

        // Standard 1 code point delete
        return ic.deleteSurroundingText(1, 0)
    }

    fun reset() {
        pendingKombuwa = false
        pendingKombuDeka = false
    }

    private fun isSinhalaConsonant(s: String): Boolean {
        if (s.isEmpty()) return false
        val c = s[0].code
        return c in 0x0D9A..0x0DC6
    }

    private fun isSinhalaSwara(s: String): Boolean {
        if (s.isEmpty()) return false
        val c = s[0].code
        return c in 0x0D85..0x0D96
    }

    private fun mapPendingKombuwaWithSwara(swara: String): String {
        return when (swara) {
            SWARA_E -> SWARA_EE // ෙ + එ -> ඒ
            SWARA_A -> SWARA_AE // ෙ + අ -> ඇ
            SWARA_U -> SWARA_UU // ෙ + උ -> ඌ
            SWARA_O -> SWARA_OO // ෙ + ඔ -> ඕ
            SWARA_I -> SWARA_II // ෙ + ඉ -> ඊ
            else -> swara + KOMBUWA
        }
    }
}
