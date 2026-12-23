package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.GameSettings
import com.example.localization.GameStrings
import com.example.ui.components.CrtOverlay
import com.example.ui.components.RetroSecondaryButton
import com.example.ui.theme.CrtBorder
import com.example.ui.theme.CrtCharcoal
import com.example.ui.theme.CrtCyan
import com.example.ui.theme.CrtSlate
import com.example.ui.theme.FogText
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PaperText
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidBlack

@Composable
fun SettingsScreen(
    settings: GameSettings,
    gamepadsConnected: Int,
    onUpdateSettings: (GameSettings) -> Unit,
    onClearSave: () -> Unit,
    onBack: () -> Unit
) {
    val s = GameStrings.of(settings.language)
    var confirmClear by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        CrtOverlay(scanlinesEnabled = settings.crtScanlines)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RetroSecondaryButton(
                        text = s.back,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        testTag = "settings_back_btn"
                    )
                    Text(
                        text = s.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PaperText
                    )
                }

                // Language selector pill
                Surface(
                    onClick = {
                        val next = if (settings.language == AppLanguage.ES) AppLanguage.EN else AppLanguage.ES
                        onUpdateSettings(settings.copy(language = next))
                    },
                    color = CrtSlate,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CrtCyan),
                    modifier = Modifier.testTag("settings_lang_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = CrtCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${s.languageLabel}: ${if (settings.language == AppLanguage.ES) "ESPAÑOL" else "ENGLISH"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = PaperText
                        )
                    }
                }
            }

            // Two-column landscape settings grid
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left column: Video & Performance Mode 60 FPS
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingToggleCard(
                        title = s.perfModeLabel,
                        subtitle = s.perfModeDesc,
                        checked = settings.performanceMode60Fps,
                        accent = TungstenAmber,
                        icon = { Icon(Icons.Default.Speed, contentDescription = null, tint = TungstenAmber) },
                        testTag = "toggle_perf_60fps",
                        onToggle = { onUpdateSettings(settings.copy(performanceMode60Fps = it)) }
                    )

                    SettingToggleCard(
                        title = s.jitterLabel,
                        subtitle = "PlayStation 1 (32-bit)",
                        checked = settings.ps1VertexJitter,
                        accent = CrtCyan,
                        testTag = "toggle_ps1_jitter",
                        onToggle = { onUpdateSettings(settings.copy(ps1VertexJitter = it)) }
                    )

                    SettingToggleCard(
                        title = s.scanlinesLabel,
                        subtitle = "CRT / VHS",
                        checked = settings.crtScanlines,
                        accent = CrtCyan,
                        testTag = "toggle_crt_scanlines",
                        onToggle = { onUpdateSettings(settings.copy(crtScanlines = it)) }
                    )

                    SettingToggleCard(
                        title = s.invertYLabel,
                        subtitle = "",
                        checked = settings.invertY,
                        accent = CrtCyan,
                        testTag = "toggle_invert_y",
                        onToggle = { onUpdateSettings(settings.copy(invertY = it)) }
                    )
                }

                // Right column: Audio, Sensitivity, Gamepad & Reset
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingSliderCard(
                        label = s.musicVolLabel,
                        value = settings.musicVolume,
                        valueText = "${(settings.musicVolume * 100).toInt()}%",
                        onValueChange = { onUpdateSettings(settings.copy(musicVolume = it)) }
                    )
                    SettingSliderCard(
                        label = s.sfxVolLabel,
                        value = settings.sfxVolume,
                        valueText = "${(settings.sfxVolume * 100).toInt()}%",
                        onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) }
                    )
                    SettingSliderCard(
                        label = s.sensLabel,
                        value = settings.lookSensitivity,
                        valueRange = 0.4f..2.0f,
                        valueText = "%.1fx".format(settings.lookSensitivity),
                        onValueChange = { onUpdateSettings(settings.copy(lookSensitivity = it)) }
                    )

                    // Gamepad status
                    Surface(
                        color = CrtCharcoal,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CrtBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Gamepad, contentDescription = null, tint = CrtCyan)
                                Text(s.gamepadLabel, style = MaterialTheme.typography.titleMedium, color = PaperText)
                            }
                            Text(
                                text = if (gamepadsConnected > 0) "$gamepadsConnected ${s.gamepadConnected}" else s.gamepadNone,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (gamepadsConnected > 0) CrtCyan else FogText
                            )
                        }
                    }

                    // Local save reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!confirmClear) {
                            Button(
                                onClick = { confirmClear = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CrtSlate, contentColor = LiveCrimson),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth().testTag("clear_save_btn")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  ${s.clearSaveBtn}", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = {
                                    onClearSave()
                                    confirmClear = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = PaperText),
                                modifier = Modifier.weight(1f).testTag("clear_save_confirm_btn")
                            ) {
                                Text(s.clearSaveConfirm, style = MaterialTheme.typography.labelLarge)
                            }
                            RetroSecondaryButton(
                                text = s.clearSaveCancel,
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                onClick = { confirmClear = false },
                                testTag = "clear_save_cancel_btn",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    testTag: String,
    icon: (@Composable () -> Unit)? = null,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        color = CrtCharcoal,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (checked) accent.copy(alpha = 0.6f) else CrtBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                icon?.invoke()
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = PaperText)
                    if (subtitle.isNotBlank()) {
                        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = FogText)
                    }
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = VoidBlack),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun SettingSliderCard(
    label: String,
    value: Float,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit
) {
    Surface(
        color = CrtCharcoal,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, CrtBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = PaperText)
                Text(valueText, style = MaterialTheme.typography.labelMedium, color = TungstenAmber)
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(thumbColor = CrtCyan, activeTrackColor = CrtCyan)
            )
        }
    }
}
