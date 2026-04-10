package com.stresssense.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.stresssense.app.R
import com.stresssense.app.ui.theme.Background
import kotlinx.coroutines.delay

/**
 * Fullscreen splash that shows your logo with a fade+scale animation
 * for ~2.5 seconds, then calls [onFinished].
 *
 * Logo file: place your logo at
 *   app/src/main/res/drawable/ic_logo.png   (or .webp / .xml)
 *
 * Make sure the file is named exactly  ic_logo  (no extension in the res ref).
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {

    // Spring-based scale: starts small, overshoots slightly, settles at 1f
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness    = Spring.StiffnessLow,
        ),
        label = "splashScale",
    )

    // Fade in over 600ms
    val alpha by animateFloatAsState(
        targetValue   = 1f,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label         = "splashAlpha",
    )

    // Auto-dismiss after 2.5 seconds
    LaunchedEffect(Unit) {
        delay(2_500L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter            = painterResource(id = R.drawable.ic_logo),
            contentDescription = "StressSense Logo",
            modifier           = Modifier
                .size(180.dp)
                .scale(scale)
                .alpha(alpha),
        )
    }
}
