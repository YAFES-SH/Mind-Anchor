package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * Shared spring curves so Mind Anchor moves cohesively like iOS spring physics.
 * Every animation runs strictly in the draw/graphicsLayer phase and respects
 * the device's system animation scale.
 */
object Motion {
    val slide = spring(
        dampingRatio = 1f,
        stiffness = 380f,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )
    val indicator = spring<Float>(dampingRatio = 0.82f, stiffness = 380f)
    val press = spring<Float>(dampingRatio = 0.7f, stiffness = 900f)
}

@Composable
fun Modifier.pressScale(
    source: MutableInteractionSource,
    pressed: Float = 0.97f
): Modifier {
    val isPressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) pressed else 1f,
        animationSpec = Motion.press,
        label = "press_scale"
    )
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }
