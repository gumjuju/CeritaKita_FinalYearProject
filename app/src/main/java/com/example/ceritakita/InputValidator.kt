package com.example.ceritakita.utils

/**
 * Input validation utilities for CeritaKita
 * Prevents content injection, DoS attacks, and ensures data quality
 */
object InputValidator {

    // Character limits
    const val TITLE_MAX_LENGTH = 100
    const val DESCRIPTION_MAX_LENGTH = 500
    const val NARRATION_MAX_LENGTH = 10000
    const val TAG_MAX_LENGTH = 20
    const val TAG_MAX_COUNT = 10
    const val NAME_MAX_LENGTH = 50
    const val NAME_MIN_LENGTH = 2

    /**
     * Validate story title
     */
    fun validateTitle(title: String): ValidationResult {
        return when {
            title.isBlank() -> ValidationResult.Error("Title cannot be empty")
            title.length > TITLE_MAX_LENGTH -> ValidationResult.Error("Title too long (max $TITLE_MAX_LENGTH characters)")
            title.contains(Regex("<[^>]+>")) -> ValidationResult.Error("Title contains invalid HTML tags")
            title.contains(Regex("['\";]")) -> ValidationResult.Error("Title contains invalid characters")
            title.length < 3 -> ValidationResult.Error("Title too short (min 3 characters)")
            else -> ValidationResult.Success
        }
    }

    /**
     * Validate story description
     */
    fun validateDescription(description: String): ValidationResult {
        return when {
            description.isBlank() -> ValidationResult.Error("Description cannot be empty")
            description.length > DESCRIPTION_MAX_LENGTH -> ValidationResult.Error("Description too long (max $DESCRIPTION_MAX_LENGTH characters)")
            description.contains(Regex("<script[^>]*>", RegexOption.IGNORE_CASE)) -> ValidationResult.Error("Description contains unsafe content")
            description.length < 10 -> ValidationResult.Error("Description too short (min 10 characters)")
            else -> ValidationResult.Success
        }
    }

    /**
     * Validate story narration
     */
    fun validateNarration(narration: String): ValidationResult {
        return when {
            narration.isBlank() -> ValidationResult.Error("Story cannot be empty")
            narration.length > NARRATION_MAX_LENGTH -> ValidationResult.Error("Story too long (max $NARRATION_MAX_LENGTH characters)")
            narration.length < 50 -> ValidationResult.Error("Story too short (min 50 characters)")
            else -> ValidationResult.Success
        }
    }

    /**
     * Validate tags (comma-separated)
     */
    fun validateTags(tagsString: String): ValidationResult {
        if (tagsString.isBlank()) {
            return ValidationResult.Error("At least one tag is required")
        }

        val tags = tagsString.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        return when {
            tags.isEmpty() -> ValidationResult.Error("At least one valid tag is required")
            tags.size > TAG_MAX_COUNT -> ValidationResult.Error("Too many tags (max $TAG_MAX_COUNT)")
            tags.any { it.length > TAG_MAX_LENGTH } -> ValidationResult.Error("Tag too long (max $TAG_MAX_LENGTH characters each)")
            tags.any { it.contains(Regex("[^a-zA-Z0-9\\s-]")) } -> ValidationResult.Error("Tags can only contain letters, numbers, spaces, and hyphens")
            else -> ValidationResult.Success
        }
    }

    /**
     * Validate profile name
     */
    fun validateName(name: String): ValidationResult {
        return when {
            name.isBlank() -> ValidationResult.Error("Name cannot be empty")
            name.length < NAME_MIN_LENGTH -> ValidationResult.Error("Name too short (min $NAME_MIN_LENGTH characters)")
            name.length > NAME_MAX_LENGTH -> ValidationResult.Error("Name too long (max $NAME_MAX_LENGTH characters)")
            name.contains(Regex("[0-9]")) -> ValidationResult.Error("Name cannot contain numbers")
            name.contains(Regex("[^a-zA-Z\\s]")) -> ValidationResult.Error("Name can only contain letters and spaces")
            else -> ValidationResult.Success
        }
    }

    /**
     * Sanitize input to prevent injection attacks
     */
    fun sanitizeInput(input: String): String {
        return input
            .replace(Regex("<[^>]+>"), "") // Remove HTML tags
            .replace(Regex("['\";]"), "") // Remove SQL special chars
            .trim()
    }

    /**
     * Validate all story fields at once
     */
    fun validateStorySubmission(
        title: String,
        description: String,
        narration: String,
        tags: String
    ): ValidationResult {
        validateTitle(title).let { if (it is ValidationResult.Error) return it }
        validateDescription(description).let { if (it is ValidationResult.Error) return it }
        validateNarration(narration).let { if (it is ValidationResult.Error) return it }
        validateTags(tags).let { if (it is ValidationResult.Error) return it }

        return ValidationResult.Success
    }

    /**
     * Get remaining characters for display
     */
    fun getRemainingChars(current: String, max: Int): Int {
        return (max - current.length).coerceAtLeast(0)
    }

    /**
     * Check if input is approaching limit (>80%)
     */
    fun isApproachingLimit(current: String, max: Int): Boolean {
        return current.length > (max * 0.8)
    }

    /**
     * Check if input exceeds limit
     */
    fun exceedsLimit(current: String, max: Int): Boolean {
        return current.length > max
    }
}

/**
 * Validation result sealed class
 */
sealed class ValidationResult {
    object Success : ValidationResult()
    data class Error(val message: String) : ValidationResult()

    val isSuccess: Boolean
        get() = this is Success

    val errorMessage: String?
        get() = (this as? Error)?.message
}