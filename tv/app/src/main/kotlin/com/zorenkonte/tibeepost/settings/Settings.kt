package com.zorenkonte.tibeepost.settings

import android.content.Context
import android.content.SharedPreferences
import com.zorenkonte.tibeepost.model.HexColor
import com.zorenkonte.tibeepost.model.NotificationDefaults
import com.zorenkonte.tibeepost.model.Position
import com.zorenkonte.tibeepost.model.SoundSpec

class Settings(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(SettingsKeys.FILE, Context.MODE_PRIVATE)

    var token: String
        get() = prefs.getString(SettingsKeys.TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(SettingsKeys.TOKEN, value).apply()

    var onboardingDone: Boolean
        get() = prefs.getBoolean(SettingsKeys.ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(SettingsKeys.ONBOARDING_DONE, value).apply()

    var autostart: Boolean
        get() = prefs.getBoolean(SettingsKeys.AUTOSTART, true)
        set(value) = prefs.edit().putBoolean(SettingsKeys.AUTOSTART, value).apply()

    var widthPercent: Int
        get() = prefs.getInt(SettingsKeys.WIDTH_PERCENT, 60)
        set(value) = prefs.edit().putInt(SettingsKeys.WIDTH_PERCENT, value).apply()

    var durationSeconds: Int
        get() = prefs.getInt(SettingsKeys.DURATION_SECONDS, 15)
        set(value) = prefs.edit().putInt(SettingsKeys.DURATION_SECONDS, value).apply()

    var dim: Float
        get() = prefs.getFloat(SettingsKeys.DIM, 0f)
        set(value) = prefs.edit().putFloat(SettingsKeys.DIM, value).apply()

    var background: String
        get() = prefs.getString(SettingsKeys.BACKGROUND, "#FFFFFF") ?: "#FFFFFF"
        set(value) = prefs.edit().putString(SettingsKeys.BACKGROUND, value).apply()

    var textColor: String
        get() = prefs.getString(SettingsKeys.TEXT_COLOR, "#111111") ?: "#111111"
        set(value) = prefs.edit().putString(SettingsKeys.TEXT_COLOR, value).apply()

    var accent: String
        get() = prefs.getString(SettingsKeys.ACCENT, "") ?: ""
        set(value) = prefs.edit().putString(SettingsKeys.ACCENT, value).apply()

    var position: String
        get() = prefs.getString(SettingsKeys.POSITION, "center") ?: "center"
        set(value) = prefs.edit().putString(SettingsKeys.POSITION, value).apply()

    var sound: String
        get() = prefs.getString(SettingsKeys.SOUND, "default") ?: "default"
        set(value) = prefs.edit().putString(SettingsKeys.SOUND, value).apply()

    var speechServer: String
        get() = prefs.getString(SettingsKeys.SPEECH_SERVER, "") ?: ""
        set(value) = prefs.edit().putString(SettingsKeys.SPEECH_SERVER, value.trim()).apply()

    fun toDefaults(): NotificationDefaults {
        val base = NotificationDefaults()
        return NotificationDefaults(
            durationSeconds = durationSeconds,
            position = Position.fromWire(position) ?: base.position,
            widthPercent = widthPercent,
            background = HexColor.parse(background) ?: base.background,
            textColor = HexColor.parse(textColor) ?: base.textColor,
            accent = HexColor.parse(accent),
            dim = dim,
            sound = SoundSpec.fromWire(sound) ?: base.sound,
        )
    }

    fun observe(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun stopObserving(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
}
