package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.local.RobotColorTheme
import com.example.data.local.RobotHat
import com.example.data.local.RobotOutfit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class RobotAction {
    IDLE, WALKING, DANCING, SLEEPING, LAUGHING, THINKING, LISTENING, TALKING
}

@Composable
fun MishmishRobot(
    modifier: Modifier = Modifier,
    action: RobotAction = RobotAction.IDLE,
    colorTheme: RobotColorTheme = RobotColorTheme.CYBER_NAVY,
    hat: RobotHat = RobotHat.ANTENNA_ORB,
    outfit: RobotOutfit = RobotOutfit.CORE,
    glasses: Boolean = false,
    speechAmplitude: Float = 0f,
    batterySaver: Boolean = false,
    onTap: (() -> Unit)? = null,
) {
    val infinite = rememberInfiniteTransition(label = "mishmish_anim")
    val animDuration = if (batterySaver) 2800 else 1400
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = animDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val fastPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (batterySaver) 1200 else 520, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fastPhase",
    )
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "blink",
    )

    val bodyColor = Color(colorTheme.hexBody)
    val glowColor = Color(colorTheme.hexGlow)
    val isBlinking = blinkCycle > 0.94f && action != RobotAction.SLEEPING && action != RobotAction.LAUGHING

    val clickMod = if (onTap != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onTap,
        )
    } else Modifier

    Box(
        modifier = modifier
            .semantics { contentDescription = "Mishmish robot companion" }
            .then(clickMod)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val unit = minOf(w, h) / 100f

            val bob = when (action) {
                RobotAction.DANCING -> sin(fastPhase * 2f) * unit * 3.8f
                RobotAction.WALKING -> abs(sin(fastPhase)) * -unit * 3.2f
                RobotAction.LAUGHING -> abs(sin(fastPhase * 2.2f)) * -unit * 2.8f
                RobotAction.SLEEPING -> sin(phase) * unit * 0.9f
                else -> sin(phase) * unit * (if (batterySaver) 1.0f else 2.0f)
            }
            val tilt = when (action) {
                RobotAction.DANCING -> sin(fastPhase) * 9f
                RobotAction.WALKING -> sin(fastPhase) * 4.5f
                RobotAction.THINKING -> -6f + sin(phase) * 2f
                RobotAction.LISTENING -> 5f + sin(phase) * 1.5f
                RobotAction.LAUGHING -> sin(fastPhase * 2f) * 3f
                else -> sin(phase * 0.5f) * 1.4f
            }

            // Ambient floor hologram glow & shadow
            val shadowScale = 1f - (bob / (unit * 14f)) * 0.14f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(cx, h * 0.89f),
                    radius = unit * 34f * shadowScale,
                ),
                topLeft = Offset(cx - unit * 30f * shadowScale, h * 0.82f),
                size = Size(unit * 60f * shadowScale, unit * 14f * shadowScale),
            )

            // Listening / Talking aura rings
            if (action == RobotAction.LISTENING || action == RobotAction.TALKING) {
                val ringPulse = (sin(fastPhase) * 0.5f + 0.5f)
                val ringAlpha = 0.22f + ringPulse * 0.28f
                drawCircle(
                    color = (if (action == RobotAction.LISTENING) Color(0xFFA855F7) else glowColor)
                        .copy(alpha = ringAlpha),
                    radius = unit * (36f + ringPulse * 8f),
                    center = Offset(cx, h * 0.44f + bob),
                    style = Stroke(width = unit * 1.2f),
                )
            }

            rotate(degrees = tilt, pivot = Offset(cx, h * 0.58f + bob)) {
                val bodyTop = h * 0.56f + bob
                val bodyW = unit * 36f
                val bodyH = unit * 25f

                // Hero Cape behind torso
                if (outfit == RobotOutfit.CAPE) {
                    val capeWave = sin(fastPhase) * unit * 2.5f
                    val capePath = Path().apply {
                        moveTo(cx - bodyW * 0.52f, bodyTop + unit * 2f)
                        lineTo(cx + bodyW * 0.52f, bodyTop + unit * 2f)
                        quadraticTo(
                            cx + bodyW * 0.82f, bodyTop + bodyH * 0.85f,
                            cx + bodyW * 0.72f + capeWave, bodyTop + bodyH * 1.15f,
                        )
                        lineTo(cx - bodyW * 0.72f + capeWave, bodyTop + bodyH * 1.15f)
                        quadraticTo(
                            cx - bodyW * 0.82f, bodyTop + bodyH * 0.85f,
                            cx - bodyW * 0.52f, bodyTop + unit * 2f,
                        )
                        close()
                    }
                    drawPath(
                        capePath,
                        brush = Brush.verticalGradient(listOf(Color(0xFFA855F7), Color(0xFF4C1D95))),
                    )
                }

                // Floating articulated arms
                val armSwingL = when (action) {
                    RobotAction.DANCING -> sin(fastPhase * 2f) * unit * 9f
                    RobotAction.WALKING -> sin(fastPhase) * unit * 6f
                    RobotAction.LAUGHING -> -unit * 5f + sin(fastPhase * 3f) * unit * 2f
                    else -> sin(phase + 0.6f) * unit * 2f
                }
                val armSwingR = when (action) {
                    RobotAction.DANCING -> -sin(fastPhase * 2f) * unit * 9f
                    RobotAction.WALKING -> -sin(fastPhase) * unit * 6f
                    RobotAction.LAUGHING -> -unit * 5f - sin(fastPhase * 3f) * unit * 2f
                    else -> -sin(phase + 0.6f) * unit * 2f
                }
                drawArm(Offset(cx - bodyW * 0.68f, bodyTop + unit * 9f + armSwingL), unit, bodyColor, glowColor)
                drawArm(Offset(cx + bodyW * 0.68f, bodyTop + unit * 9f + armSwingR), unit, bodyColor, glowColor)

                // Floating little feet
                val footL = if (action == RobotAction.WALKING) sin(fastPhase) * unit * 3.2f else 0f
                val footR = if (action == RobotAction.WALKING) -sin(fastPhase) * unit * 3.2f else 0f
                drawRoundRect(
                    color = bodyColor.copy(alpha = 0.9f),
                    topLeft = Offset(cx - unit * 11.5f, bodyTop + bodyH + unit * 1.4f + footL),
                    size = Size(unit * 8.5f, unit * 5.2f),
                    cornerRadius = CornerRadius(unit * 3f, unit * 3f),
                )
                drawRoundRect(
                    color = bodyColor.copy(alpha = 0.9f),
                    topLeft = Offset(cx + unit * 3.0f, bodyTop + bodyH + unit * 1.4f + footR),
                    size = Size(unit * 8.5f, unit * 5.2f),
                    cornerRadius = CornerRadius(unit * 3f, unit * 3f),
                )

                // Torso shell with 3D radial shading
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bodyColor.lighter(0.28f), bodyColor, bodyColor.darker(0.35f)),
                        startY = bodyTop,
                        endY = bodyTop + bodyH,
                    ),
                    topLeft = Offset(cx - bodyW / 2f, bodyTop),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(unit * 10f, unit * 10f),
                )
                // Rim highlight on torso
                drawRoundRect(
                    color = glowColor.copy(alpha = 0.35f),
                    topLeft = Offset(cx - bodyW / 2f, bodyTop),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(unit * 10f, unit * 10f),
                    style = Stroke(width = unit * 0.9f),
                )

                // Outfit details on torso
                when (outfit) {
                    RobotOutfit.SCARF -> {
                        drawRoundRect(
                            color = Color(0xFFFF6B6B),
                            topLeft = Offset(cx - bodyW * 0.53f, bodyTop - unit * 0.8f),
                            size = Size(bodyW * 1.06f, unit * 5.8f),
                            cornerRadius = CornerRadius(unit * 3f, unit * 3f),
                        )
                        drawRoundRect(
                            color = Color(0xFFFF8787),
                            topLeft = Offset(cx + unit * 6f, bodyTop + unit * 2.5f),
                            size = Size(unit * 5.8f, unit * 12f),
                            cornerRadius = CornerRadius(unit * 2.5f, unit * 2.5f),
                        )
                    }
                    RobotOutfit.HOODIE -> {
                        drawRoundRect(
                            color = Color(0xFF4F46E5).copy(alpha = 0.85f),
                            topLeft = Offset(cx - bodyW * 0.5f, bodyTop),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(unit * 10f, unit * 10f),
                        )
                        drawLine(
                            color = glowColor,
                            start = Offset(cx, bodyTop + unit * 2f),
                            end = Offset(cx, bodyTop + bodyH - unit * 2f),
                            strokeWidth = unit * 1.2f,
                        )
                    }
                    else -> Unit
                }

                // Glowing chest heart/core reactor
                val corePulse = if (action == RobotAction.TALKING) 1f + speechAmplitude * 0.25f else 0.9f + sin(phase) * 0.1f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, glowColor.copy(alpha = 0.2f), Color.Transparent),
                        center = Offset(cx, bodyTop + bodyH * 0.52f),
                        radius = unit * 7.5f * corePulse,
                    ),
                    radius = unit * 7.5f * corePulse,
                    center = Offset(cx, bodyTop + bodyH * 0.52f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.88f),
                    radius = unit * 2.6f * corePulse,
                    center = Offset(cx, bodyTop + bodyH * 0.52f),
                )

                // Neck connector
                drawRoundRect(
                    color = Color(0xFF0A142B),
                    topLeft = Offset(cx - unit * 6f, h * 0.51f + bob),
                    size = Size(unit * 12f, unit * 6.5f),
                    cornerRadius = CornerRadius(unit * 2f, unit * 2f),
                )

                // Head dimensions
                val headW = unit * 52f
                val headH = unit * 38f
                val headLeft = cx - headW / 2f
                val headTop = h * 0.19f + bob

                // Glowing side ear pads
                val earColor = if (action == RobotAction.LISTENING) Color(0xFF00E5FF) else Color(0xFFA855F7)
                drawRoundRect(
                    color = bodyColor.darker(0.2f),
                    topLeft = Offset(headLeft - unit * 4.5f, headTop + headH * 0.3f),
                    size = Size(unit * 6.5f, headH * 0.42f),
                    cornerRadius = CornerRadius(unit * 4f, unit * 4f),
                )
                drawRoundRect(
                    color = earColor.copy(alpha = 0.9f),
                    topLeft = Offset(headLeft - unit * 5.2f, headTop + headH * 0.37f),
                    size = Size(unit * 3f, headH * 0.28f),
                    cornerRadius = CornerRadius(unit * 2f, unit * 2f),
                )
                drawRoundRect(
                    color = bodyColor.darker(0.2f),
                    topLeft = Offset(headLeft + headW - unit * 2f, headTop + headH * 0.3f),
                    size = Size(unit * 6.5f, headH * 0.42f),
                    cornerRadius = CornerRadius(unit * 4f, unit * 4f),
                )
                drawRoundRect(
                    color = earColor.copy(alpha = 0.9f),
                    topLeft = Offset(headLeft + headW + unit * 2.2f, headTop + headH * 0.37f),
                    size = Size(unit * 3f, headH * 0.28f),
                    cornerRadius = CornerRadius(unit * 2f, unit * 2f),
                )

                // Main glossy head shell
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bodyColor.lighter(0.42f), bodyColor.lighter(0.08f), bodyColor.darker(0.32f)),
                        startY = headTop,
                        endY = headTop + headH,
                    ),
                    topLeft = Offset(headLeft, headTop),
                    size = Size(headW, headH),
                    cornerRadius = CornerRadius(unit * 14f, unit * 14f),
                )
                // Gloss top-left specular arc
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(headLeft + unit * 7f, headTop + unit * 2.2f),
                    size = Size(headW * 0.52f, unit * 3.8f),
                    cornerRadius = CornerRadius(unit * 3f, unit * 3f),
                )
                // Neon rim border
                drawRoundRect(
                    color = glowColor.copy(alpha = 0.45f),
                    topLeft = Offset(headLeft, headTop),
                    size = Size(headW, headH),
                    cornerRadius = CornerRadius(unit * 14f, unit * 14f),
                    style = Stroke(width = unit * 1.1f),
                )

                // Dark curved glass visor
                val visorPadX = unit * 6.2f
                val visorPadY = unit * 6.5f
                val visorLeft = headLeft + visorPadX
                val visorTop = headTop + visorPadY
                val visorW = headW - visorPadX * 2f
                val visorH = headH - visorPadY * 1.85f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF040B1A), Color(0xFF071630), Color(0xFF040A18)),
                        start = Offset(visorLeft, visorTop),
                        end = Offset(visorLeft + visorW, visorTop + visorH),
                    ),
                    topLeft = Offset(visorLeft, visorTop),
                    size = Size(visorW, visorH),
                    cornerRadius = CornerRadius(unit * 9.5f, unit * 9.5f),
                )
                // Visor inner glass glare
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.08f),
                    topLeft = Offset(visorLeft + unit * 3f, visorTop + unit * 2f),
                    size = Size(visorW * 0.45f, unit * 3.2f),
                    cornerRadius = CornerRadius(unit * 2f, unit * 2f),
                )

                // Expressive LED Eyes
                val eyeY = visorTop + visorH * 0.44f
                val eyeOffsetX = visorW * 0.24f
                val leftEye = Offset(cx - eyeOffsetX, eyeY)
                val rightEye = Offset(cx + eyeOffsetX, eyeY)
                val eyeColor = when (action) {
                    RobotAction.LISTENING -> Color(0xFF38BDF8)
                    RobotAction.THINKING -> Color(0xFFC084FC)
                    RobotAction.SLEEPING -> Color(0xFF60A5FA).copy(alpha = 0.65f)
                    else -> glowColor
                }

                when {
                    action == RobotAction.SLEEPING || isBlinking -> {
                        drawLine(eyeColor, Offset(leftEye.x - unit * 5f, eyeY), Offset(leftEye.x + unit * 5f, eyeY), unit * 2.2f, StrokeCap.Round)
                        drawLine(eyeColor, Offset(rightEye.x - unit * 5f, eyeY), Offset(rightEye.x + unit * 5f, eyeY), unit * 2.2f, StrokeCap.Round)
                    }
                    action == RobotAction.LAUGHING -> {
                        drawHappyArcEye(leftEye, unit, eyeColor)
                        drawHappyArcEye(rightEye, unit, eyeColor)
                    }
                    action == RobotAction.THINKING -> {
                        drawCircle(eyeColor, radius = unit * 4.5f, center = Offset(leftEye.x + unit * 1.4f, eyeY - unit * 1.2f))
                        drawCircle(eyeColor, radius = unit * 3.4f, center = Offset(rightEye.x + unit * 1.4f, eyeY - unit * 1.2f))
                        drawCircle(Color.White.copy(alpha = 0.85f), radius = unit * 1.5f, center = Offset(leftEye.x + unit * 2.4f, eyeY - unit * 2.4f))
                    }
                    else -> {
                        val eyeRadius = if (action == RobotAction.LISTENING) unit * 5.4f else unit * 4.8f
                        drawCircle(eyeColor.copy(alpha = 0.28f), radius = eyeRadius * 1.5f, center = leftEye)
                        drawCircle(eyeColor.copy(alpha = 0.28f), radius = eyeRadius * 1.5f, center = rightEye)
                        drawRoundRect(
                            color = eyeColor,
                            topLeft = Offset(leftEye.x - eyeRadius * 0.85f, leftEye.y - eyeRadius),
                            size = Size(eyeRadius * 1.7f, eyeRadius * 2f),
                            cornerRadius = CornerRadius(eyeRadius, eyeRadius),
                        )
                        drawRoundRect(
                            color = eyeColor,
                            topLeft = Offset(rightEye.x - eyeRadius * 0.85f, rightEye.y - eyeRadius),
                            size = Size(eyeRadius * 1.7f, eyeRadius * 2f),
                            cornerRadius = CornerRadius(eyeRadius, eyeRadius),
                        )
                        drawCircle(Color.White.copy(alpha = 0.9f), radius = unit * 1.7f, center = Offset(leftEye.x - unit * 1.2f, leftEye.y - unit * 1.8f))
                        drawCircle(Color.White.copy(alpha = 0.9f), radius = unit * 1.7f, center = Offset(rightEye.x - unit * 1.2f, rightEye.y - unit * 1.8f))
                    }
                }

                // Cute rosy LED cheeks when laughing/happy
                if (action == RobotAction.LAUGHING || action == RobotAction.DANCING || action == RobotAction.IDLE) {
                    drawOval(
                        color = Color(0xFFFF6B9D).copy(alpha = if (action == RobotAction.LAUGHING) 0.48f else 0.22f),
                        topLeft = Offset(visorLeft + unit * 3.5f, visorTop + visorH * 0.62f),
                        size = Size(unit * 6f, unit * 3f),
                    )
                    drawOval(
                        color = Color(0xFFFF6B9D).copy(alpha = if (action == RobotAction.LAUGHING) 0.48f else 0.22f),
                        topLeft = Offset(visorLeft + visorW - unit * 9.5f, visorTop + visorH * 0.62f),
                        size = Size(unit * 6f, unit * 3f),
                    )
                }

                // Glasses accessory
                if (glasses) {
                    drawRoundRect(
                        color = Color(0xFFF59E0B),
                        topLeft = Offset(leftEye.x - unit * 7.2f, eyeY - unit * 5.8f),
                        size = Size(unit * 14.4f, unit * 11.6f),
                        cornerRadius = CornerRadius(unit * 3f, unit * 3f),
                        style = Stroke(width = unit * 1.4f),
                    )
                    drawRoundRect(
                        color = Color(0xFFF59E0B),
                        topLeft = Offset(rightEye.x - unit * 7.2f, eyeY - unit * 5.8f),
                        size = Size(unit * 14.4f, unit * 11.6f),
                        cornerRadius = CornerRadius(unit * 3f, unit * 3f),
                        style = Stroke(width = unit * 1.4f),
                    )
                    drawLine(
                        color = Color(0xFFF59E0B),
                        start = Offset(leftEye.x + unit * 7.2f, eyeY),
                        end = Offset(rightEye.x - unit * 7.2f, eyeY),
                        strokeWidth = unit * 1.4f,
                    )
                }

                // Mouth with real-time lip sync
                val mouthY = visorTop + visorH * 0.77f
                when (action) {
                    RobotAction.TALKING -> {
                        val open = (0.35f + speechAmplitude * 0.65f) * (0.65f + abs(sin(fastPhase * 2.5f)) * 0.55f)
                        val mw = unit * 12f
                        val mh = (unit * 6.5f * open).coerceAtLeast(unit * 1.8f)
                        drawRoundRect(
                            color = eyeColor,
                            topLeft = Offset(cx - mw / 2f, mouthY - mh / 2f),
                            size = Size(mw, mh),
                            cornerRadius = CornerRadius(mh / 2f, mh / 2f),
                        )
                    }
                    RobotAction.LAUGHING -> {
                        val laughPath = Path().apply {
                            moveTo(cx - unit * 7f, mouthY - unit * 1.5f)
                            quadraticTo(cx, mouthY + unit * 7.5f, cx + unit * 7f, mouthY - unit * 1.5f)
                            close()
                        }
                        drawPath(laughPath, color = eyeColor)
                    }
                    RobotAction.SLEEPING -> {
                        drawCircle(eyeColor, radius = unit * 1.8f, center = Offset(cx, mouthY))
                    }
                    RobotAction.LISTENING -> {
                        // Subtle waveform bars
                        for (i in -2..2) {
                            val barH = unit * (2f + abs(sin(fastPhase * 2f + i)) * 3.8f)
                            drawRoundRect(
                                color = eyeColor,
                                topLeft = Offset(cx + i * unit * 3.2f - unit * 0.9f, mouthY - barH / 2f),
                                size = Size(unit * 1.8f, barH),
                                cornerRadius = CornerRadius(unit, unit),
                            )
                        }
                    }
                    RobotAction.THINKING -> {
                        drawLine(
                            color = eyeColor,
                            start = Offset(cx - unit * 5f, mouthY),
                            end = Offset(cx + unit * 4f, mouthY - unit * 1.6f),
                            strokeWidth = unit * 1.9f,
                            cap = StrokeCap.Round,
                        )
                    }
                    else -> {
                        val smilePath = Path().apply {
                            moveTo(cx - unit * 6.5f, mouthY - unit * 1.2f)
                            quadraticTo(cx, mouthY + unit * 4.5f, cx + unit * 6.5f, mouthY - unit * 1.2f)
                        }
                        drawPath(smilePath, color = eyeColor, style = Stroke(width = unit * 2.1f, cap = StrokeCap.Round))
                    }
                }

                // Customizable Hat / Antenna
                drawRobotHat(hat, cx, headTop, headW, unit, glowColor, fastPhase)
            }

            // Floating Zzz when sleeping
            if (action == RobotAction.SLEEPING) {
                val drift = (sin(phase) * 0.5f + 0.5f) * unit * 6f
                drawCircle(Color(0xFF93C5FD).copy(alpha = 0.7f), radius = unit * 1.5f, center = Offset(cx + unit * 24f, h * 0.14f - drift))
                drawCircle(Color(0xFF93C5FD).copy(alpha = 0.5f), radius = unit * 2.3f, center = Offset(cx + unit * 30f, h * 0.08f - drift * 0.8f))
            }
        }
    }
}

private fun DrawScope.drawArm(center: Offset, unit: Float, bodyColor: Color, glowColor: Color) {
    drawOval(
        brush = Brush.verticalGradient(listOf(bodyColor.lighter(0.3f), bodyColor.darker(0.3f))),
        topLeft = Offset(center.x - unit * 4.2f, center.y - unit * 7f),
        size = Size(unit * 8.4f, unit * 14f),
    )
    drawCircle(
        color = glowColor.copy(alpha = 0.7f),
        radius = unit * 2.0f,
        center = Offset(center.x, center.y + unit * 4.5f),
    )
}

private fun DrawScope.drawHappyArcEye(center: Offset, unit: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x - unit * 5.2f, center.y + unit * 1.5f)
        quadraticTo(center.x, center.y - unit * 6.5f, center.x + unit * 5.2f, center.y + unit * 1.5f)
    }
    drawPath(path, color = color, style = Stroke(width = unit * 2.4f, cap = StrokeCap.Round))
}

private fun DrawScope.drawRobotHat(
    hat: RobotHat,
    cx: Float,
    headTop: Float,
    headW: Float,
    unit: Float,
    glowColor: Color,
    fastPhase: Float,
) {
    when (hat) {
        RobotHat.NONE -> Unit
        RobotHat.ANTENNA_ORB -> {
            val sway = cos(fastPhase * 0.5f) * unit * 1.4f
            val tip = Offset(cx + headW * 0.24f + sway, headTop - unit * 12f)
            drawLine(
                color = Color(0xFF94A3B8),
                start = Offset(cx + headW * 0.18f, headTop + unit * 1f),
                end = tip,
                strokeWidth = unit * 2.2f,
                cap = StrokeCap.Round,
            )
            drawCircle(glowColor.copy(alpha = 0.35f), radius = unit * 5.8f, center = tip)
            drawCircle(Color(0xFFA855F7), radius = unit * 3.2f, center = tip)
            drawCircle(Color.White.copy(alpha = 0.85f), radius = unit * 1.1f, center = Offset(tip.x - unit * 0.9f, tip.y - unit * 0.9f))
        }
        RobotHat.CAP -> {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF00B8D4))),
                topLeft = Offset(cx - headW * 0.42f, headTop - unit * 7f),
                size = Size(headW * 0.84f, unit * 10f),
                cornerRadius = CornerRadius(unit * 6f, unit * 6f),
            )
            drawRoundRect(
                color = Color(0xFF0F172A),
                topLeft = Offset(cx - headW * 0.12f, headTop + unit * 0.5f),
                size = Size(headW * 0.62f, unit * 3.2f),
                cornerRadius = CornerRadius(unit * 2f, unit * 2f),
            )
        }
        RobotHat.CROWN -> {
            val p = Path().apply {
                moveTo(cx - unit * 14f, headTop + unit * 1f)
                lineTo(cx - unit * 17f, headTop - unit * 11f)
                lineTo(cx - unit * 7f, headTop - unit * 4f)
                lineTo(cx, headTop - unit * 14f)
                lineTo(cx + unit * 7f, headTop - unit * 4f)
                lineTo(cx + unit * 17f, headTop - unit * 11f)
                lineTo(cx + unit * 14f, headTop + unit * 1f)
                close()
            }
            drawPath(p, brush = Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFF59E0B))))
            drawCircle(Color(0xFF00E5FF), radius = unit * 2f, center = Offset(cx, headTop - unit * 4f))
        }
        RobotHat.HEADSET -> {
            drawArc(
                color = Color(0xFFA855F7),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - headW * 0.52f, headTop - unit * 9f),
                size = Size(headW * 1.04f, unit * 24f),
                style = Stroke(width = unit * 3.2f, cap = StrokeCap.Round),
            )
        }
        RobotHat.WIZARD -> {
            val cone = Path().apply {
                moveTo(cx - unit * 18f, headTop + unit * 2f)
                lineTo(cx + unit * 4f, headTop - unit * 20f)
                lineTo(cx + unit * 18f, headTop + unit * 2f)
                close()
            }
            drawPath(cone, brush = Brush.verticalGradient(listOf(Color(0xFF7E22CE), Color(0xFF312E81))))
            drawOval(Color(0xFFA855F7), topLeft = Offset(cx - unit * 22f, headTop - unit * 2f), size = Size(unit * 44f, unit * 6.5f))
            drawCircle(Color(0xFFFFC107), radius = unit * 2.1f, center = Offset(cx + unit * 1f, headTop - unit * 9f))
        }
    }
}

private fun Color.lighter(factor: Float): Color = Color(
    red = (red + (1f - red) * factor).coerceIn(0f, 1f),
    green = (green + (1f - green) * factor).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * factor).coerceIn(0f, 1f),
    alpha = alpha,
)

private fun Color.darker(factor: Float): Color = Color(
    red = (red * (1f - factor)).coerceIn(0f, 1f),
    green = (green * (1f - factor)).coerceIn(0f, 1f),
    blue = (blue * (1f - factor)).coerceIn(0f, 1f),
    alpha = alpha,
)
