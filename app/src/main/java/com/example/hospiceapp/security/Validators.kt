package com.example.hospiceapp.security

import java.text.SimpleDateFormat
import java.util.Locale

object Validators {
    private val namePattern = Regex("^\\p{L}[\\p{L} '\\-]{0,49}$")
    private val phonePattern = Regex("^[0-9+ ]{7,15}$")
    private val datePattern = Regex("^\\d{4}-\\d{2}-\\d{2}$")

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
}