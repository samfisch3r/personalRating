package com.personalrating.android.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * Reusable 1–10 discrete rating slider using the Material 3 SliderState API.
 */
@Composable
fun RatingSlider(
    rating: Float,
    onRatingChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sliderState = remember {
        SliderState(
            value = rating.coerceIn(1f, 10f),
            steps = 8,
            trackRange = 1f..10f,
        )
    }
    SideEffect {
        val clamped = rating.coerceIn(1f, 10f)
        if (sliderState.value != clamped) {
            sliderState.value = clamped
        }
    }

    Slider(
        state = sliderState,
        onValueChange = { newValue ->
            sliderState.value = newValue
            onRatingChange(newValue)
        },
        modifier = modifier.fillMaxWidth(),
    )
}
