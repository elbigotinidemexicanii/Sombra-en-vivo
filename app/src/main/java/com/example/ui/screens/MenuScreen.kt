package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.GameSaveEntity
import com.example.localization.GameStrings
import com.example.ui.components.CrtOverlay
import com.example.ui.components.LiveBadge
import com.example.ui.components.RetroPrimaryButton
import com.example.ui.components.RetroSecondaryButton
import com.example.ui.theme.CrtBorder
import com.example.ui.theme.CrtCharcoal
import com.example.ui.theme.CrtCyan
import com.example.ui.theme.FogText
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PaperText
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidBlack

@Composable
fun MenuScreen(
    language: AppLanguage,
    scanlinesEnabled: Boolean,
    save: GameSaveEntity?,
    gamepadsConnected: Int,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onCoopLocal: () -> Unit,
    onTutorial: () -> Unit,
    onUpgrades: () -> Unit,
    onSettings: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val s = GameStrings.of(language)
    val hasSave = save != null && (save.activeNightProgress || save.currentNight > 1 || save.totalMoney > 0)

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        // Full-bleed atmospheric PS1 horror studio backdrop
        Image(
            painter = painterResource(id = R.drawable.img_menu_backdrop_1798017869919),
            contentDescription = s.appTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Left-side gradient scrim so typography pops effortlessly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to VoidBlack.copy(alpha = 0.92f),
                        0.48f to VoidBlack.copy(alpha = 0.72f),
                        1.0f to VoidBlack.copy(alpha = 0.25f)
                    )
                )
        )
        CrtOverlay(scanlinesEnabled = scanlinesEnabled, horrorIntensity = 0.22f)

        // Safe-area horizontal layout
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Title & Action Stack
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header metadata strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveBadge(label = s.liveTag, isLive = true)
                    Surface(
                        color = CrtCharcoal.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, CrtBorder)
                    ) {
                        Text(
                            text = s.offlineBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = FogText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Title Hero
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = s.appTitle,
                        style = MaterialTheme.typography.displayLarge,
                        color = PaperText
                    )
                    Text(
                        text = s.appSubtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TungstenAmber
                    )
                }

                // Primary + Secondary buttons (compact 2-column grid for landscape phone)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (hasSave) {
                            RetroPrimaryButton(
                                text = "${s.continueGame} · N${save?.currentNight ?: 1}",
                                icon = Icons.Default.PlayArrow,
                                onClick = onContinue,
                                testTag = "menu_continue_btn",
                                accentColor = LiveCrimson,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            RetroPrimaryButton(
                                text = s.newGame,
                                icon = Icons.Default.Videocam,
                                onClick = onNewGame,
                                testTag = "menu_new_game_btn",
                                accentColor = LiveCrimson,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        RetroPrimaryButton(
                            text = s.coopLocal,
                            icon = Icons.Default.Group,
                            onClick = onCoopLocal,
                            testTag = "menu_coop_btn",
                            accentColor = CrtCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasSave) {
                            RetroSecondaryButton(
                                text = s.newGame,
                                icon = Icons.Default.Videocam,
                                onClick = onNewGame,
                                testTag = "menu_new_game_secondary_btn",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        RetroSecondaryButton(
                            text = s.tutorial,
                            icon = Icons.Default.School,
                            onClick = onTutorial,
                            testTag = "menu_tutorial_btn",
                            modifier = Modifier.weight(1f)
                        )
                        RetroSecondaryButton(
                            text = s.upgrades,
                            icon = Icons.Default.Build,
                            onClick = onUpgrades,
                            testTag = "menu_upgrades_btn",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.width(18.dp))

            // Right corner compact utility column (Language, Settings, Bank, Gamepad badge)
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onToggleLanguage,
                        color = CrtCharcoal.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, CrtCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("menu_lang_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = CrtCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (language == AppLanguage.ES) "ES / EN" else "EN / ES",
                                style = MaterialTheme.typography.labelLarge,
                                color = PaperText
                            )
                        }
                    }

                    Surface(
                        onClick = onSettings,
                        color = CrtCharcoal.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, CrtBorder),
                        modifier = Modifier.testTag("menu_settings_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = s.settings, tint = PaperText, modifier = Modifier.size(18.dp))
                            Text(
                                text = s.settings,
                                style = MaterialTheme.typography.labelLarge,
                                color = PaperText
                            )
                        }
                    }
                }

                // Bottom-right compact status card
                Surface(
                    color = VoidBlack.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CrtBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "\$${save?.totalMoney ?: 0}  ·  ${s.nightLabel} ${save?.highestNight ?: 1}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TungstenAmber
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.Gamepad,
                                contentDescription = null,
                                tint = if (gamepadsConnected > 0) CrtCyan else FogText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (gamepadsConnected > 0) "$gamepadsConnected ${s.gamepadConnected}" else s.gamepadNone,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (gamepadsConnected > 0) CrtCyan else FogText
                            )
                        }
                    }
                }
            }
        }
    }
}
