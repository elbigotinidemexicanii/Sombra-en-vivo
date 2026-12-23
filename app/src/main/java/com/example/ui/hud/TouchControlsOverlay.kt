package com.example.ui.hud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.localization.GameStrings
import com.example.model.HudSnapshot
import com.example.model.InteractableType
import com.example.model.PlayerInput
import com.example.ui.theme.CrtBorder
import com.example.ui.theme.CrtCharcoal
import com.example.ui.theme.CrtCyan
import com.example.ui.theme.PaperText
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidBlack
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Intuitive multi-touch controls supporting both:
 *  - 1P fullscreen (left virtual thumbstick, right look pad, right action buttons)
 *  - 2P Local Co-op split-screen (compact independent touch controls on each half!)
 */
@Composable
fun TouchControlsOverlay(
    hud: HudSnapshot,
    language: AppLanguage,
    input1: PlayerInput,
    input2: PlayerInput
) {
    val s = GameStrings.of(language)

    if (!hud.coopMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Right-half smooth look-drag zone
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.58f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectDragGestures { _, dragAmount ->
                            input1.lookDeltaX += dragAmount.x
                            input1.lookDeltaY += dragAmount.y
                        }
                    }
            )

            // Bottom-left virtual analog stick
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 24.dp, bottom = 20.dp),
                onMove = { mx, my ->
                    input1.moveX = mx
                    input1.moveY = my
                }
            )

            // Bottom-right context interact + flashlight + sprint buttons
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 22.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hud.interactTargetP1 != InteractableType.NONE) {
                    val prompt = s.interactLabel(hud.interactTargetP1, hud.isStreaming, hud.doorOpen)
                    Surface(
                        onClick = { input1.interactPressedQueued = true },
                        color = CrtCyan.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("p1_interact_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.TouchApp, contentDescription = prompt, tint = VoidBlack, modifier = Modifier.size(18.dp))
                            Text(prompt, style = MaterialTheme.typography.labelLarge, color = VoidBlack)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TouchCircleAction(
                        label = s.sprintBtn,
                        active = input1.sprint,
                        activeColor = CrtCyan,
                        testTag = "p1_sprint_btn",
                        onClick = { input1.sprint = !input1.sprint }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = s.sprintBtn, tint = PaperText)
                    }

                    TouchCircleAction(
                        label = s.flashlightBtn,
                        active = hud.flashlightOnP1,
                        activeColor = TungstenAmber,
                        testTag = "p1_flashlight_btn",
                        onClick = { input1.flashlightToggleQueued = true }
                    ) {
                        Icon(
                            if (hud.flashlightOnP1) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            contentDescription = s.flashlightBtn,
                            tint = if (hud.flashlightOnP1) VoidBlack else PaperText
                        )
                    }
                }
            }
        }
    } else {
        // 2P Split-screen compact independent touch controls
        Row(modifier = Modifier.fillMaxSize()) {
            CoopHalfControls(
                input = input1,
                flashlightOn = hud.flashlightOnP1,
                interactTarget = hud.interactTargetP1,
                isStreaming = hud.isStreaming,
                doorOpen = hud.doorOpen,
                language = language,
                accentColor = TungstenAmber,
                tagPrefix = "p1",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CoopHalfControls(
                input = input2,
                flashlightOn = hud.flashlightOnP2,
                interactTarget = hud.interactTargetP2,
                isStreaming = hud.isStreaming,
                doorOpen = hud.doorOpen,
                language = language,
                accentColor = CrtCyan,
                tagPrefix = "p2",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun CoopHalfControls(
    input: PlayerInput,
    flashlightOn: Boolean,
    interactTarget: InteractableType,
    isStreaming: Boolean,
    doorOpen: Boolean,
    language: AppLanguage,
    accentColor: Color,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    val s = GameStrings.of(language)
    Box(
        modifier = modifier
            .pointerInput(tagPrefix) {
                detectDragGestures { _, dragAmount ->
                    input.lookDeltaX += dragAmount.x
                    input.lookDeltaY += dragAmount.y
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(10.dp)
    ) {
        VirtualJoystick(
            radiusDp = 42,
            accentColor = accentColor,
            modifier = Modifier.align(Alignment.BottomStart),
            onMove = { mx, my ->
                input.moveX = mx
                input.moveY = my
            }
        )

        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (interactTarget != InteractableType.NONE) {
                Surface(
                    onClick = { input.interactPressedQueued = true },
                    color = accentColor.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.testTag("${tagPrefix}_coop_interact")
                ) {
                    Text(
                        text = s.interactLabel(interactTarget, isStreaming, doorOpen).take(14),
                        style = MaterialTheme.typography.labelSmall,
                        color = VoidBlack,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                    )
                }
            }
            TouchCircleAction(
                label = s.flashlightBtn,
                active = flashlightOn,
                activeColor = accentColor,
                testTag = "${tagPrefix}_coop_light",
                sizeDp = 50,
                onClick = { input.flashlightToggleQueued = true }
            ) {
                Icon(
                    if (flashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                    contentDescription = s.flashlightBtn,
                    tint = if (flashlightOn) VoidBlack else PaperText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    radiusDp: Int = 52,
    accentColor: Color = CrtCyan,
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    var knobX by remember { mutableStateOf(0f) }
    var knobY by remember { mutableStateOf(0f) }
    val maxPx = (radiusDp * 1.45f)

    Box(
        modifier = modifier
            .size((radiusDp * 2).dp)
            .clip(CircleShape)
            .background(VoidBlack.copy(alpha = 0.36f))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobX = 0f; knobY = 0f
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobX = 0f; knobY = 0f
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        var nx = knobX + dragAmount.x
                        var ny = knobY + dragAmount.y
                        val dist = sqrt(nx * nx + ny * ny)
                        if (dist > maxPx) {
                            nx = nx / dist * maxPx
                            ny = ny / dist * maxPx
                        }
                        knobX = nx
                        knobY = ny
                        onMove((nx / maxPx).coerceIn(-1f, 1f), (ny / maxPx).coerceIn(-1f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = accentColor.copy(alpha = 0.55f),
            shape = CircleShape,
            border = BorderStroke(1.5.dp, PaperText.copy(alpha = 0.7f)),
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(42.dp)
        ) {}
    }
}

@Composable
private fun TouchCircleAction(
    label: String,
    active: Boolean,
    activeColor: Color,
    testTag: String,
    sizeDp: Int = 56,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.88f) else CrtCharcoal.copy(alpha = 0.72f),
        border = BorderStroke(1.5.dp, if (active) Color.White.copy(alpha = 0.7f) else CrtBorder),
        modifier = Modifier
            .size(sizeDp.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active && activeColor != CrtCharcoal) VoidBlack else PaperText
            )
        }
    }
}
