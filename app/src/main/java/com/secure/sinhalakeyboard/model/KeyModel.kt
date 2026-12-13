package com.secure.sinhalakeyboard.model

enum class KeyType {
    CHARACTER,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    SWITCH_TO_SYMBOLS,
    SWITCH_TO_SYMBOLS_PAGE_2,
    SWITCH_TO_ABC,
    GLOBE,
    MODE_CHANGE,
    EMOJI_TAB,
    ACTION
}

data class KeyModel(
    val id: String,
    val normalLabel: String,
    val normalOutput: String,
    val shiftLabel: String,
    val shiftOutput: String,
    val type: KeyType = KeyType.CHARACTER,
    val weight: Float = 1.0f,
    val displayNormal: String? = null,
    val displayShift: String? = null,
    val longPress: LongPressItem? = null
)
