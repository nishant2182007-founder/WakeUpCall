package com.example.domain

object MotivationalMessages {

    private val intervalMessages = listOf(
        "Get up. Your day is waiting.",
        "No more negotiation.",
        "Your dreams are bigger than your bed.",
        "Motion creates momentum. Walk to your QR code.",
        "Comfort is the enemy of the person you're becoming.",
        "Halfway gone. Prove you meant what you set last night.",
        "Don't trade your morning for five more minutes.",
        "Final stretch. Scan the code and own today.",
        "Seconds left. Move now."
    )

    /**
     * Returns a motivational message that rotates every 60 seconds of elapsed time.
     */
    fun messageForRemainingSeconds(remainingSeconds: Int, totalDurationSeconds: Int): String {
        val safeTotal = totalDurationSeconds.coerceAtLeast(1)
        val clampedRemaining = remainingSeconds.coerceIn(0, safeTotal)
        val elapsedSeconds = (safeTotal - clampedRemaining).coerceAtLeast(0)
        return messageForElapsedSeconds(elapsedSeconds)
    }

    fun messageForElapsedSeconds(elapsedSeconds: Int): String {
        val safeElapsed = elapsedSeconds.coerceAtLeast(0)
        val intervalIndex = (safeElapsed / 60).coerceAtMost(intervalMessages.lastIndex)
        return intervalMessages[intervalIndex]
    }
}
