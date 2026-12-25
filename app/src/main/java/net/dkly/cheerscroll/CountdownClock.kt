package net.dkly.cheerscroll

import java.util.Calendar

/** Wall-clock millis at which a countdown started at [now] ends, or null when it is off. */
fun Countdown.endsAt(now: Long): Long? = when (this) {
    Countdown.OFF -> null
    Countdown.MIDNIGHT -> Calendar.getInstance().run {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        timeInMillis
    }
    else -> now + seconds * 1000L
}

/** "9", "1:05" or "2:03:09" for the time left, or null once it has run out. */
fun countdownLabel(millisLeft: Long): String? {
    if (millisLeft <= 0L) return null
    val total = (millisLeft + 999L) / 1000L   // round up, so it reads "1" until the very end
    val h = total / 3600
    val m = total / 60 % 60
    val s = total % 60
    fun Long.two() = toString().padStart(2, '0')
    return when {
        h > 0 -> "$h:${m.two()}:${s.two()}"
        total >= 60 -> "$m:${s.two()}"
        else -> "$s"
    }
}

/** This sign while it counts down: the same look, showing [label] large, still and unsplit. */
fun SignConfig.countingDown(label: String): SignConfig = copy(
    text = label,
    alternate = false,
    highlight = "",
    textStyle = TextStyleFx.NORMAL,
    verticalText = false,
    panelCount = 1,
    panelIndex = 0,
    motion = MotionMode.STATIC,
    sizeFraction = 1f,
)
