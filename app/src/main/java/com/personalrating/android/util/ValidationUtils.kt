package com.personalrating.android.util

object ValidationUtils {
    const val MAX_TITLE_LENGTH = 100
    const val MAX_COMMENT_LENGTH = 500
    const val MAX_LOCATION_LENGTH = 200
    const val MIN_TITLE_LENGTH = 2

    fun validateTitle(title: String): ValidationResult {
        return when {
            title.isBlank() -> ValidationResult.Error("Title cannot be empty")
            title.length < MIN_TITLE_LENGTH -> ValidationResult.Error("Title must be at least $MIN_TITLE_LENGTH characters")
            title.length > MAX_TITLE_LENGTH -> ValidationResult.Error("Title must be less than $MAX_TITLE_LENGTH characters")
            else -> ValidationResult.Success
        }
    }

    fun validateComment(comment: String): ValidationResult {
        return when {
            comment.length > MAX_COMMENT_LENGTH -> ValidationResult.Error("Comment must be less than $MAX_COMMENT_LENGTH characters")
            else -> ValidationResult.Success
        }
    }

    fun validateLocation(location: String): ValidationResult {
        return when {
            location.isBlank() -> ValidationResult.Error("Location cannot be empty")
            location.length > MAX_LOCATION_LENGTH -> ValidationResult.Error("Location must be less than $MAX_LOCATION_LENGTH characters")
            else -> ValidationResult.Success
        }
    }

    fun isValidRating(rating: Float): Boolean {
        return rating in 1f..10f
    }

    sealed class ValidationResult {
        object Success : ValidationResult()
        data class Error(val message: String) : ValidationResult()
    }
}
