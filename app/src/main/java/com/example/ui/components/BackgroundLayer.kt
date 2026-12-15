package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.data.model.AppAppearanceSettings
import com.example.data.model.ThemeMode
import kotlinx.coroutines.delay

@Composable
fun MiqatBackgroundContainer(
    appearance: AppAppearanceSettings,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (appearance.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val baseBg = MaterialTheme.colorScheme.background
    val primaryTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.14f else 0.08f)
    val secondaryTint = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.10f else 0.06f)

    val galleryPhotos = AdhanVisualCatalog.modernMosquePhotos
    var slideshowIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(appearance.backgroundPreset.isSlideshow) {
        if (appearance.backgroundPreset.isSlideshow && galleryPhotos.isNotEmpty()) {
            while (true) {
                delay(16_000L)
                slideshowIndex = (slideshowIndex + 1) % galleryPhotos.size
            }
        }
    }

    val activeDrawableId = if (appearance.backgroundPreset.isSlideshow && galleryPhotos.isNotEmpty()) {
        galleryPhotos[slideshowIndex % galleryPhotos.size].drawableResId
    } else {
        appearance.backgroundPreset.drawableResId
    }

    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        if (activeDrawableId != null) {
            Crossfade(
                targetState = activeDrawableId,
                animationSpec = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                label = "main_mosque_bg_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = appearance.backgroundPreset.arabicName,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("main_background_image"),
                    contentScale = ContentScale.Crop
                )
            }
            // Adaptive scrim ensures high contrast readability in both Dark and Light modes
            val scrimAlpha = if (isDark) {
                appearance.backgroundDimOpacity.coerceIn(0.40f, 0.92f)
            } else {
                (appearance.backgroundDimOpacity + 0.12f).coerceIn(0.52f, 0.94f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                baseBg.copy(alpha = scrimAlpha * 0.90f),
                                baseBg.copy(alpha = scrimAlpha),
                                baseBg.copy(alpha = (scrimAlpha + 0.08f).coerceAtMost(0.95f))
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                primaryTint,
                                baseBg,
                                secondaryTint
                            )
                        )
                    )
            )
        }

        content()
    }
}

