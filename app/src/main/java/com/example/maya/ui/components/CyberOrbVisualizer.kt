package com.example.maya.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.maya.model.AvatarDisplayMode
import com.example.maya.model.OrbState
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.VoidBlack
import java.io.File
import kotlin.math.sin

@Composable
fun CyberOrbVisualizer(
    orbState: OrbState,
    avatarMode: AvatarDisplayMode,
    avatarPath: String?,
    micAmplitude: Float,
    wakeWord: String,
    liveTranscript: String,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "orb_transition")

    val outerRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.PROCESSING -> 3200
                    OrbState.LISTENING, OrbState.SPEAKING -> 6200
                    OrbState.STANDBY -> 19000
                },
                easing = LinearEasing
            )
        ),
        label = "outer_rot"
    )

    val midRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (orbState) {
                    OrbState.PROCESSING -> 1300
                    OrbState.LISTENING, OrbState.SPEAKING -> 2800
                    OrbState.STANDBY -> 9200
                },
                easing = LinearEasing
            )
        ),
        label = "mid_rot"
    )

    val crimsonPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING) 850 else 1700,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crimson_pulse"
    )

    val rippleExpand by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_expand"
    )

    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    val isActiveVoice = orbState == OrbState.LISTENING || orbState == OrbState.SPEAKING
    val isDarkCoreMode = avatarMode == AvatarDisplayMode.DARK_CORE_ONLY

    // Synchronized crimson-red glow when listening/speaking or displaying Maya avatar; crimson-cyan energy in Dark Core mode
    val primaryAccent = when {
        isActiveVoice -> CrimsonGlow
        isDarkCoreMode -> ElectricCyan
        orbState == OrbState.PROCESSING -> CrimsonGlow
        else -> CrimsonGlow
    }
    val secondaryAccent = when {
        isDarkCoreMode -> CrimsonGlow
        isActiveVoice -> ElectricCyan
        else -> ElectricCyan
    }

    val hasValidCustomPhoto = remember(avatarPath) {
        !avatarPath.isNullOrBlank() && File(avatarPath).exists()
    }
    val orbCd = stringResource(R.string.cd_orb_core)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(196.dp)
                .clip(CircleShape)
                .semantics { contentDescription = orbCd }
                .testTag("maya_center_orb")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, color = CrimsonGlow),
                    onClick = onOrbClick
                )
        ) {
            // Animated Multi-Ring Cyber-Neural Canvas with Synchronized Crimson-Red Pulse
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxR = size.minDimension / 2f
                val voiceBoost = if (orbState == OrbState.LISTENING) micAmplitude * 12f else 0f

                // Outer Atmospheric Crimson/Cyan Aura
                val auraAlpha = if (isActiveVoice) {
                    0.34f + crimsonPulse * 0.24f
                } else {
                    0.20f + crimsonPulse * 0.10f
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = auraAlpha),
                            CrimsonDeep.copy(alpha = if (isActiveVoice) 0.24f else 0.12f),
                            secondaryAccent.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR
                    ),
                    radius = maxR
                )

                // Synchronized Expanding Crimson-Red Glowing Pulse Rings when Listening or Speaking
                if (isActiveVoice) {
                    val pulseR1 = maxR * (0.68f + rippleExpand * 0.30f)
                    drawCircle(
                        color = CrimsonGlow.copy(alpha = (1f - rippleExpand) * 0.85f),
                        radius = pulseR1,
                        center = center,
                        style = Stroke(width = (3.2f + voiceBoost * 0.12f).dp.toPx())
                    )
                    val secondaryWave = (rippleExpand + 0.5f) % 1f
                    val pulseR2 = maxR * (0.68f + secondaryWave * 0.30f)
                    drawCircle(
                        color = CrimsonGlow.copy(alpha = (1f - secondaryWave) * 0.55f),
                        radius = pulseR2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Dashed Outer Orbital Ring
                rotate(degrees = outerRotation, pivot = center) {
                    val dashR = maxR * 0.91f
                    drawCircle(
                        color = if (isActiveVoice) CrimsonGlow.copy(alpha = 0.80f) else primaryAccent.copy(alpha = 0.55f),
                        radius = dashR,
                        center = center,
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )
                }

                // Counter-Rotating Dual Crimson-Cyan Energy Arc Ring
                rotate(degrees = midRotation, pivot = center) {
                    val arcR = maxR * 0.81f + voiceBoost * 0.2f
                    val arcTopLeft = Offset(center.x - arcR, center.y - arcR)
                    val arcSize = Size(arcR * 2f, arcR * 2f)
                    drawArc(
                        color = CrimsonGlow,
                        startAngle = 0f,
                        sweepAngle = 125f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = secondaryAccent,
                        startAngle = 180f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Inner Crimson Radar Sweep
                rotate(degrees = outerRotation * 1.8f, pivot = center) {
                    val radarR = maxR * 0.72f
                    val radarTopLeft = Offset(center.x - radarR, center.y - radarR)
                    val radarSize = Size(radarR * 2f, radarR * 2f)
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to primaryAccent.copy(alpha = if (isActiveVoice) 0.45f else 0.26f),
                            0.24f to Color.Transparent,
                            1.0f to Color.Transparent,
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = true,
                        topLeft = radarTopLeft,
                        size = radarSize
                    )
                }
            }

            // Center Circular Avatar / Dark Crimson-Cyan Energy Core
            val borderColor = if (isActiveVoice) {
                CrimsonGlow.copy(alpha = 0.80f + crimsonPulse * 0.20f)
            } else if (isDarkCoreMode) {
                ElectricCyan.copy(alpha = 0.85f)
            } else {
                CrimsonGlow.copy(alpha = 0.88f)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(134.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isDarkCoreMode) CrimsonGlow.copy(alpha = 0.28f) else CrimsonDeep.copy(alpha = 0.45f),
                                if (isDarkCoreMode) ElectricCyan.copy(alpha = 0.16f) else VoidBlack,
                                VoidBlack
                            )
                        )
                    )
                    .border(
                        width = if (isActiveVoice) 3.dp else 2.2.dp,
                        color = borderColor,
                        shape = CircleShape
                    )
            ) {
                when (avatarMode) {
                    AvatarDisplayMode.DARK_CORE_ONLY -> {
                        // Pure Dark Crimson-Cyan Glowing Cyber Energy Core
                        if (isActiveVoice) {
                            OrbWaveformBars(
                                accent = CrimsonGlow,
                                secondary = ElectricCyan,
                                phase = wavePhase,
                                amplitudeBoost = if (orbState == OrbState.LISTENING) micAmplitude else 0.82f
                            )
                        } else {
                            val coreScale = 0.90f + crimsonPulse * 0.16f
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size((62 * coreScale).dp)
                                    .clip(CircleShape)
                                    .border(2.2.dp, ElectricCyan, CircleShape)
                                    .background(CrimsonGlow.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size((34 * coreScale).dp)
                                        .clip(CircleShape)
                                        .border(2.dp, CrimsonGlow, CircleShape)
                                        .background(ElectricCyan.copy(alpha = 0.18f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size((12 * coreScale).dp)
                                            .clip(CircleShape)
                                            .background(CrimsonGlow)
                                    )
                                }
                            }
                        }
                    }

                    AvatarDisplayMode.CUSTOM_PHOTO -> {
                        if (hasValidCustomPhoto && avatarPath != null) {
                            AsyncImage(
                                model = File(avatarPath),
                                contentDescription = stringResource(R.string.cd_avatar_image),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.maya_default_avatar),
                                contentDescription = stringResource(R.string.cd_avatar_image),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (isActiveVoice) {
                            ActiveAvatarPulseOverlay(
                                wavePhase = wavePhase,
                                amplitudeBoost = if (orbState == OrbState.LISTENING) micAmplitude else 0.78f
                            )
                        }
                    }

                    AvatarDisplayMode.DEFAULT_MAYA -> {
                        // Default Attached Crimson-Black Hooded "माया" Cyber-Avatar
                        Image(
                            painter = painterResource(id = R.drawable.maya_default_avatar),
                            contentDescription = stringResource(R.string.cd_avatar_image),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("maya_default_avatar_image")
                        )
                        if (isActiveVoice) {
                            ActiveAvatarPulseOverlay(
                                wavePhase = wavePhase,
                                amplitudeBoost = if (orbState == OrbState.LISTENING) micAmplitude else 0.78f
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val stateCaption = when {
            liveTranscript.isNotBlank() -> "“$liveTranscript”"
            orbState == OrbState.LISTENING -> "सुन रही हूँ... बोलिए"
            orbState == OrbState.PROCESSING -> "NEURAL ROUTER PROCESSING…"
            orbState == OrbState.SPEAKING -> "SPEAKING • NATURAL HINDI VOICE"
            else -> "TAP ORB OR SAY \"$wakeWord\""
        }

        Text(
            text = stateCaption,
            style = MaterialTheme.typography.labelMedium,
            color = if (isActiveVoice) CrimsonGlow else ElectricCyan,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ActiveAvatarPulseOverlay(
    wavePhase: Float,
    amplitudeBoost: Float
) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.55f to Color.Transparent,
                    1.0f to CrimsonDeep.copy(alpha = 0.62f)
                )
            )
    ) {
        Box(modifier = Modifier.height(42.dp), contentAlignment = Alignment.Center) {
            OrbWaveformBars(
                accent = CrimsonGlow,
                secondary = ElectricCyan,
                phase = wavePhase,
                amplitudeBoost = amplitudeBoost
            )
        }
    }
}

@Composable
private fun OrbWaveformBars(
    accent: Color,
    secondary: Color,
    phase: Float,
    amplitudeBoost: Float
) {
    val offsets = listOf(0.0f, 1.1f, 2.2f, 3.3f, 4.4f)
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        offsets.forEachIndexed { idx, offset ->
            val wave = (sin(phase + offset) + 1f) / 2f
            val centerWeight = if (idx == 2) 1.25f else if (idx == 1 || idx == 3) 1.05f else 0.85f
            val barHeight = (8f + (22f * wave * (0.45f + amplitudeBoost * 0.75f) * centerWeight))
                .coerceIn(7f, 34f)
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(barHeight.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (idx % 2 == 0) accent else secondary)
            )
        }
    }
}
