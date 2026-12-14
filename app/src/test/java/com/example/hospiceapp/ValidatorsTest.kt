package com.example.hospiceapp

import com.example.hospiceapp.security.Validators
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun validNameWithHyphenAndApostrophe_isAccepted() {
        assertNull(Validators.name("Anne-Marie O'Neil"))
    }

    @Test
    fun nameWithDigits_isRejected() {
        assertNotNull(Validators.name("Bob123"))
    }

    @Test
    fun sqlInjectionInName_isRejected() {
        assertNotNull(Validators.name("'; DROP TABLE patients;--"))
    }

    @Test
    fun validPhone_isAccepted() {
        assertNull(Validators.phone("+44 7700 900123"))
    }

    @Test
    fun lettersInPhone_isRejected() {
        assertNotNull(Validators.phone("abc"))
    }

    @Test
    fun realDate_isAccepted() {
        assertNull(Validators.date("2026-12-14"))
    }

    @Test
    fun impossibleDate_isRejected() {
        assertNotNull(Validators.date("2026-02-30"))
    }

    @Test
    fun badTime_isRejected() {
        assertNotNull(Validators.time("25:61"))
    }

    @Test
    fun blankCareText_isRejected() {
        assertNotNull(Validators.careText("   "))
    }

    @Test
    fun careTextOver500Characters_isRejected() {
        assertNotNull(Validators.careText("a".repeat(501)))
    }
}