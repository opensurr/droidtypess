package com.droidtype.keyboard

object SuggestionEngine {
    private val words = listOf(
        "about", "above", "after", "again", "also", "always", "amazing", "android", "another", "any", "are", "around",
        "because", "before", "best", "better", "can", "check", "come", "could", "custom", "day", "did", "different",
        "do", "does", "done", "down", "each", "easy", "enjoy", "every", "example", "feel", "few", "find", "first",
        "for", "from", "fun", "get", "give", "going", "good", "great", "hello", "help", "here", "hey", "how", "idea",
        "image", "into", "is", "it", "just", "keyboard", "know", "like", "little", "look", "love", "make", "many", "maybe",
        "me", "more", "much", "my", "new", "next", "nice", "not", "now", "of", "off", "on", "one", "only", "or",
        "other", "our", "out", "please", "pretty", "really", "right", "see", "send", "some", "something", "sure", "take",
        "than", "thanks", "that", "the", "their", "there", "these", "they", "thing", "think", "this", "time", "to",
        "today", "too", "try", "use", "very", "want", "way", "we", "well", "what", "when", "where", "which", "who",
        "why", "will", "with", "without", "work", "would", "yes", "you", "your"
    )
    private val nextWords = listOf("the", "and", "you", "to", "it", "that", "is", "for", "with", "this")

    fun suggest(prefix: String): List<String> {
        if (prefix.isBlank()) return nextWords.take(3)
        val p = prefix.lowercase()
        return words.asSequence()
            .filter { it.startsWith(p) && it != p }
            .distinct()
            .take(3)
            .toList()
    }
}
