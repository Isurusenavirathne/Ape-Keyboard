package com.secure.sinhalakeyboard.engine

class PhoneticEngine {

    // Active buffer holding typed Singlish ASCII characters
    private val buffer = StringBuilder()

    fun getBuffer(): String = buffer.toString()

    fun appendChar(char: Char): String {
        buffer.append(char)
        return convert(buffer.toString())
    }

    fun deleteLastChar(): String {
        if (buffer.isNotEmpty()) {
            buffer.deleteCharAt(buffer.length - 1)
        }
        return if (buffer.isNotEmpty()) convert(buffer.toString()) else ""
    }

    fun clear() {
        buffer.clear()
    }

    /**
     * Converts raw Singlish string (e.g., "karanna", "gedara", "sri") to Sinhala Unicode.
     */
    fun convert(input: String): String {
        if (input.isEmpty()) return ""

        var text = input

        // 1. High priority whole-word & prefix special rules
        text = text.replace("sri", "ශ්‍රී", ignoreCase = true)
        text = text.replace("shree", "ශ්‍රී", ignoreCase = true)
        text = text.replace("sinhala", "සිංහල", ignoreCase = true)
        text = text.replace("lanka", "ලංකා", ignoreCase = true)

        val result = StringBuilder()
        var i = 0
        val len = text.length

        while (i < len) {
            // Check 3-character consonant tokens
            val sub3 = if (i + 3 <= len) text.substring(i, i + 3) else ""
            val sub2 = if (i + 2 <= len) text.substring(i, i + 2) else ""
            val sub1 = text.substring(i, i + 1)

            // Multi-char consonants or conjuncts
            val consonantMatch = when {
                multiConsonants.containsKey(sub3) -> Pair(sub3, multiConsonants[sub3]!!)
                multiConsonants.containsKey(sub2) -> Pair(sub2, multiConsonants[sub2]!!)
                singleConsonants.containsKey(sub1) -> Pair(sub1, singleConsonants[sub1]!!)
                else -> null
            }

            if (consonantMatch != null) {
                val matchedKey = consonantMatch.first
                val sinhalaBase = consonantMatch.second
                i += matchedKey.length

                // Check following vowel modifier (Pillam)
                val vSub3 = if (i + 3 <= len) text.substring(i, i + 3).lowercase() else ""
                val vSub2 = if (i + 2 <= len) text.substring(i, i + 2).lowercase() else ""
                val vSub1 = if (i + 1 <= len) text.substring(i, i + 1).lowercase() else ""

                val vowelMatch = when {
                    vowelSigns.containsKey(vSub3) -> Pair(vSub3, vowelSigns[vSub3]!!)
                    vowelSigns.containsKey(vSub2) -> Pair(vSub2, vowelSigns[vSub2]!!)
                    vowelSigns.containsKey(vSub1) -> Pair(vSub1, vowelSigns[vSub1]!!)
                    else -> null
                }

                if (vowelMatch != null) {
                    val vKey = vowelMatch.first
                    val pillama = vowelMatch.second
                    i += vKey.length
                    result.append(sinhalaBase).append(pillama)
                } else {
                    if (matchedKey == "ng") {
                        result.append("ං")
                    } else {
                        result.append(sinhalaBase).append("්")
                    }
                }
            } else {
                // Standalone vowels at the beginning of syllable/word
                val sSub3 = sub3.lowercase()
                val sSub2 = sub2.lowercase()
                val sSub1 = sub1.lowercase()

                val standaloneVowel = when {
                    standaloneVowels.containsKey(sSub3) -> Pair(sSub3, standaloneVowels[sSub3]!!)
                    standaloneVowels.containsKey(sSub2) -> Pair(sSub2, standaloneVowels[sSub2]!!)
                    standaloneVowels.containsKey(sSub1) -> Pair(sSub1, standaloneVowels[sSub1]!!)
                    else -> null
                }

                if (standaloneVowel != null) {
                    result.append(standaloneVowel.second)
                    i += standaloneVowel.first.length
                } else {
                    // Other characters / punctuation
                    result.append(text[i])
                    i++
                }
            }
        }

        return result.toString()
    }

    companion object {
        private val standaloneVowels = mapOf(
            "aae" to "ඈ", "AA" to "ඈ", "Aa" to "ඈ",
            "aa" to "ආ",
            "ae" to "ඇ", "A" to "ඇ",
            "ai" to "ඓ",
            "au" to "ඖ", "ou" to "ඖ",
            "ee" to "ඒ", "ii" to "ඊ",
            "ei" to "එයි",
            "uu" to "ඌ", "oo" to "ඕ",
            "oe" to "ඕ",
            "Ru" to "ඎ", "R" to "ඍ",
            "a" to "අ",
            "i" to "ඉ",
            "u" to "උ",
            "e" to "එ",
            "o" to "ඔ"
        )

        private val vowelSigns = mapOf(
            "aae" to "ෑ", "AA" to "ෑ", "Aa" to "ෑ",
            "aa" to "ා",
            "ae" to "ැ", "A" to "ැ",
            "ai" to "ෛ",
            "au" to "ෞ", "ou" to "ෞ",
            "ee" to "ේ", "ii" to "ී",
            "ei" to "ෙයි",
            "oo" to "ෝ", "uu" to "ූ",
            "oe" to "ෝ",
            "ruu" to "ෲ", "ru" to "ෘ",
            "azn" to "ං", "H" to "ඃ",
            "a" to "",    // inherent vowel 'a'
            "i" to "ි",
            "u" to "ු",
            "e" to "ෙ",
            "o" to "ො"
        )

        private val multiConsonants = mapOf(
            "zdh" to "ඳ", "zq" to "ඳ",
            "zg" to "ඟ",
            "zj" to "ඦ",
            "zd" to "ඬ",
            "zk" to "ඤ",
            "zh" to "ඥ",
            "thh" to "ථ", "dhh" to "ධ", "chh" to "ඡ",
            "sh" to "ශ", "Sh" to "ෂ", "SH" to "ෂ",
            "ch" to "ච", "Ch" to "ඡ", "CH" to "ඡ",
            "th" to "ත", "Th" to "ථ", "TH" to "ථ",
            "dh" to "ද", "Dh" to "ධ", "DH" to "ධ",
            "kh" to "ඛ", "gh" to "ඝ", "ph" to "ඵ", "bh" to "භ",
            "kya" to "ක්‍ය", "Kya" to "ක්‍ය",
            "kra" to "ක්‍ර", "Kra" to "ක්‍ර",
            "ky" to "ක්‍ය", "kr" to "ක්‍ර",
            "nd" to "ඳ", "ng" to "ඟ", "mb" to "ඹ", "nj" to "ඦ", "kn" to "ඥ"
        )

        private val singleConsonants = mapOf(
            "k" to "ක", "K" to "ඛ",
            "g" to "ග", "G" to "ඝ",
            "c" to "ච", "C" to "ඡ",
            "j" to "ජ", "J" to "ඣ",
            "t" to "ට", "T" to "ඨ",
            "d" to "ඩ", "D" to "ඪ",
            "n" to "න", "N" to "ණ",
            "p" to "ප", "P" to "ඵ",
            "b" to "බ", "B" to "ඹ",
            "m" to "ම", "M" to "ම",
            "y" to "ය", "Y" to "ය",
            "r" to "ර", "R" to "ඍ",
            "l" to "ල", "L" to "ළ",
            "v" to "ව", "V" to "ව", "w" to "ව", "W" to "ව",
            "s" to "ස", "S" to "ෂ",
            "h" to "හ", "H" to "ඃ",
            "f" to "ෆ", "F" to "ෆ",
            "q" to "ද",
            "x" to "ං", "X" to "ඞ"
        )
    }
}
