package com.secure.sinhalakeyboard.engine

class SuggestionEngine {

    private val sinhalaWords = listOf(
        "කරන්න", "කරනවා", "කරන්නම්", "කරලා", "කරමු", "කරති", "කරන",
        "අම්මා", "තාත්තා", "ලංකාව", "ශ්‍රී", "ස්තූතියි", "කොහොමද", "ඔයා", "ඔයාට",
        "මම", "මගේ", "අපේ", "එනවා", "යනවා", "නෑ", "ඔව්", "හොඳයි", "බොහොම",
        "තෙරුවන්", "සරණයි", "ආයුබෝවන්", "සුභ", "උදෑසනක්", "සුබ", "රාත්‍රියක්",
        "ගොඩක්", "ලස්සනයි", "මොකද", "එපා", "ඕන", "ඕනේ", "කියන්න", "කියනවා",
        "දන්නවා", "දන්නේ", "වෙලාව", "දැනට", "ගැන", "මත", "සහ", "නමුත්",
        "නැත", "ඇත", "තිබේ", "වෙයි", "වෙනවා", "වෙනස්", "හැම", "සියලු",
        "ලබා", "දෙන්න", "ගන්න", "බලන්න", "අහන්න", "හිතන්න", "යන්න", "එන්න",
        "ඉන්න", "ඉන්නවා", "ඉන්නෙ", "ඉන්නම්", "ලැබෙනවා", "සිදුවෙනවා", "නැවත",
        "හැමෝටම", "ස්තුතියි", "කවුද", "කොහෙද", "ඇයි", "කවදාද", "කීයද",
        "ගෙදර", "වැඩ", "පාසල", "යාළුවා", "මිතුරා", "ආදරෙයි", "සතුටුයි", "පොඩියක්",
        "නැවතත්", "සැමවිටම", "දිනය", "වේලාව", "දුරකථනය", "පණිවුඩය"
    )

    private val englishWords = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I", "it",
        "for", "not", "on", "with", "he", "as", "you", "do", "at", "this",
        "but", "his", "by", "from", "they", "we", "say", "her", "she", "or",
        "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
        "when", "make", "can", "like", "time", "no", "just", "him", "know",
        "take", "people", "into", "year", "your", "good", "some", "could",
        "them", "see", "other", "than", "then", "now", "look", "only", "come",
        "its", "over", "think", "also", "back", "after", "use", "two", "how",
        "our", "work", "first", "well", "way", "even", "new", "want", "because",
        "any", "these", "give", "day", "most", "us", "hello", "help", "held",
        "thanks", "please", "sorry", "great", "awesome", "today", "tomorrow",
        "yesterday", "always", "never", "sometimes", "morning", "night",
        "evening", "friend", "family", "love", "happy", "beautiful", "welcome"
    )

    fun getSuggestions(query: String, isSinhala: Boolean): List<String> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()

        val list = if (isSinhala) sinhalaWords else englishWords
        val matches = mutableListOf<String>()

        // 1. Exact prefix matches
        for (w in list) {
            if (w.startsWith(q, ignoreCase = true) && w.lowercase() != q.lowercase()) {
                matches.add(w)
                if (matches.size >= 5) break
            }
        }

        // 2. Contains matches if prefix matches are few
        if (matches.size < 5) {
            for (w in list) {
                if (w.contains(q, ignoreCase = true) && !matches.contains(w) && w.lowercase() != q.lowercase()) {
                    matches.add(w)
                    if (matches.size >= 5) break
                }
            }
        }

        return matches
    }
}
