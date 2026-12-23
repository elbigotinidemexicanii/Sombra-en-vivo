package com.example.ui.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.localization.GameStrings
import com.example.model.HudSnapshot
import com.example.model.TutorialStep
import com.example.ui.components.LiveBadge
import com.example.ui.components.RetroPrimaryButton
import com.example.ui.theme.CrtBorder
import com.example.ui.theme.CrtCharcoal
import com.example.ui.theme.CrtCyan
import com.example.ui.theme.FogText
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PaperText
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidBlack

@Composable
fun GameHudOverlay(
    hud: HudSnapshot,
    language: AppLanguage,
    onPause: () -> Unit,
    onFinishTutorial: () -> Unit
) {
    val s = GameStrings.of(language)

    Box(modifier = Modifier.fillMaxSize()) {
        // Split-screen vertical divider & player tags in 2P Co-op
        if (hud.coopMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight()
                    .width(2.dp)
                    .background(CrtCyan.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 52.dp)
            ) {
                Box(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(
                        text = s.player1Label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TungstenAmber,
                        modifier = Modifier
                            .background(VoidBlack.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Box(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(
                        text = s.player2Label,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrtCyan,
                        modifier = Modifier
                            .background(VoidBlack.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Crosshair(s) accurately centered per viewport
        if (hud.coopMode) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    CrosshairDot(active = hud.shiningOnShadowP1)
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    CrosshairDot(active = hud.shiningOnShadowP2)
                }
            }
        } else {
            CrosshairDot(
                active = hud.shiningOnShadowP1,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Directional wall shadow warning chevron for P1
        if (hud.shadowsActiveCount > 0 && kotlin.math.abs(hud.shadowWarningDirP1) > 0.55f) {
            val isRight = hud.shadowWarningDirP1 > 0f
            Icon(
                imageVector = if (isRight) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = LiveCrimson.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(if (isRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = if (hud.coopMode) 8.dp else 18.dp)
                    .size(34.dp)
            )
        }

        // Top HUD bar (compact translucent pills respecting safe areas)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left cluster: LIVE + Viewers + Money Goal
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveBadge(
                    label = if (hud.isStreaming && hud.powerOn) s.liveTag else s.offAirTag,
                    isLive = hud.isStreaming && hud.powerOn
                )
                HudPill {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = CrtCyan, modifier = Modifier.size(14.dp))
                    Text("${hud.viewers}", style = MaterialTheme.typography.labelMedium, color = PaperText)
                }
                HudPill(borderColor = if (hud.moneyEarned >= hud.moneyGoal) SafeEmerald else TungstenAmber.copy(alpha = 0.6f)) {
                    Text(
                        text = "\$${hud.moneyEarned}/\$${hud.moneyGoal}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hud.moneyEarned >= hud.moneyGoal) SafeEmerald else TungstenAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Center: Clock (glows crimson past 12:00 AM!)
            Surface(
                color = VoidBlack.copy(alpha = 0.72f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, if (hud.isPastMidnight) LiveCrimson else CrtBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${s.nightLabel} ${hud.nightNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FogText
                    )
                    Text(
                        text = hud.clockDisplay,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hud.isPastMidnight) LiveCrimson else PaperText
                    )
                    if (!hud.powerOn) {
                        Icon(Icons.Default.Bolt, contentDescription = s.powerOutLabel, tint = LiveCrimson, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Right cluster: Hija Calm + Battery + FPS + Pause
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Hija calm indicator
                val calmColor = when {
                    hud.hijaCalm > 60f -> SafeEmerald
                    hud.hijaCalm > 32f -> TungstenAmber
                    else -> LiveCrimson
                }
                HudPill(borderColor = if (hud.shadowNearHija) LiveCrimson else calmColor.copy(alpha = 0.6f)) {
                    Icon(
                        if (hud.shadowNearHija) Icons.Default.ChildCare else Icons.Default.Favorite,
                        contentDescription = s.hijaLabel,
                        tint = calmColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("${s.hijaLabel} ${hud.hijaCalm.toInt()}%", style = MaterialTheme.typography.labelMedium, color = calmColor)
                }

                // Flashlight battery
                HudPill {
                    Icon(
                        Icons.Default.FlashlightOn,
                        contentDescription = null,
                        tint = if (hud.flashlightOnP1) TungstenAmber else FogText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text("${hud.flashlightBatteryP1.toInt()}%", style = MaterialTheme.typography.labelSmall, color = PaperText)
                }

                if (hud.autoSavePulse > 0.1f) {
                    Icon(
                        Icons.Default.Save,
                        contentDescription = s.autoSaved,
                        tint = SafeEmerald.copy(alpha = hud.autoSavePulse.coerceIn(0f, 1f)),
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = "${hud.fps}",
                    style = MaterialTheme.typography.labelSmall,
                    color = FogText,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                Surface(
                    color = CrtCharcoal.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, CrtBorder)
                ) {
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier.testTag("hud_pause_btn")
                    ) {
                        Icon(Icons.Default.Pause, contentDescription = s.pauseTitle, tint = PaperText, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // Translucent Mini Live Chat Feed (top-left, hidden in Co-op to keep screen crisp)
        if (!hud.coopMode && hud.chatMessages.isNotEmpty() && hud.tutorialStep == TutorialStep.NONE) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 12.dp, top = 56.dp)
                    .widthIn(max = 225.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (msg in hud.chatMessages.takeLast(3)) {
                    Surface(
                        color = VoidBlack.copy(alpha = 0.52f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        val txt = if (language == AppLanguage.EN) msg.textEn else msg.textEs
                        val col = when {
                            msg.isWarning -> LiveCrimson
                            msg.isDonation -> TungstenAmber
                            else -> PaperText.copy(alpha = 0.86f)
                        }
                        Text(
                            text = "${msg.author}: $txt",
                            style = MaterialTheme.typography.labelSmall,
                            color = col,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // 12:00 AM Midnight Dramatic Flash Banner
        if (hud.midnightBannerAlpha > 0.05f) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(hud.midnightBannerAlpha.coerceIn(0f, 1f))
                    .background(VoidBlack.copy(alpha = 0.76f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 28.dp, vertical = 14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s.midnightTitle, style = MaterialTheme.typography.displayLarge, color = LiveCrimson)
                    Text(s.midnightSub, style = MaterialTheme.typography.titleMedium, color = PaperText)
                }
            }
        }

        // Transient event alert toast
        AnimatedVisibility(
            visible = hud.eventAlertAlpha > 0.1f,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp)
        ) {
            Surface(
                color = VoidBlack.copy(alpha = 0.82f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, TungstenAmber.copy(alpha = 0.8f))
            ) {
                Text(
                    text = if (language == AppLanguage.EN) hud.eventAlertEn else hud.eventAlertEs,
                    style = MaterialTheme.typography.labelLarge,
                    color = TungstenAmber,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Interactive Tutorial Overlay Card
        if (hud.tutorialStep != TutorialStep.NONE) {
            Surface(
                color = VoidBlack.copy(alpha = 0.86f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.5.dp, CrtCyan),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 56.dp)
                    .widthIn(max = 390.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = s.tutorialTitle(hud.tutorialStep),
                        style = MaterialTheme.typography.titleMedium,
                        color = CrtCyan
                    )
                    Text(
                        text = s.tutorialBody(hud.tutorialStep),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PaperText
                    )
                    if (hud.tutorialStep == TutorialStep.COMPLETED) {
                        Spacer(Modifier.height(4.dp))
                        RetroPrimaryButton(
                            text = s.finishTutorialBtn,
                            icon = Icons.Default.PlayArrow,
                            onClick = onFinishTutorial,
                            testTag = "tutorial_finish_btn",
                            accentColor = CrtCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CrosshairDot(active: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(if (active) 16.dp else 7.dp)
            .clip(CircleShape)
            .background(if (active) TungstenAmber.copy(alpha = 0.85f) else PaperText.copy(alpha = 0.5f))
    )
}

@Composable
private fun HudPill(
    borderColor: Color = CrtBorder,
    content: @Composable () -> Unit
) {
    Surface(
        color = VoidBlack.copy(alpha = 0.68f),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            content()
        }
    }
}
