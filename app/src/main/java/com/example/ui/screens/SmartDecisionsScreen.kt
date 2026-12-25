package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Recommend
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.core.formatCurrency
import com.example.ui.BusinessUiSnapshot
import com.example.ui.DecisionUiState
import com.example.ui.components.PilotCard
import com.example.ui.components.PilotHeroGradientBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite

@Composable
fun SmartDecisionsScreen(
    snapshot: BusinessUiSnapshot,
    decisionState: DecisionUiState,
    onAnalyze: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val m = snapshot.metrics
    val currency = snapshot.business?.currency ?: "SAR"
    val hidden = snapshot.prefs.hideAmounts

    var question by remember { mutableStateOf("") }

    val presets = remember(s.isArabic) {
        if (s.isArabic) {
            listOf(
                "هل يجب أن أتوسع وأفتح فرعاً جديداً؟",
                "هل أشتري مخزوناً إضافياً الآن؟",
                "هل أرفع أسعار المنتجات أم أخفضها؟",
                "هل أشتري معدات جديدة للمشروع؟",
                "هل يمكنني توظيف موظف إضافي؟"
            )
        } else {
            listOf(
                "Should I expand my business right now?",
                "Should I purchase additional inventory?",
                "Should I increase or decrease product prices?",
                "Should I purchase new equipment?",
                "Should I hire another employee?"
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PilotHeroGradientBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Psychology, null, tint = PureWhite, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(s.decisionsTitle, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = PureWhite)
                        Text(s.decisionsSubtitle, style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.78f))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat(s.cashBalance, formatCurrency(m.availableCashBalance, currency, hidden), Modifier.weight(1f))
                    MiniStat(s.netProfit, formatCurrency(m.netProfit, currency, hidden), Modifier.weight(1f))
                    MiniStat(s.customerReceivables, formatCurrency(m.customerReceivables, currency, hidden), Modifier.weight(1f))
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    Surface(
                        onClick = { question = preset },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(preset, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item {
            PilotCard {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text(s.decisionQuestionHint) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("decision_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { if (question.isNotBlank()) onAnalyze(question) },
                    enabled = question.isNotBlank() && decisionState !is DecisionUiState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("decision_analyze_button")
                ) {
                    if (decisionState is DecisionUiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(s.analyzeDecision)
                }
            }
        }

        when (decisionState) {
            is DecisionUiState.Error -> {
                item {
                    PilotCard(containerColor = colors.lossBg, borderColor = colors.loss.copy(alpha = 0.4f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ErrorOutline, null, tint = colors.loss)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(decisionState.message, style = MaterialTheme.typography.bodySmall, color = colors.loss)
                        }
                    }
                }
            }
            is DecisionUiState.Success -> {
                val res = decisionState.result
                item {
                    PilotCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(res.headline, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusBadge(res.priorityLevel, colors.warning, colors.warningBg)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(res.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item { DecisionListCard(s.benefits, res.benefits, Icons.Outlined.CheckCircle, colors.profit, colors.profitBg) }
                item { DecisionListCard(s.risks, res.risks, Icons.Outlined.WarningAmber, colors.loss, colors.lossBg) }
                item { DecisionListCard(s.financialConsiderations, res.financialConsiderations, Icons.Outlined.AccountBalance, colors.info, colors.infoBg) }
                item {
                    PilotCard(containerColor = colors.profitBg.copy(alpha = 0.55f), borderColor = colors.profit.copy(alpha = 0.35f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Recommend, null, tint = colors.profit)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.recommendation, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.profit)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(res.recommendation, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (res.factsVsAssumptions.isNotBlank()) {
                    item {
                        PilotCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(res.factsVsAssumptions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            else -> {}
        }

        item {
            Text(
                text = s.disclaimerNoGuarantee,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = PureWhite.copy(alpha = 0.1f)) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f), maxLines = 1)
            Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PureWhite, maxLines = 1)
        }
    }
}

@Composable
private fun DecisionListCard(title: String, items: List<String>, icon: ImageVector, fg: Color, bg: Color) {
    if (items.isEmpty()) return
    PilotCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(30.dp).background(bg, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = fg)
        }
        Spacer(modifier = Modifier.height(8.dp))
        items.forEach { line ->
            Text("• $line", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
}
