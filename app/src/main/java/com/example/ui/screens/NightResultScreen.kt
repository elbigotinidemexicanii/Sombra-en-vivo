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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.localization.GameStrings
import com.example.model.NightResultState
import com.example.ui.components.CrtOverlay
import com.example.ui.components.RetroPrimaryButton
import com.example.ui.components.RetroSecondaryButton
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
fun NightResultScreen(
    language: AppLanguage,
    scanlinesEnabled: Boolean,
    result: NightResultState,
    onNextOrRetry: () -> Unit,
    onUpgrades: () -> Unit,
    onMenu: () -> Unit
) {
    val s = GameStrings.of(language)
    val accent = if (result.survived) SafeEmerald else LiveCrimson

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
        contentAlignment = Alignment.Center
    ) {
        CrtOverlay(
            scanlinesEnabled = scanlinesEnabled,
            horrorIntensity = if (result.survived) 0f else 0.75f
        )

        Surface(
            color = CrtCharcoal.copy(alpha = 0.94f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.5.dp, accent),
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 520.dp)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (result.survived) s.resultSurvivedTitle else s.resultFailedTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent
                )

                if (!result.survived) {
                    Text(
                        text = if (result.failReasonKey == "hija") s.failHija else s.failShadow,
                        style = MaterialTheme.typography.bodyLarge,
                        color = FogText
                    )
                }

                // Stat rows
                Surface(
                    color = VoidBlack.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CrtBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatLine(s.nightLabel, "${result.nightNumber}", PaperText)
                        StatLine(s.resultEarned, "\$${result.earnedMoney}", TungstenAmber)
                        StatLine(s.resultGoal, "\$${result.goalMoney}", if (result.earnedMoney >= result.goalMoney) SafeEmerald else FogText)
                        if (result.goalMetBonus > 0) {
                            StatLine(s.resultBonus, "+\$${result.goalMetBonus}", SafeEmerald)
                        }
                        StatLine(s.resultShadows, "${result.shadowsBanished}", CrtCyan)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RetroPrimaryButton(
                        text = if (result.survived) s.nextNightBtn else s.retryBtn,
                        icon = if (result.survived) Icons.Default.PlayArrow else Icons.Default.Refresh,
                        onClick = onNextOrRetry,
                        testTag = "result_primary_btn",
                        accentColor = if (result.survived) CrtCyan else LiveCrimson,
                        modifier = Modifier.weight(1f)
                    )
                    RetroSecondaryButton(
                        text = s.upgrades,
                        icon = Icons.Default.Build,
                        onClick = onUpgrades,
                        testTag = "result_upgrades_btn"
                    )
                    RetroSecondaryButton(
                        text = s.mainMenu,
                        icon = Icons.Default.Home,
                        onClick = onMenu,
                        testTag = "result_menu_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FogText)
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor)
    }
}
