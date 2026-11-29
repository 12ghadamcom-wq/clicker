package com.example.data

import android.content.Context
import com.example.model.TargetTime

class AutoClickPreferences(context: Context) {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadIntervalMs(): Long = prefs.getLong(KEY_INTERVAL_MS, 10L).coerceAtLeast(1L)

  fun saveIntervalMs(intervalMs: Long) {
    prefs.edit().putLong(KEY_INTERVAL_MS, intervalMs.coerceAtLeast(1L)).apply()
  }

  fun loadClickLimit(): Int = prefs.getInt(KEY_CLICK_LIMIT, 5).coerceAtLeast(0)

  fun saveClickLimit(limit: Int) {
    prefs.edit().putInt(KEY_CLICK_LIMIT, limit.coerceAtLeast(0)).apply()
  }

  fun loadTargetTime(): TargetTime =
    TargetTime(
      hour = prefs.getInt(KEY_HOUR, 0).coerceIn(0, 23),
      minute = prefs.getInt(KEY_MINUTE, 0).coerceIn(0, 59),
      second = prefs.getInt(KEY_SECOND, 0).coerceIn(0, 59),
      centisecond = prefs.getInt(KEY_CENTISECOND, 0).coerceIn(0, 99),
    )

  fun saveTargetTime(time: TargetTime) {
    prefs
      .edit()
      .putInt(KEY_HOUR, time.hour.coerceIn(0, 23))
      .putInt(KEY_MINUTE, time.minute.coerceIn(0, 59))
      .putInt(KEY_SECOND, time.second.coerceIn(0, 59))
      .putInt(KEY_CENTISECOND, time.centisecond.coerceIn(0, 99))
      .apply()
  }

  fun loadTargetPoint(): Triple<Boolean, Float, Float> {
    val hasPoint = prefs.getBoolean(KEY_HAS_POINT, false)
    val x = prefs.getFloat(KEY_TARGET_X, 0f)
    val y = prefs.getFloat(KEY_TARGET_Y, 0f)
    return Triple(hasPoint, x, y)
  }

  fun saveTargetPoint(hasPoint: Boolean, x: Float, y: Float) {
    prefs
      .edit()
      .putBoolean(KEY_HAS_POINT, hasPoint)
      .putFloat(KEY_TARGET_X, x)
      .putFloat(KEY_TARGET_Y, y)
      .apply()
  }

  private companion object {
    const val PREFS_NAME = "auto_click_prefs"
    const val KEY_INTERVAL_MS = "interval_ms"
    const val KEY_CLICK_LIMIT = "click_limit"
    const val KEY_HOUR = "target_hour"
    const val KEY_MINUTE = "target_minute"
    const val KEY_SECOND = "target_second"
    const val KEY_CENTISECOND = "target_centisecond"
    const val KEY_HAS_POINT = "has_target_point"
    const val KEY_TARGET_X = "target_x"
    const val KEY_TARGET_Y = "target_y"
  }
}
