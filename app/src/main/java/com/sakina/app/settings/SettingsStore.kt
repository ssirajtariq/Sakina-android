package com.sakina.app.settings

import android.content.Context
import android.content.SharedPreferences

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("sakina_settings", Context.MODE_PRIVATE)

    var displayName: String
        get() = prefs.getString(KEY_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_NAME, value).apply()

    var useCurrentLocation: Boolean
        get() = prefs.getBoolean(KEY_USE_LOCATION, false)
        set(value) = prefs.edit().putBoolean(KEY_USE_LOCATION, value).apply()

    var latitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LAT, java.lang.Double.doubleToRawLongBits(DEFAULT_LAT)))
        set(value) = prefs.edit().putLong(KEY_LAT, java.lang.Double.doubleToRawLongBits(value)).apply()

    var longitude: Double
        get() = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LON, java.lang.Double.doubleToRawLongBits(DEFAULT_LON)))
        set(value) = prefs.edit().putLong(KEY_LON, java.lang.Double.doubleToRawLongBits(value)).apply()

    var locationLabel: String
        get() = prefs.getString(KEY_LOCATION_LABEL, "Cairo, Egypt") ?: "Cairo, Egypt"
        set(value) = prefs.edit().putString(KEY_LOCATION_LABEL, value).apply()

    var calculationMethod: String
        get() = prefs.getString(KEY_METHOD, "EGYPTIAN") ?: "EGYPTIAN"
        set(value) = prefs.edit().putString(KEY_METHOD, value).apply()

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFS, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFS, value).apply()

    var friendNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_FRIEND_NOTIFS, true)
        set(value) = prefs.edit().putBoolean(KEY_FRIEND_NOTIFS, value).apply()

    fun resetLocationToCairo() {
        latitude = DEFAULT_LAT
        longitude = DEFAULT_LON
        locationLabel = "Cairo, Egypt"
        useCurrentLocation = false
    }

    companion object {
        private const val KEY_NAME = "display_name"
        private const val KEY_USE_LOCATION = "use_location"
        private const val KEY_LAT = "lat"
        private const val KEY_LON = "lon"
        private const val KEY_LOCATION_LABEL = "location_label"
        private const val KEY_METHOD = "calc_method"
        private const val KEY_NOTIFS = "notifications"
        private const val KEY_FRIEND_NOTIFS = "friend_notifications"
        const val DEFAULT_LAT = 30.0444
        const val DEFAULT_LON = 31.2357
    }
}
