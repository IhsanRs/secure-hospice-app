package com.example.hospiceapp.security

import java.text.SimpleDateFormat
import java.util.Locale

object Validators {
    private val namePattern = Regex("^\\p{L}[\\p{L} '\\-]{0,49}$")
    private val phonePattern = Regex("^[0-9+ ]{7,15}$")
    private val datePattern = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val timePattern = Regex("^\\d{2}:\\d{2}$")

    fun name(v: String): String? =
        if (namePattern.matches(v.trim())) null else "Letters only, 1-50 characters"

    fun phone(v: String): String? =
        if (phonePattern.matches(v.trim())) null else "7-15 digits (+ and spaces allowed)"

    fun required(v: String): String? =
        if (v.trim().length in 1..60) null else "Required (max 60 characters)"

    fun date(v: String): String? {
        if (!datePattern.matches(v.trim())) return "Use YYYY-MM-DD"
        return try {
            SimpleDateFormat("yyyy-MM-dd", Locale.UK).apply { isLenient = false }.parse(v.trim())
            null
        } catch (e: Exception) {
            "Not a real date"
        }
    }

    fun time(v: String): String? {
        if (!timePattern.matches(v.trim())) return "Use HH:mm (24-hour)"
        return try {
            SimpleDateFormat("HH:mm", Locale.UK).apply { isLenient = false }.parse(v.trim())
            null
        } catch (e: Exception) {
            "Not a real time"
        }
    }

    fun notes(v: String): String? =
        if (v.length <= 100) null else "Maximum 100 characters"

    // Call only after date() and time() have returned null
    fun toMillis(date: String, time: String): Long? = try {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.UK)
            .apply { isLenient = false }
            .parse("${date.trim()} ${time.trim()}")?.time
    } catch (e: Exception) {
        null
    }

    fun careText(v: String): String? =
        if (v.trim().length in 1..500) null else "Required, maximum 500 characters"
}