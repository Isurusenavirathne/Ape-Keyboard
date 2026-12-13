package com.secure.sinhalakeyboard

import com.secure.sinhalakeyboard.engine.PhoneticEngine
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class PhoneticEngineTest {

    private lateinit var engine: PhoneticEngine

    @Before
    fun setUp() {
        engine = PhoneticEngine()
    }

    @Test
    fun testEveryConsonantWithEveryVowelPillama() {
        // 35 Consonant pairs (Singlish prefix to expected Sinhala base consonant)
        val consonants = mapOf(
            "k" to "ක", "K" to "ඛ", "g" to "ග", "G" to "ඝ",
            "c" to "ච", "C" to "ඡ", "j" to "ජ", "J" to "ඣ",
            "t" to "ට", "T" to "ඨ", "d" to "ඩ", "D" to "ඪ",
            "n" to "න", "N" to "ණ", "p" to "ප", "P" to "ඵ",
            "b" to "බ", "B" to "ඹ", "m" to "ම", "y" to "ය",
            "r" to "ර", "l" to "ල", "L" to "ළ", "v" to "ව",
            "w" to "ව", "s" to "ස", "S" to "ෂ", "h" to "හ",
            "f" to "ෆ", "th" to "ත", "dh" to "ද", "sh" to "ශ",
            "ch" to "ච", "kh" to "ඛ", "gh" to "ඝ"
        )

        // 14 Vowel modifier suffixes (Singlish suffix to expected Pillama)
        val vowels = mapOf(
            "a" to "",       // Inherent 'a'
            "aa" to "ා",     // Aelapilla
            "ae" to "ැ",     // Aetapilla
            "aae" to "ෑ",    // Diga Aetapilla
            "i" to "ි",      // Ispilla
            "ii" to "ී",     // Diga Ispilla
            "u" to "ු",      // Papilla
            "uu" to "ූ",     // Diga Papilla
            "e" to "ෙ",      // Kombuwa
            "ee" to "ේ",     // Diga Kombuwa
            "ai" to "ෛ",     // Kombu Deka
            "o" to "ො",      // Kombu Aela
            "oo" to "ෝ",     // Kombu Aela Hal
            "au" to "ෞ"      // Kombu Gayan
        )

        var testedCount = 0
        for ((cKey, cBase) in consonants) {
            for ((vKey, vPillama) in vowels) {
                val singlishInput = "$cKey$vKey"
                val expectedResult = "$cBase$vPillama"
                val actualResult = engine.convert(singlishInput)
                assertEquals("Failed for Singlish input: '$singlishInput'", expectedResult, actualResult)
                testedCount++
            }
        }
        println("Successfully tested $testedCount Phonetic consonant-vowel combinations!")
    }

    @Test
    fun testStandaloneVowels() {
        val standaloneTests = mapOf(
            "e" to "එ",
            "ee" to "ඒ",
            "i" to "ඉ",
            "ii" to "ඊ",
            "u" to "උ",
            "uu" to "ඌ",
            "o" to "ඔ",
            "oo" to "ඕ",
            "a" to "අ",
            "aa" to "ආ",
            "ae" to "ඇ",
            "aae" to "ඈ"
        )

        for ((input, expected) in standaloneTests) {
            val actual = engine.convert(input)
            assertEquals("Failed for standalone vowel: '$input'", expected, actual)
        }
    }

    @Test
    fun testCommonWordsAndEdgeCases() {
        val wordTests = mapOf(
            "karanna" to "කරන්න",
            "nemei" to "නෙමෙයි",
            "kohomadha" to "කොහොමද",
            "gedhara" to "ගෙදර",
            "subha" to "සුභ",
            "sri" to "ශ්‍රී",
            "lanka" to "ලංකා",
            "aeya" to "ඇය",
            "eyaa" to "එයා",
            "mang" to "මං",
            "manga" to "මඟ",
            "nang" to "නං",
            "nanga" to "නඟ"
        )

        for ((input, expected) in wordTests) {
            val actual = engine.convert(input)
            assertEquals("Failed for word: '$input'", expected, actual)
        }
    }
}
