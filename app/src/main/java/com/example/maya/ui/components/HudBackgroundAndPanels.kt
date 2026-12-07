package com.example.maya.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.maya.model.OrbState
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.CyanBorder
import com.example.ui.theme.CyanSubtle
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.NeuralEmerald
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.VoidBlack

@Composable
fun CyberHudBackground(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // Atmospheric radial cyber lighting
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.09f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.22f),
                radius = size.minDimension * 0.65f
            ),
            radius = size.minDimension * 0.65f,
            center = Offset(size.width * 0.5f, size.height * 0.22f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CobaltBlue.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.85f),
                radius = size.minDimension * 0.6f
            ),
            radius = size.minDimension * 0.6f,
            center = Offset(size.width * 0.85f, size.height * 0.85f)
        )

        // Subtle tactical grid
        val step = 30.dp.toPx()
        val gridColor = ElectricCyan.copy(alpha = 0.045f)
        var x = 0f
        while (x <= size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += step
        }
    }
}

@Composable
fun HudGlassPanel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(PanelGlass)
            .border(1.dp, CyanBorder, shape)
            .drawBehind {
                val len = 14.dp.toPx()
                val stroke = 2.dp.toPx()
                val accent = ElectricCyan.copy(alpha = 0.85f)
                // Top-left HUD bracket
                drawLine(accent, Offset(0f, 0f), Offset(len, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(accent, Offset(0f, 0f), Offset(0f, len), strokeWidth = stroke, cap = StrokeCap.Round)
                // Bottom-right HUD bracket
                drawLine(accent, Offset(size.width, size.height), Offset(size.width - len, size.height), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(accent, Offset(size.width, size.height), Offset(size.width, size.height - len), strokeWidth = stroke, cap = StrokeCap.Round)
            },
        content = content
    )
}

@Composable
fun MayaTopHeader(
    displayTitle: String,
    orbState: OrbState,
    isOverlayActive: Boolean,
    isWebHudMode: Boolean,
    onToggleOverlay: () -> Unit,
    onToggleWebHud: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (statusLabel, statusColor, statusBg) = when (orbState) {
        OrbState.STANDBY -> Triple("OFFLINE READY", NeuralEmerald, EmeraldDim)
        OrbState.LISTENING -> Triple("LISTENING", AmberPulse, AmberDim)
        OrbState.PROCESSING -> Triple("PROCESSING", ElectricCyan, CyanSubtle)
        OrbState.SPEAKING -> Triple("SPEAKING", ElectricCyan, CyanSubtle)
    }

    HudGlassPanel(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(ElectricCyan.copy(alpha = 0.25f), CobaltBlue.copy(alpha = 0.16f))
                            )
                        )
                        .border(1.dp, CyanBorder, RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = HudTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("assistant_title_text")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(statusBg)
                            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Floating Overlay Circle Toggle
                IconButton(
                    onClick = onToggleOverlay,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_overlay_button")
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isOverlayActive) EmeraldDim else CyanSubtle)
                        .border(
                            1.dp,
                            if (isOverlayActive) NeuralEmerald else CyanBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BubbleChart,
                        contentDescription = stringResource(R.string.cd_overlay_button),
                        tint = if (isOverlayActive) NeuralEmerald else ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Switch Native HUD <-> Interactive Web HUD Preview
                IconButton(
                    onClick = onToggleWebHud,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_web_hud_button")
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isWebHudMode) CobaltBlue.copy(alpha = 0.35f) else CyanSubtle)
                        .border(1.dp, CyanBorder, RoundedCornerShape(10.dp))
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isWebHudMode) Icons.Default.PhoneAndroid else Icons.Default.Language,
                        contentDescription = stringResource(R.string.cd_web_hud_button),
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Settings Button
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_settings_button")
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyanSubtle)
                        .border(1.dp, CyanBorder, RoundedCornerShape(10.dp))
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_settings_button),
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
