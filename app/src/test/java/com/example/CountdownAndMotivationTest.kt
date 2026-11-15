package com.example

import com.example.domain.CountdownCalculator
import com.example.domain.MotivationalMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CountdownAndMotivationTest {

    @Test
    fun `monotonic countdown rounds up partial seconds and clamps at zero`() {
        val endElapsed = 500_000L
        assertEquals(500, CountdownCalculator.computeRemainingSeconds(endElapsed, 0L))
        assertEquals(500, CountdownCalculator.computeRemainingSeconds(endElapsed, 1L))
        assertEquals(499, CountdownCalculator.computeRemainingSeconds(endElapsed, 1000L))
        assertEquals(1, CountdownCalculator.computeRemainingSeconds(endElapsed, 499_500L))
        assertEquals(0, CountdownCalculator.computeRemainingSeconds(endElapsed, 500_000L))
        assertEquals(0, CountdownCalculator.computeRemainingSeconds(endElapsed, 550_000L))
    }

    @Test
    fun `motivational messages switch every 60 seconds and include required phrases`() {
        val msg0 = MotivationalMessages.messageForRemainingSeconds(500, 500)
        val msg59 = MotivationalMessages.messageForRemainingSeconds(441, 500)
        val msg60 = MotivationalMessages.messageForRemainingSeconds(440, 500)
        val msg120 = MotivationalMessages.messageForRemainingSeconds(380, 500)

        assertEquals("Get up. Your day is waiting.", msg0)
        assertEquals(msg0, msg59)
        assertEquals("No more negotiation.", msg60)
        assertEquals("Your dreams are bigger than your bed.", msg120)

        val distinctQuotes = (0..480 step 60).map { elapsed ->
            MotivationalMessages.messageForElapsedSeconds(elapsed)
        }.toSet()
        assertTrue(distinctQuotes.size >= 8)
    }

    @Test
    fun `next alarm trigger schedules same day before 8am and next day after 8am`() {
        val tz = TimeZone.getTimeZone("UTC")
        val before8Am = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 14, 7, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val triggerSameDay = CountdownCalculator.computeNextAlarmTriggerMillis(8, 0, before8Am, tz)
        val expectedSameDay = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 14, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(expectedSameDay, triggerSameDay)

        val after8Am = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 14, 8, 1, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val triggerNextDay = CountdownCalculator.computeNextAlarmTriggerMillis(8, 0, after8Am, tz)
        val expectedNextDay = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 15, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(expectedNextDay, triggerNextDay)
    }
}
