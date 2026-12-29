package com.personalrating.android.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationUtilsTest {

    @Test
    fun validateTitle_rejectsBlankAndTooShortAndTooLong() {
        assertTrue(ValidationUtils.validateTitle("") is ValidationUtils.ValidationResult.Error)
        assertTrue(ValidationUtils.validateTitle("   ") is ValidationUtils.ValidationResult.Error)
        assertTrue(ValidationUtils.validateTitle("A") is ValidationUtils.ValidationResult.Error)
        assertTrue(
            ValidationUtils.validateTitle("A".repeat(ValidationUtils.MAX_TITLE_LENGTH + 1))
                is ValidationUtils.ValidationResult.Error,
        )
    }

    @Test
    fun validateTitle_acceptsValidBoundaries() {
        assertTrue(ValidationUtils.validateTitle("AB") is ValidationUtils.ValidationResult.Success)
        assertTrue(
            ValidationUtils.validateTitle("A".repeat(ValidationUtils.MAX_TITLE_LENGTH))
                is ValidationUtils.ValidationResult.Success,
        )
    }

    @Test
    fun validateComment_allowsEmptyAndRejectsTooLong() {
        assertTrue(ValidationUtils.validateComment("") is ValidationUtils.ValidationResult.Success)
        assertTrue(
            ValidationUtils.validateComment("X".repeat(ValidationUtils.MAX_COMMENT_LENGTH))
                is ValidationUtils.ValidationResult.Success,
        )
        assertTrue(
            ValidationUtils.validateComment("X".repeat(ValidationUtils.MAX_COMMENT_LENGTH + 1))
                is ValidationUtils.ValidationResult.Error,
        )
    }

    @Test
    fun validateLocation_rejectsBlankAndTooLong() {
        assertTrue(ValidationUtils.validateLocation("") is ValidationUtils.ValidationResult.Error)
        assertTrue(ValidationUtils.validateLocation("   ") is ValidationUtils.ValidationResult.Error)
        assertTrue(
            ValidationUtils.validateLocation("L".repeat(ValidationUtils.MAX_LOCATION_LENGTH + 1))
                is ValidationUtils.ValidationResult.Error,
        )
        assertTrue(ValidationUtils.validateLocation("Zurich") is ValidationUtils.ValidationResult.Success)
    }

    @Test
    fun isValidRating_checksInclusiveRangeOneToTen() {
        assertFalse(ValidationUtils.isValidRating(0.9f))
        assertTrue(ValidationUtils.isValidRating(1f))
        assertTrue(ValidationUtils.isValidRating(5.5f))
        assertTrue(ValidationUtils.isValidRating(10f))
        assertFalse(ValidationUtils.isValidRating(10.1f))
    }
}
