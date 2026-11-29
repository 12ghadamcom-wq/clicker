package com.example

import com.example.engine.PrecisionClickScheduler
import com.example.model.TargetTime
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun targetTime_formatsWithLeadingZeroes() {
    val time = TargetTime(hour = 9, minute = 5, second = 3, centisecond = 7)
    assertEquals("09:05:03:07", time.formatHmsCs())
  }

  @Test
  fun computeNextTriggerEpochMs_schedulesLaterSameDay() {
    val tz = TimeZone.getTimeZone("UTC")
    val now =
      Calendar.getInstance(tz).apply {
        set(2026, Calendar.NOVEMBER, 29, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val target = TargetTime(hour = 10, minute = 0, second = 15, centisecond = 25)
    val triggerMs = PrecisionClickScheduler.computeNextTriggerEpochMs(target, now.timeInMillis, tz)
    assertEquals(now.timeInMillis + 15_250L, triggerMs)
  }

  @Test
  fun computeNextTriggerEpochMs_rollsToNextDayWhenPassed() {
    val tz = TimeZone.getTimeZone("UTC")
    val now =
      Calendar.getInstance(tz).apply {
        set(2026, Calendar.NOVEMBER, 29, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val target = TargetTime(hour = 9, minute = 0, second = 0, centisecond = 0)
    val triggerMs = PrecisionClickScheduler.computeNextTriggerEpochMs(target, now.timeInMillis, tz)
    val expected =
      Calendar.getInstance(tz).apply {
        set(2026, Calendar.NOVEMBER, 30, 9, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }
    assertEquals(expected.timeInMillis, triggerMs)
  }

  @Test
  fun computeTriggerEpochWithGraceMs_triggersImmediatelyWithinGraceWindow() {
    val tz = TimeZone.getTimeZone("UTC")
    val now =
      Calendar.getInstance(tz).apply {
        set(2026, Calendar.NOVEMBER, 29, 10, 0, 30)
        set(Calendar.MILLISECOND, 0)
      }
    val target = TargetTime(hour = 10, minute = 0, second = 0, centisecond = 0)
    val triggerMs =
      PrecisionClickScheduler.computeTriggerEpochWithGraceMs(
        targetTime = target,
        nowEpochMs = now.timeInMillis,
        graceWindowMs = 60_000L,
        timeZone = tz,
      )
    assertEquals(now.timeInMillis, triggerMs)
  }
}
