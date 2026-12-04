package com.example.gamepad.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonControlWell
import com.example.ui.theme.CarbonSurfaceElevated
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Low-latency multitouch virtual button.
 * Fires immediately on pointer down and releases on pointer up/cancel without waiting for tap.
 */
@Composable
fun GamepadButton(
    label: String,
    pressed: Boolean,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = EmeraldPrimary,
    shape: Shape = CircleShape,
    fontSize: TextUnit = 16.sp,
    contentDescriptionText: String = label,
    testTagName: String = "btn_${label.lowercase()}",
) {
    val currentOnPressChange by rememberUpdatedState(onPressChange)
    val haptic = LocalHapticFeedback.current

    val containerColor by animateColorAsState(
        targetValue = if (pressed) accentColor.copy(alpha = 0.28f) else CarbonSurfaceElevated,
        animationSpec = tween(durationMillis = 55),
        label = "btn_bg_$label",
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) accentColor else CarbonBorder,
        animationSpec = tween(durationMillis = 55),
        label = "btn_border_$label",
    )
    val labelColor by animateColorAsState(
        targetValue = if (pressed) Color.White else accentColor,
        animationSpec = tween(durationMillis = 55),
        label = "btn_fg_$label",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .testTag(testTagName)
            .semantics {
                contentDescription = contentDescriptionText
                role = Role.Button
            }
            .shadow(
                elevation = if (pressed) 2.dp else 6.dp,
                shape = shape,
                ambientColor = if (pressed) accentColor else Color.Black,
                spotColor = if (pressed) accentColor else Color.Black,
            )
            .clip(shape)
            .background(containerColor)
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = borderColor,
                shape = shape,
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnPressChange(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Main)
                            val tracked = event.changes.firstOrNull { it.id == down.id }
                            if (tracked == null || !tracked.pressed) {
                                tracked?.consume()
                                break
                            }
                            tracked.consume()
                        }
                    } finally {
                        currentOnPressChange(false)
                    }
                }
            },
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/**
 * Shoulder trigger/bumper control (LT/RT/LB/RB) with tactile activation bar.
 */
@Composable
fun ShoulderButton(
    label: String,
    pressed: Boolean,
    isTrigger: Boolean,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = EmeraldPrimary,
    testTagName: String = "shoulder_${label.lowercase()}",
) {
    val currentOnPressChange by rememberUpdatedState(onPressChange)
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(
        topStart = if (isTrigger) 18.dp else 12.dp,
        topEnd = if (isTrigger) 18.dp else 12.dp,
        bottomStart = 12.dp,
        bottomEnd = 12.dp,
    )

    val bgColor by animateColorAsState(
        targetValue = if (pressed) accentColor.copy(alpha = 0.25f) else CarbonControlWell,
        animationSpec = tween(durationMillis = 55),
        label = "shoulder_bg_$label",
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) accentColor else CarbonBorder,
        animationSpec = tween(durationMillis = 55),
        label = "shoulder_border_$label",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .testTag(testTagName)
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (pressed) 2.dp else 1.5.dp,
                color = borderColor,
                shape = shape,
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnPressChange(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Main)
                            val tracked = event.changes.firstOrNull { it.id == down.id }
                            if (tracked == null || !tracked.pressed) {
                                tracked?.consume()
                                break
                            }
                            tracked.consume()
                        }
                    } finally {
                        currentOnPressChange(false)
                    }
                }
            }
            .padding(horizontal = 12.dp),
    ) {
        // Active edge bar indicator
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
                .size(width = 36.dp, height = 3.dp)
                .clip(RoundedCornerShape(50))
                .background(if (pressed) accentColor else CarbonBorder),
        )
        Text(
            text = label,
            color = if (pressed) TextPrimary else TextSecondary,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 14.sp,
        )
    }
}

/**
 * Independent multitouch virtual analog joystick with radial clamping (max magnitude = 1.0f)
 * and immediate snap-back to (0f, 0f) upon finger release.
 */
@Composable
fun AnalogJoystick(
    onMove: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = EmeraldPrimary,
    contentDescriptionText: String = "Joystick",
    testTagName: String = "analog_joystick",
) {
    val currentOnMove by rememberUpdatedState(onMove)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var knobOffsetPx by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .testTag(testTagName)
            .semantics {
                contentDescription = contentDescriptionText
            },
    ) {
        val outerDiameter: Dp = minOf(maxWidth, maxHeight)
        val knobDiameter: Dp = outerDiameter * 0.44f
        val maxTravelPx = with(density) { ((outerDiameter - knobDiameter) / 2f).toPx() }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(outerDiameter)
                .clip(CircleShape)
                .pointerInput(maxTravelPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isActive = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                        val center = Offset(size.width / 2f, size.height / 2f)

                        fun updateFromPosition(position: Offset) {
                            val raw = position - center
                            val distance = hypot(raw.x, raw.y)
                            val clamped = if (distance > maxTravelPx && distance > 0f) {
                                raw * (maxTravelPx / distance)
                            } else {
                                raw
                            }
                            knobOffsetPx = clamped
                            val normX = if (maxTravelPx > 0f) (clamped.x / maxTravelPx).coerceIn(-1f, 1f) else 0f
                            val normY = if (maxTravelPx > 0f) (-clamped.y / maxTravelPx).coerceIn(-1f, 1f) else 0f
                            currentOnMove(normX, normY)
                        }

                        updateFromPosition(down.position)

                        try {
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Main)
                                val tracked = event.changes.firstOrNull { it.id == down.id }
                                if (tracked == null || !tracked.pressed) {
                                    tracked?.consume()
                                    break
                                }
                                tracked.consume()
                                updateFromPosition(tracked.position)
                            }
                        } finally {
                            isActive = false
                            knobOffsetPx = Offset.Zero
                            currentOnMove(0f, 0f)
                        }
                    }
                },
        ) {
            // Outer base well & concentric calibration rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CarbonSurfaceElevated, CarbonControlWell),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                )

                drawCircle(
                    color = if (isActive) accentColor.copy(alpha = 0.7f) else CarbonBorder,
                    radius = radius - 2.dp.toPx(),
                    style = Stroke(width = if (isActive) 2.dp.toPx() else 1.5.dp.toPx()),
                )

                // Inner reference ring & crosshair ticks
                drawCircle(
                    color = CarbonBorder.copy(alpha = 0.45f),
                    radius = radius * 0.55f,
                    style = Stroke(width = 1.dp.toPx()),
                )

                val tickLen = 6.dp.toPx()
                val edgePad = 6.dp.toPx()
                drawLine(
                    color = CarbonBorder,
                    start = Offset(center.x, edgePad),
                    end = Offset(center.x, edgePad + tickLen),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = CarbonBorder,
                    start = Offset(center.x, size.height - edgePad),
                    end = Offset(center.x, size.height - edgePad - tickLen),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = CarbonBorder,
                    start = Offset(edgePad, center.y),
                    end = Offset(edgePad + tickLen, center.y),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = CarbonBorder,
                    start = Offset(size.width - edgePad, center.y),
                    end = Offset(size.width - edgePad - tickLen, center.y),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Movable thumbstick cap
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = knobOffsetPx.x.roundToInt(),
                            y = knobOffsetPx.y.roundToInt(),
                        )
                    }
                    .size(knobDiameter)
                    .shadow(
                        elevation = if (isActive) 10.dp else 6.dp,
                        shape = CircleShape,
                        ambientColor = if (isActive) accentColor else Color.Black,
                        spotColor = if (isActive) accentColor else Color.Black,
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                if (isActive) accentColor.copy(alpha = 0.35f) else Color(0xFF252D3A),
                                CarbonControlWell,
                            ),
                        ),
                    )
                    .border(
                        width = if (isActive) 2.5.dp else 1.5.dp,
                        color = if (isActive) accentColor else Color(0xFF3E4B5E),
                        shape = CircleShape,
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .size(knobDiameter * 0.42f)
                        .clip(CircleShape)
                        .border(
                            width = 1.dp,
                            color = if (isActive) accentColor.copy(alpha = 0.8f) else CarbonBorder,
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

/**
 * 8-way multitouch D-Pad supporting thumb rolling across Up/Down/Left/Right and diagonals.
 */
@Composable
fun DPad(
    up: Boolean,
    down: Boolean,
    left: Boolean,
    right: Boolean,
    onDirectionChange: (up: Boolean, down: Boolean, left: Boolean, right: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = EmeraldGlow,
    contentDescriptionText: String = "Cruceta D-Pad",
    testTagName: String = "dpad_control",
) {
    val currentOnDirectionChange by rememberUpdatedState(onDirectionChange)
    val haptic = LocalHapticFeedback.current
    var lastMask by remember { mutableStateOf(0) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .testTag(testTagName)
            .semantics {
                contentDescription = contentDescriptionText
            }
            .clip(CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val pointerDown = awaitFirstDown(requireUnconsumed = false)
                    pointerDown.consume()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = minOf(size.width, size.height) / 2f

                    fun evaluateDirection(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        if (dist < radius * 0.22f) {
                            if (lastMask != 0) {
                                lastMask = 0
                                currentOnDirectionChange(false, false, false, false)
                            }
                            return
                        }
                        val deg = (atan2(dy, dx) * 180.0 / PI).toFloat()
                        val isRight = deg in -67.5f..67.5f
                        val isDown = deg in 22.5f..157.5f
                        val isLeft = deg >= 112.5f || deg <= -112.5f
                        val isUp = deg in -157.5f..-22.5f

                        val newMask = (if (isUp) 1 else 0) or
                            (if (isDown) 2 else 0) or
                            (if (isLeft) 4 else 0) or
                            (if (isRight) 8 else 0)

                        if (newMask != lastMask) {
                            lastMask = newMask
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnDirectionChange(isUp, isDown, isLeft, isRight)
                        }
                    }

                    evaluateDirection(pointerDown.position)

                    try {
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Main)
                            val tracked = event.changes.firstOrNull { it.id == pointerDown.id }
                            if (tracked == null || !tracked.pressed) {
                                tracked?.consume()
                                break
                            }
                            tracked.consume()
                            evaluateDirection(tracked.position)
                        }
                    } finally {
                        lastMask = 0
                        currentOnDirectionChange(false, false, false, false)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = size.minDimension / 2f

            // Dish background
            drawCircle(
                color = CarbonControlWell,
                radius = radius,
            )
            drawCircle(
                color = CarbonBorder,
                radius = radius - 1.5.dp.toPx(),
                style = Stroke(width = 1.5.dp.toPx()),
            )

            val armThickness = radius * 0.54f
            val armLength = radius * 0.86f
            val corner = 8.dp.toPx()

            // Cross silhouette
            val crossPath = Path().apply {
                // Top arm
                moveTo(cx - armThickness / 2f, cy - armThickness / 2f)
                lineTo(cx - armThickness / 2f, cy - armLength + corner)
                quadraticTo(cx - armThickness / 2f, cy - armLength, cx - armThickness / 2f + corner, cy - armLength)
                lineTo(cx + armThickness / 2f - corner, cy - armLength)
                quadraticTo(cx + armThickness / 2f, cy - armLength, cx + armThickness / 2f, cy - armLength + corner)
                lineTo(cx + armThickness / 2f, cy - armThickness / 2f)
                // Right arm
                lineTo(cx + armLength - corner, cy - armThickness / 2f)
                quadraticTo(cx + armLength, cy - armThickness / 2f, cx + armLength, cy - armThickness / 2f + corner)
                lineTo(cx + armLength, cy + armThickness / 2f - corner)
                quadraticTo(cx + armLength, cy + armThickness / 2f, cx + armLength - corner, cy + armThickness / 2f)
                lineTo(cx + armThickness / 2f, cy + armThickness / 2f)
                // Bottom arm
                lineTo(cx + armThickness / 2f, cy + armLength - corner)
                quadraticTo(cx + armThickness / 2f, cy + armLength, cx + armThickness / 2f - corner, cy + armLength)
                lineTo(cx - armThickness / 2f + corner, cy + armLength)
                quadraticTo(cx - armThickness / 2f, cy + armLength, cx - armThickness / 2f, cy + armLength - corner)
                lineTo(cx - armThickness / 2f, cy + armThickness / 2f)
                // Left arm
                lineTo(cx - armLength + corner, cy + armThickness / 2f)
                quadraticTo(cx - armLength, cy + armThickness / 2f, cx - armLength, cy + armThickness / 2f - corner)
                lineTo(cx - armLength, cy - armThickness / 2f + corner)
                quadraticTo(cx - armLength, cy - armThickness / 2f, cx - armLength + corner, cy - armThickness / 2f)
                close()
            }

            drawPath(
                path = crossPath,
                color = CarbonSurfaceElevated,
            )
            drawPath(
                path = crossPath,
                color = CarbonBorder,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Directional highlights & chevrons
            val chevSize = radius * 0.14f
            val chevDist = radius * 0.62f

            fun drawDirectionalArm(active: Boolean, angleDeg: Float) {
                val color = if (active) accentColor else TextSecondary.copy(alpha = 0.55f)
                val stroke = if (active) 3.dp.toPx() else 2.dp.toPx()
                val rad = (angleDeg * PI / 180.0).toFloat()
                val dirX = kotlin.math.cos(rad)
                val dirY = kotlin.math.sin(rad)
                val perpX = -dirY
                val perpY = dirX

                val tip = Offset(cx + dirX * (chevDist + chevSize * 0.6f), cy + dirY * (chevDist + chevSize * 0.6f))
                val wing1 = Offset(cx + dirX * (chevDist - chevSize * 0.4f) + perpX * chevSize, cy + dirY * (chevDist - chevSize * 0.4f) + perpY * chevSize)
                val wing2 = Offset(cx + dirX * (chevDist - chevSize * 0.4f) - perpX * chevSize, cy + dirY * (chevDist - chevSize * 0.4f) - perpY * chevSize)

                if (active) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.22f),
                        radius = armThickness * 0.46f,
                        center = Offset(cx + dirX * chevDist, cy + dirY * chevDist),
                    )
                }

                drawLine(color = color, start = wing1, end = tip, strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(color = color, start = wing2, end = tip, strokeWidth = stroke, cap = StrokeCap.Round)
            }

            drawDirectionalArm(up, -90f)
            drawDirectionalArm(right, 0f)
            drawDirectionalArm(down, 90f)
            drawDirectionalArm(left, 180f)

            // Center pivot recess
            drawCircle(
                color = CarbonControlWell,
                radius = radius * 0.16f,
                center = Offset(cx, cy),
            )
        }
    }
}
