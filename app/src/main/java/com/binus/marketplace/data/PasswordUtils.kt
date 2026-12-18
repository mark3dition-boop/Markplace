package com.binus.marketplace.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

object PasswordUtils {
    private val random = SecureRandom()
    private val digitsOnly = Regex("^\\d+$")
    private val firstSentenceRegex = Regex("^.+?[.!?](?=\\s|$)")

    private data class Attempt(val count: Int, val lockoutEndMs: Long?)
    private val loginAttempts = ConcurrentHashMap<String, Attempt>()

    private const val MAX_ATTEMPTS = 5
    private const val LOCKOUT_MS = 5 * 60 * 1000L

    fun hashPassword(password: String): String {
        val salt = ByteArray(16).also(random::nextBytes)
        val saltHex = salt.toHex()
        val digestHex = sha256("$saltHex:$password")
        return "sha256\$$saltHex\$$digestHex"
    }

    fun verifyPassword(storedHash: String, candidate: String): Boolean {
        if (storedHash == candidate) return true
        val parts = storedHash.split("$")
        if (parts.size != 3 || parts[0] != "sha256") return false
        val expected = sha256("${parts[1]}:$candidate")
        return MessageDigest.isEqual(expected.toByteArray(), parts[2].toByteArray())
    }

    fun isDigitsOnly(value: String): Boolean = digitsOnly.matches(value.trim())

    fun validateBirthDate(isoDate: String): String? {
        val parts = isoDate.take(10).split("-")
        if (parts.size != 3) return "Format tanggal lahir tidak valid."
        val year = parts[0].toIntOrNull() ?: return "Format tanggal lahir tidak valid."
        val month = parts[1].toIntOrNull() ?: return "Format tanggal lahir tidak valid."
        val day = parts[2].toIntOrNull() ?: return "Format tanggal lahir tidak valid."

        val today = Calendar.getInstance()
        val dob = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (dob.after(todayStart)) return "Tanggal lahir tidak boleh di masa depan."

        var age = today.get(Calendar.YEAR) - year
        val currentMonth = today.get(Calendar.MONTH) + 1
        val currentDay = today.get(Calendar.DAY_OF_MONTH)
        if (currentMonth < month || (currentMonth == month && currentDay < day)) {
            age--
        }
        if (age < 13) return "Usia minimal pendaftaran adalah 13 tahun."
        return null
    }

    fun notificationPreview(content: String): String {
        val firstLine = content.split('\r', '\n').firstOrNull { it.isNotEmpty() } ?: content
        val match = firstSentenceRegex.find(firstLine)?.value
        val preview = (match ?: firstLine).trim()
        return if (preview.length > 255) preview.take(252) + "..." else preview
    }

    fun checkLockedOut(username: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val key = username.trim().lowercase()
        val attempt = loginAttempts[key] ?: return false
        val end = attempt.lockoutEndMs ?: return false
        if (end > nowMs) return true
        loginAttempts.remove(key)
        return false
    }

    fun recordFailedLogin(username: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val key = username.trim().lowercase()
        val nextCount = (loginAttempts[key]?.count ?: 0) + 1
        val lockoutEnd = if (nextCount >= MAX_ATTEMPTS) nowMs + LOCKOUT_MS else null
        loginAttempts[key] = Attempt(nextCount, lockoutEnd)
        return nextCount >= MAX_ATTEMPTS
    }

    fun clearFailedLogins(username: String) {
        loginAttempts.remove(username.trim().lowercase())
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
