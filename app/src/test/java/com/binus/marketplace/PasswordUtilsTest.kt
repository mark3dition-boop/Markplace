package com.binus.marketplace

import com.binus.marketplace.data.PasswordUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordUtilsTest {
    @Test
    fun hashesAndVerifiesPassword() {
        val hash = PasswordUtils.hashPassword("Secret123")
        assertTrue(hash.startsWith("sha256$"))
        assertTrue(PasswordUtils.verifyPassword(hash, "Secret123"))
        assertFalse(PasswordUtils.verifyPassword(hash, "Wrong123"))
    }

    @Test
    fun validatesBirthDateAndDigits() {
        assertTrue(PasswordUtils.isDigitsOnly("081234567890"))
        assertFalse(PasswordUtils.isDigitsOnly("0812-345"))
        assertNull(PasswordUtils.validateBirthDate("2004-05-17"))
        assertNotNull(PasswordUtils.validateBirthDate("2020-01-01"))
        assertNotNull(PasswordUtils.validateBirthDate("2099-01-01"))
    }

    @Test
    fun extractsFirstSentenceForNotificationPreview() {
        val preview = PasswordUtils.notificationPreview("Masih ada kak? Saya mau ambil besok.\nTerima kasih")
        assertEquals("Masih ada kak?", preview)
    }

    @Test
    fun locksOutAfterFiveFailures() {
        val user = "lock_test_user"
        PasswordUtils.clearFailedLogins(user)
        val now = 1_000_000L
        repeat(4) {
            assertFalse(PasswordUtils.recordFailedLogin(user, now))
            assertFalse(PasswordUtils.checkLockedOut(user, now))
        }
        assertTrue(PasswordUtils.recordFailedLogin(user, now))
        assertTrue(PasswordUtils.checkLockedOut(user, now + 10_000L))
        assertFalse(PasswordUtils.checkLockedOut(user, now + 6 * 60 * 1000L))
    }
}
