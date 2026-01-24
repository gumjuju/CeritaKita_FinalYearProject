package com.example.ceritakita.utils

import android.util.Log
import com.example.ceritakita.BuildConfig

/**
 * Secure logging utility for CeritaKita application
 *
 * Features:
 * - Debug logs only in debug builds
 * - Automatic sanitization of sensitive data
 * - URL and email redaction
 * - Message truncation for long content
 *
 * Usage:
 * ```
 * SecureLog.d("TAG", "Debug message")  // Only in debug builds
 * SecureLog.e("TAG", "Error message", exception)  // Sanitized in production
 * SecureLog.sensitive("TAG", "operation_name", success)  // Debug only
 * ```
 */
object SecureLog {
    private const val MAX_LOG_LENGTH = 100

    /**
     * Debug log - only shown in debug builds
     * Use for development and troubleshooting
     *
     * @param tag Log tag (usually class name)
     * @param message Log message
     */
    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, message)
        }
    }

    /**
     * Error log - sanitized for production
     * Always logs but removes sensitive data in production
     *
     * @param tag Log tag (usually class name)
     * @param message Error message
     * @param throwable Optional exception/throwable
     */
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            // Debug: Show full details
            Log.e(tag, message, throwable)
        } else {
            // Production: Sanitize and show minimal info
            val sanitized = sanitizeMessage(message)
            val genericError = "Error occurred: ${throwable?.javaClass?.simpleName ?: "Unknown"}"
            Log.e(tag, genericError, throwable)
        }
    }

    /**
     * Warning log - only shown in debug builds
     * Use for non-critical issues
     *
     * @param tag Log tag (usually class name)
     * @param message Warning message
     */
    fun w(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.w(tag, message)
        }
    }

    /**
     * Info log - only shown in debug builds
     * Use for informational messages
     *
     * @param tag Log tag (usually class name)
     * @param message Info message
     */
    fun i(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.i(tag, message)
        }
    }

    /**
     * Sensitive operation log - only in debug
     * Use for operations involving sensitive data
     *
     * Example: SecureLog.sensitive("Upload", "cloudinary_upload", success)
     *
     * @param tag Log tag
     * @param operation Operation name
     * @param success Whether operation succeeded
     */
    fun sensitive(tag: String, operation: String, success: Boolean) {
        if (BuildConfig.DEBUG) {
            val status = if (success) "Success" else "Failed"
            Log.d(tag, "Operation: $operation - $status")
        }
    }

    /**
     * Sanitize message by removing sensitive data
     * - Removes URLs
     * - Removes email addresses
     * - Truncates long messages
     *
     * @param message Original message
     * @return Sanitized message
     */
    private fun sanitizeMessage(message: String): String {
        var sanitized = message

        // Remove potential URLs (http, https)
        sanitized = sanitized.replace(
            Regex("https?://[^\\s]+"),
            "[URL_REDACTED]"
        )

        // Remove potential email addresses
        sanitized = sanitized.replace(
            Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"),
            "[EMAIL_REDACTED]"
        )

        // Remove potential Firebase document IDs (alphanumeric strings > 20 chars)
        sanitized = sanitized.replace(
            Regex("\\b[a-zA-Z0-9]{20,}\\b"),
            "[ID_REDACTED]"
        )

        // Truncate long messages
        if (sanitized.length > MAX_LOG_LENGTH) {
            sanitized = sanitized.take(MAX_LOG_LENGTH) + "...[TRUNCATED]"
        }

        return sanitized
    }

    /**
     * Log with data count (safe for production)
     * Example: SecureLog.count("Quiz", "questions", 10)
     *
     * @param tag Log tag
     * @param dataType Type of data being counted
     * @param count Number of items
     */
    fun count(tag: String, dataType: String, count: Int) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, "Loaded $count $dataType")
        }
    }

    /**
     * Log operation timing (safe for production)
     * Example: SecureLog.timing("ImageGen", "generation", 5000)
     *
     * @param tag Log tag
     * @param operation Operation name
     * @param durationMs Duration in milliseconds
     */
    fun timing(tag: String, operation: String, durationMs: Long) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, "$operation completed in ${durationMs}ms")
        }
    }
}