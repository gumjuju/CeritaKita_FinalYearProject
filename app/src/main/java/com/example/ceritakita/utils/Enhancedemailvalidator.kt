package com.example.ceritakita.utils

import android.util.Patterns

object EnhancedEmailValidator {

    /**
     * WHITELIST: Only these email domains are allowed
     * Everything else is BLOCKED with error message
     */
    private val ALLOWED_DOMAINS = setOf(
        "gmail.com",
        "yahoo.com",
        "hotmail.com",
        "outlook.com",
        "live.com",
        "icloud.com"
    )

    /**
     * Validates email - SIMPLE VERSION
     * Returns Success or Error (NO suggestion dialogs)
     */
    fun validateEmail(email: String): EmailValidationResult {
        val trimmedEmail = email.trim().lowercase()

        // Step 1: Empty check
        if (trimmedEmail.isBlank()) {
            return EmailValidationResult.Error("Email cannot be empty")
        }

        // Step 2: Format check
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            return EmailValidationResult.Error("Please enter a valid email address")
        }

        // Step 3: Extract domain
        val domain = trimmedEmail.substringAfter("@", "")

        if (domain.isBlank()) {
            return EmailValidationResult.Error("Email must have a domain (e.g., @gmail.com)")
        }

        // Step 4: Check whitelist
        if (domain !in ALLOWED_DOMAINS) {
            return EmailValidationResult.Error(
                "Please use Gmail, Yahoo, Hotmail, Outlook, or iCloud"
            )
        }

        // Valid email
        return EmailValidationResult.Success
    }

    /**
     * Quick check: is domain allowed?
     */
    fun isAllowedDomain(email: String): Boolean {
        val domain = email.trim().lowercase().substringAfter("@", "")
        return domain in ALLOWED_DOMAINS
    }
}

/**
 * SIMPLIFIED: Only Success or Error
 */
sealed class EmailValidationResult {
    object Success : EmailValidationResult()
    data class Error(val message: String) : EmailValidationResult()
}