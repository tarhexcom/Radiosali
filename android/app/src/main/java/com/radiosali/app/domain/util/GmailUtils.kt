package com.radiosali.app.domain.util

import java.util.Locale

/**
 * Gmail / Google account validation helpers synchronized verbatim with
 * firebase-blueprint.json, firestore.rules, and web src/utils/gmail.ts.
 */
object GmailUtils {
    const val UID_MAX_LENGTH = 128
    val UID_PATTERN = Regex("^[a-zA-Z0-9_\\-]+$")

    const val EMAIL_MIN_LENGTH = 3
    const val EMAIL_MAX_LENGTH = 254
    val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    const val DISPLAY_NAME_MAX_LENGTH = 100
    const val PHOTO_URL_MAX_LENGTH = 500

    private val GMAIL_DOMAIN_PATTERN = Regex("^[^\\s@]+@(gmail|googlemail)\\.com$", RegexOption.IGNORE_CASE)

    fun normalizeEmail(email: String?): String =
        email?.trim()?.lowercase(Locale.ROOT).orEmpty()

    fun isValidEmail(email: String?): Boolean {
        val clean = normalizeEmail(email)
        return clean.length in EMAIL_MIN_LENGTH..EMAIL_MAX_LENGTH && EMAIL_PATTERN.matches(clean)
    }

    fun isGmailAddress(email: String?): Boolean {
        val clean = normalizeEmail(email)
        return isValidEmail(clean) && GMAIL_DOMAIN_PATTERN.matches(clean)
    }

    fun isValidUid(uid: String?): Boolean {
        val clean = uid?.trim().orEmpty()
        return clean.length in 1..UID_MAX_LENGTH && UID_PATTERN.matches(clean)
    }

    fun sanitizeDisplayName(name: String?, fallbackEmail: String? = null): String {
        val raw = name?.trim().orEmpty()
        if (raw.isNotEmpty()) return raw.take(DISPLAY_NAME_MAX_LENGTH)
        val cleanEmail = normalizeEmail(fallbackEmail)
        if ('@' in cleanEmail) {
            return cleanEmail.substringBefore('@').take(DISPLAY_NAME_MAX_LENGTH)
        }
        return "کاربر رادیوسالی"
    }

    fun sanitizePhotoUrl(url: String?): String {
        val clean = url?.trim().orEmpty()
        if (clean.isEmpty() || clean.length > PHOTO_URL_MAX_LENGTH) return ""
        return if (clean.startsWith("https://")) clean else ""
    }
}
