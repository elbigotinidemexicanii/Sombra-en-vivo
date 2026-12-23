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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.GameSaveEntity
import com.example.localization.GameStrings
import com.example.model.UpgradeType
import com.example.ui.components.CrtOverlay
import com.example.ui.components.RetroPrimaryButton
import com.example.ui.components.RetroSecondaryButton
import com.example.ui.theme.CrtBorder
import com.example.ui.theme.CrtCharcoal
import com.example.ui.theme.CrtCyan
import com.example.ui.theme.FogText
import com.example.ui.theme.PaperText
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.TungstenAmber
import com.example.ui.theme.VoidBlack

@Composable
fun UpgradesScreen(
    language: AppLanguage,
    scanlinesEnabled: Boolean,
    save: GameSaveEntity?,
    onBuy: (UpgradeType) -> Unit,
    onBack: () -> Unit
) {
    val s = GameStrings.of(language)
    val bank = save?.totalMoney ?: 0

    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
        CrtOverlay(scanlinesEnabled = scanlinesEnabled)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RetroSecondaryButton(
                        text = s.back,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack,
                        testTag = "upgrades_back_btn"
                    )
                    Text(s.upgradesTitle, style = MaterialTheme.typography.headlineMedium, color = PaperText)
                }

                Surface(
                    color = CrtCharcoal,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, TungstenAmber)
                ) {
                    Text(
                        text = "${s.bankLabel}: \$$bank",
                        style = MaterialTheme.typography.titleMedium,
                        color = TungstenAmber,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // 2x2 upgrade grid ideal for horizontal phone
            val types = UpgradeType.entries
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (rowIdx in 0..1) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (colIdx in 0..1) {
                            val type = types[rowIdx * 2 + colIdx]
                            val level = when (type) {
                                UpgradeType.RING_LIGHT -> save?.ringLightLevel ?: 0
                                UpgradeType.NIGHTLIGHT -> save?.nightlightLevel ?: 0
                                UpgradeType.DUAL_MIC -> save?.microphoneLevel ?: 0
                                UpgradeType.DOOR_LATCH -> save?.doorLatchLevel ?: 0
                            }
                            val maxed = level >= type.maxLevel
                            val cost = type.costForNextLevel(level)
                            val canAfford = !maxed && bank >= cost
                            val icon = when (type) {
                                UpgradeType.RING_LIGHT -> Icons.Default.FlashlightOn
                                UpgradeType.NIGHTLIGHT -> Icons.Default.LightMode
                                UpgradeType.DUAL_MIC -> Icons.Default.Mic
                                UpgradeType.DOOR_LATCH -> Icons.Default.DoorFront
                            }

                            Surface(
                                color = CrtCharcoal,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (canAfford) CrtCyan.copy(alpha = 0.7f) else CrtBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(icon, contentDescription = null, tint = TungstenAmber)
                                            Text(s.upgradeName(type), style = MaterialTheme.typography.titleMedium, color = PaperText)
                                        }
                                        Text(
                                            text = "${s.levelLabel} $level/${type.maxLevel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (maxed) SafeEmerald else CrtCyan
                                        )
                                    }

                                    Text(
                                        text = s.upgradeDesc(type),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = FogText
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        if (maxed) {
                                            Text(s.maxedLabel, style = MaterialTheme.typography.labelLarge, color = SafeEmerald)
                                        } else {
                                            RetroPrimaryButton(
                                                text = "${s.buyLabel} · \$$cost",
                                                icon = Icons.Default.ShoppingCart,
                                                onClick = { if (canAfford) onBuy(type) },
                                                testTag = "buy_${type.name.lowercase()}",
                                                accentColor = if (canAfford) CrtCyan else CrtBorder
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
