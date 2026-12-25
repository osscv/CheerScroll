package net.dkly.cheerscroll

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** The parts of the app that are pure logic, checked without a device. */
class SignLogicTest {

    // ---- Looks ----

    @Test
    fun lookNamesAreUnique() {
        // The gallery uses the name as each tile's key, so a duplicate would crash it.
        assertEquals(Presets.size, Presets.map { it.name }.toSet().size)
    }

    @Test
    fun everyCategoryHasLooks() {
        LookCategory.entries.forEach { c -> assertTrue("$c is empty", Presets.any { it.category == c }) }
    }

    @Test
    fun aLookKeepsTheUsersWords() {
        val mine = SignConfig(
            text = "HELLO MUM", highlight = "MUM", countdown = Countdown.S10,
            panelCount = 3, panelIndex = 1, brightnessBoost = true,
        )
        Presets.forEach { look ->
            val sign = look.withWordsOf(mine)
            assertEquals("HELLO MUM", sign.text)
            assertEquals("MUM", sign.highlight)
            assertEquals(Countdown.S10, sign.countdown)
            assertEquals(3 to 1, sign.panelCount to sign.panelIndex)
            assertTrue(sign.brightnessBoost)
            assertEquals(look.config.color1, sign.color1)
            assertEquals(look.config.bgMode, sign.bgMode)
        }
    }

    @Test
    fun aLookCanBringItsOwnWords() {
        val look = Presets.first()
        assertEquals(look.config.text, look.withOwnWords(SignConfig(text = "MINE")).text)
    }

    // ---- Undo ----

    @Test
    fun undoStepsBackOneSettledEditAtATime() {
        val a = SignConfig(text = "A")
        val b = a.copy(text = "B")
        val c = a.copy(text = "C")
        val history = EditHistory(a)
        assertFalse(history.canUndo(a))
        history.record(b)
        history.record(b)   // nothing changed, so no extra step
        history.record(c)
        assertEquals(b, history.undo(c))
        assertEquals(a, history.undo(b))
        assertFalse(history.canUndo(a))
        assertEquals(a, history.undo(a))
    }

    @Test
    fun undoAlsoCoversAnEditThatHasNotSettled() {
        val a = SignConfig(text = "A")
        val history = EditHistory(a)
        val typing = a.copy(text = "AB")
        assertTrue(history.canUndo(typing))
        assertEquals(a, history.undo(typing))
    }

    @Test
    fun undoLeavesBrightnessAlone() {
        val a = SignConfig(text = "A")
        val history = EditHistory(a)
        assertFalse(history.canUndo(a.copy(brightnessBoost = true)))
        val b = a.copy(text = "B", brightnessBoost = true)
        history.record(b)
        assertEquals(a.copy(brightnessBoost = true), history.undo(b))
    }

    @Test
    fun undoHistoryIsLimited() {
        val history = EditHistory(SignConfig(text = "0"), limit = 3)
        (1..5).forEach { history.record(SignConfig(text = "$it")) }
        var sign = SignConfig(text = "5")
        while (history.canUndo(sign)) sign = history.undo(sign)
        assertEquals("2", sign.text)
    }

    // ---- Countdown ----

    @Test
    fun countdownLabels() {
        assertEquals("10", countdownLabel(10_000))
        assertEquals("10", countdownLabel(9_001))
        assertEquals("1", countdownLabel(1))
        assertNull(countdownLabel(0))
        assertNull(countdownLabel(-5))
        assertEquals("1:00", countdownLabel(60_000))
        assertEquals("1:05", countdownLabel(65_000))
        assertEquals("2:03:09", countdownLabel((2 * 3600 + 3 * 60 + 9) * 1000L))
    }

    @Test
    fun countdownEnds() {
        assertNull(Countdown.OFF.endsAt(0))
        assertEquals(11_000L, Countdown.S10.endsAt(1_000))
        assertEquals(301_000L, Countdown.M5.endsAt(1_000))
    }

    @Test
    fun midnightIsTheStartOfTomorrow() {
        val evening = Calendar.getInstance().apply { clear(); set(2026, Calendar.DECEMBER, 31, 23, 59, 30) }
        val end = Calendar.getInstance().apply { timeInMillis = Countdown.MIDNIGHT.endsAt(evening.timeInMillis)!! }
        assertEquals(2027, end.get(Calendar.YEAR))
        assertEquals(1, end.get(Calendar.DAY_OF_YEAR))
        assertEquals(0, end.get(Calendar.HOUR_OF_DAY))
        assertEquals("30", countdownLabel(end.timeInMillis - evening.timeInMillis))
    }

    @Test
    fun countingDownShowsOnlyTheNumber() {
        val sign = SignConfig(text = "HAPPY NEW YEAR", highlight = "NEW", alternate = true, panelCount = 3, panelIndex = 2)
        val counting = sign.countingDown("9")
        assertEquals("9", counting.text)
        assertEquals("", counting.highlight)
        assertFalse(counting.alternate)
        assertEquals(1, counting.panelCount)
        assertEquals(sign.color1, counting.color1)
    }

    // ---- Saved signs and the beat ----

    @Test
    fun swipingVisitsEverySavedSignAndWraps() {
        assertEquals(0, nextDeckIndex(-1, 3, 1))
        assertEquals(1, nextDeckIndex(0, 3, 1))
        assertEquals(0, nextDeckIndex(2, 3, 1))
        assertEquals(2, nextDeckIndex(-1, 3, -1))
        assertEquals(2, nextDeckIndex(0, 3, -1))
        assertEquals(0, nextDeckIndex(7, 3, 1))   // signs were deleted since
    }

    @Test
    fun beatFollowsTheTaps() {
        assertNull(tappedPeriod(listOf(1_000)))
        assertEquals(0.5f, tappedPeriod(listOf(1_000, 1_500, 2_000))!!, 0.001f)
        assertEquals(2f, tappedPeriod(listOf(0, 60_000))!!, 0f)
        assertEquals(0.34f, tappedPeriod(listOf(0, 10))!!, 0f)
    }
}
