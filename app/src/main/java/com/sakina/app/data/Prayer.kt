package com.sakina.app.data

enum class Prayer(val displayName: String, val arabicName: String) {
    FAJR("Fajr", "الفجر"),
    DHUHR("Dhuhr", "الظهر"),
    ASR("Asr", "العصر"),
    MAGHRIB("Maghrib", "المغرب"),
    ISHA("Isha", "العشاء");

    companion object {
        fun fromName(name: String): Prayer? = entries.find { it.name == name }
    }
}
