package com.secure.sinhalakeyboard

import android.view.inputmethod.InputConnection
import com.secure.sinhalakeyboard.engine.SinhalaComposer
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Proxy

class SinhalaComposerTest {

    private lateinit var composer: SinhalaComposer
    private lateinit var mockBuffer: StringBuilder
    private lateinit var mockIc: InputConnection

    @Before
    fun setUp() {
        composer = SinhalaComposer()
        mockBuffer = StringBuilder()

        // Create lightweight dynamic proxy for InputConnection to test in JVM without Android framework
        val handler = InvocationHandler { _, method, args ->
            when (method.name) {
                "commitText" -> {
                    val text = args[0] as CharSequence
                    mockBuffer.append(text)
                    true
                }
                "deleteSurroundingText" -> {
                    val beforeLength = args[0] as Int
                    if (mockBuffer.length >= beforeLength) {
                        mockBuffer.delete(mockBuffer.length - beforeLength, mockBuffer.length)
                    }
                    true
                }
                "getTextBeforeCursor" -> {
                    val n = args[0] as Int
                    val len = mockBuffer.length
                    val start = (len - n).coerceAtLeast(0)
                    mockBuffer.substring(start, len)
                }
                else -> null
            }
        }

        mockIc = Proxy.newProxyInstance(
            InputConnection::class.java.classLoader,
            arrayOf(InputConnection::class.java),
            handler
        ) as InputConnection
    }

    @Test
    fun testEveryConsonantWithEveryPillamaInWijesekara() {
        val consonants = listOf(
            "ක", "ඛ", "ග", "ඝ", "ඞ", "ච", "ඡ", "ජ", "ඣ", "ඤ",
            "ට", "ඨ", "ඩ", "ඪ", "ණ", "ත", "ථ", "ද", "ධ", "න",
            "ප", "ඵ", "බ", "භ", "ම", "ය", "ර", "ල", "ව", "ශ",
            "ෂ", "ස", "හ", "ළ", "ෆ"
        )

        var totalTested = 0
        for (c in consonants) {
            // Test 1: Simple Direct Suffix Pillam
            val directPillam = listOf(
                "ා" to "ා",
                "ැ" to "ැ",
                "ෑ" to "ෑ",
                "ි" to "ි",
                "ී" to "ී",
                "ු" to "ු",
                "ූ" to "ූ",
                "ෘ" to "ෘ"
            )

            for ((inputPillama, expectedPillama) in directPillam) {
                mockBuffer.clear()
                composer.reset()
                composer.handleInput(c, mockIc)
                composer.handleInput(inputPillama, mockIc)
                assertEquals("Failed for $c + $inputPillama", "$c$expectedPillama", mockBuffer.toString())
                totalTested++
            }

            // Test 2: Kombuwa Reordering (ෙ + consonant = consonant + ෙ)
            mockBuffer.clear()
            composer.reset()
            composer.handleInput("ෙ", mockIc)
            composer.handleInput(c, mockIc)
            assertEquals("Failed Kombuwa for $c", "$c\u0DD9", mockBuffer.toString())
            totalTested++

            // Test 3: Diga Kombuwa (ෙ + consonant + ් = consonant + ේ)
            mockBuffer.clear()
            composer.reset()
            composer.handleInput("ෙ", mockIc)
            composer.handleInput(c, mockIc)
            composer.handleInput("්", mockIc)
            assertEquals("Failed Diga Kombuwa for $c", "$c\u0DDA", mockBuffer.toString())
            totalTested++

            // Test 4: Kombu Aela (ෙ + consonant + ා = consonant + ො)
            mockBuffer.clear()
            composer.reset()
            composer.handleInput("ෙ", mockIc)
            composer.handleInput(c, mockIc)
            composer.handleInput("ා", mockIc)
            assertEquals("Failed Kombu Aela for $c", "$c\u0DDC", mockBuffer.toString())
            totalTested++

            // Test 5: Kombu Aela Hal (ෙ + consonant + ා + ් = consonant + ෝ)
            mockBuffer.clear()
            composer.reset()
            composer.handleInput("ෙ", mockIc)
            composer.handleInput(c, mockIc)
            composer.handleInput("ා", mockIc)
            composer.handleInput("්", mockIc)
            assertEquals("Failed Kombu Aela Hal for $c", "$c\u0DDD", mockBuffer.toString())
            totalTested++

            // Test 6: Kombu Deka (ෙ + ෙ + consonant = consonant + ෛ)
            mockBuffer.clear()
            composer.reset()
            composer.handleInput("ෙ", mockIc)
            composer.handleInput("ෙ", mockIc)
            composer.handleInput(c, mockIc)
            assertEquals("Failed Kombu Deka for $c", "$c\u0DDB", mockBuffer.toString())
            totalTested++
        }

        println("Successfully tested $totalTested Wijesekara consonant-pillama combinations!")
    }

    @Test
    fun testPillamUpgrades() {
        // කැ + ් -> කෑ
        mockBuffer.clear()
        composer.reset()
        composer.handleInput("ක", mockIc)
        composer.handleInput("ැ", mockIc)
        composer.handleInput("්", mockIc)
        assertEquals("කෑ", mockBuffer.toString())

        // කි + ් -> කී
        mockBuffer.clear()
        composer.reset()
        composer.handleInput("ක", mockIc)
        composer.handleInput("ි", mockIc)
        composer.handleInput("්", mockIc)
        assertEquals("කී", mockBuffer.toString())

        // කු + ් -> කූ
        mockBuffer.clear()
        composer.reset()
        composer.handleInput("ක", mockIc)
        composer.handleInput("ු", mockIc)
        composer.handleInput("්", mockIc)
        assertEquals("කූ", mockBuffer.toString())
    }

    @Test
    fun testConsecutiveKombuwaWords() {
        // Test "නෙමෙයි" (nemei)
        mockBuffer.clear()
        composer.reset()
        val inputs = listOf("ෙ", "න", "ෙ", "ම", "ය", "ි")
        for (inp in inputs) {
            composer.handleInput(inp, mockIc)
        }
        assertEquals("නෙමෙයි", mockBuffer.toString())

        // Test "එහෙම" (ehema: එ + ෙ + හ + ම)
        mockBuffer.clear()
        composer.reset()
        val inputsEhema = listOf("එ", "ෙ", "හ", "ම")
        for (inp in inputsEhema) {
            composer.handleInput(inp, mockIc)
        }
        assertEquals("එහෙම", mockBuffer.toString())
    }
}
