package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.SaverRank
import com.example.domain.formatPeso
import com.example.ui.PesoJarUiState
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.LocalArtImage
import com.example.ui.theme.PesoJarThemeTokens
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun WelcomeLandingScreen(
    state: PesoJarUiState.Ready,
    onEnterApp: () -> Unit,
    onSaveTodayAndEnter: () -> Unit
) {
    val extended = PesoJarThemeTokens.extended
    val haptic = LocalHapticFeedback.current
    val analytics = state.analytics
    val rank = analytics.rankInfo.current
    val isHighRank = rank == SaverRank.ELITE || rank == SaverRank.MASTER || rank == SaverRank.LEGEND
    val hasSparkle = analytics.isTodaySaved || analytics.currentStreak >= 3

    // Continuous living mascot motion: float + gentle sway + subtle breathing squash/stretch
    val infinite = rememberInfiniteTransition(label = "pip_idle")
    val floatY by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val swayDeg by infinite.animateFloat(
        initialValue = -2.6f,
        targetValue = 2.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway_deg"
    )
    val breathScaleY by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.022f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_y"
    )
    val breathScaleX by infinite.animateFloat(
        initialValue = 1.015f,
        targetValue = 0.985f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_x"
    )

    // Interactive hop & wobble on tap
    var tapCount by remember { mutableIntStateOf(0) }
    val hopOffset = remember { Animatable(0f) }
    val wobbleDeg = remember { Animatable(0f) }
    val popScale = remember { Animatable(1f) }

    LaunchedEffect(tapCount) {
        if (tapCount == 0) return@LaunchedEffect
        launch {
            hopOffset.snapTo(0f)
            hopOffset.animateTo(-44f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f))
            hopOffset.animateTo(0f, animationSpec = spring(dampingRatio = 0.45f, stiffness = 280f))
        }
        launch {
            popScale.snapTo(0.92f)
            popScale.animateTo(1.09f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 500f))
            popScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f))
        }
        launch {
            wobbleDeg.animateTo(if (tapCount % 2 == 0) 9f else -9f, tween(90))
            wobbleDeg.animateTo(if (tapCount % 2 == 0) -6f else 6f, tween(110))
            wobbleDeg.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 300f))
        }
    }

    val timeGreeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 4..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val cheers = remember(analytics) {
        val list = mutableListOf<String>()
        if (analytics.isTodaySaved) {
            list.add("Today is safely tucked away. Great job!")
        } else {
            list.add("Ready for Day ${analytics.todayDayOfYear} — ${formatPeso(analytics.todayTargetAmount)} today")
        }
        if (analytics.currentStreak > 0) {
            list.add("${analytics.currentStreak}-day streak going strong!")
        } else {
            list.add("One tiny deposit starts a brand-new streak.")
        }
        if (analytics.catchUpPlan.missedDays.isNotEmpty()) {
            list.add("Missed a day? Freeze it or catch up anytime.")
        }
        list.add("Growing together toward ${formatPeso(analytics.targetTotal)}.")
        list
    }

    val shadowScale = (1f - ((-hopOffset.value - floatY).coerceAtLeast(0f) / 150f)).coerceIn(0.62f, 1.08f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        // Soft ambient top glow (completely edge-free, no hard circle border)
        val glowColor = if (hasSparkle) {
            extended.goldAccent.copy(alpha = 0.10f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.40f),
                    radius = size.minDimension * 0.72f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal Clean Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PesoJar",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = (-0.3).sp
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isHighRank) extended.goldContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isHighRank) Icons.Rounded.WorkspacePremium else Icons.Rounded.MilitaryTech,
                            contentDescription = null,
                            tint = if (isHighRank) extended.goldAccent else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = rank.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isHighRank) extended.goldAccent else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Centerpiece: Transparent animated Pip floating freely over a soft dynamic shadow
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 230.dp, height = 270.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tapCount++
                        }
                        .testTag("mascot_character")
                ) {
                    // Ground shadow reacting to Pip's float & hop height
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                            .size(width = 128.dp, height = 22.dp)
                            .graphicsLayer {
                                scaleX = shadowScale
                                scaleY = shadowScale
                                alpha = (0.20f * shadowScale).coerceIn(0.08f, 0.22f)
                            }
                    ) {
                        drawOval(
                            color = Color(0xFF064E3B),
                            size = Size(size.width, size.height)
                        )
                    }

                    // Evolving sparkle icon for streaks / today saved
                    if (hasSparkle) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = extended.goldAccent,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 24.dp, end = 20.dp)
                                .size(24.dp)
                                .graphicsLayer {
                                    translationY = -floatY * 0.6f
                                    rotationZ = swayDeg * 2.5f
                                }
                        )
                    }

                    // Pure transparent cutout Pip with multi-axis living animation — NO circle/box bg!
                    LocalArtImage(
                        resId = R.drawable.img_pesojar_mascot,
                        contentDescription = "Pip the PesoJar mascot waving hello. Tap to animate.",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 18.dp)
                            .graphicsLayer {
                                translationY = floatY + hopOffset.value
                                rotationZ = swayDeg + wobbleDeg.value
                                scaleX = breathScaleX * popScale.value
                                scaleY = breathScaleY * popScale.value
                            }
                    )

                    // High-rank golden crown badge above Pip for Elite / Grand Master / Legend
                    if (isHighRank) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extended.goldAccent,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .graphicsLayer {
                                    translationY = (floatY + hopOffset.value) * 0.9f
                                }
                        ) {
                            Text(
                                text = rank.title.uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = timeGreeting,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                AnimatedContent(
                    targetState = cheers[tapCount % cheers.size],
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                    label = "pip_cheer"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "${formatPeso(analytics.savedTotal)} saved  ·  ${analytics.currentStreak}d streak  ·  ${analytics.freezeStatus.availableTokens} freeze",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Clean Bottom Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!analytics.isTodaySaved && state.activeJar.year == state.today.year && analytics.todayTargetAmount > 0.0) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSaveTodayAndEnter()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("welcome_save_today_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Save ${formatPeso(analytics.todayTargetAmount)} & Enter",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    TextButton(
                        onClick = onEnterApp,
                        modifier = Modifier.testTag("welcome_enter_button")
                    ) {
                        Text(
                            text = "Open Calendar",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Button(
                        onClick = onEnterApp,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("welcome_enter_button")
                    ) {
                        Text(
                            text = "Open PesoJar",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Sparkle burst when tapping Pip!
        ConfettiOverlay(burstKey = tapCount)
    }
}
