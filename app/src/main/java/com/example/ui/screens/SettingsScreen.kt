package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.BusinessProfile
import com.example.ui.BusinessUiSnapshot
import com.example.ui.components.PilotCard
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.PilotThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    snapshot: BusinessUiSnapshot,
    onToggleArabic: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onTogglePrivacy: (Boolean) -> Unit,
    onSaveBusiness: (BusinessProfile) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onLoadDemo: () -> Unit,
    onResetData: () -> Unit,
    onLogout: () -> Unit
) {
    val s = LocalAppStrings.current
    val colors = PilotThemeExtras.colors
    val biz = snapshot.business
    var showEditBiz by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Business profile card
        item {
            PilotCard(onClick = { if (biz != null) showEditBiz = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Storefront, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(biz?.name ?: s.businessProfile, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("${biz?.businessType ?: ""} • ${biz?.currency ?: "SAR"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { if (biz != null) showEditBiz = true }) { Text(s.edit) }
                }
            }
        }

        // Appearance & Language
        item {
            PilotCard {
                SettingToggleRow(
                    icon = Icons.Outlined.Language,
                    title = s.language,
                    subtitle = if (snapshot.prefs.isArabic) "العربية (RTL)" else "English (LTR)",
                    checked = snapshot.prefs.isArabic,
                    onCheckedChange = onToggleArabic,
                    tag = "settings_language_switch"
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SettingToggleRow(
                    icon = Icons.Outlined.DarkMode,
                    title = s.darkMode,
                    subtitle = if (snapshot.prefs.isDarkMode) "ON" else "OFF",
                    checked = snapshot.prefs.isDarkMode,
                    onCheckedChange = onToggleDarkMode,
                    tag = "settings_darkmode_switch"
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SettingToggleRow(
                    icon = Icons.Outlined.VisibilityOff,
                    title = s.privacyMode,
                    subtitle = s.hideAmounts,
                    checked = snapshot.prefs.hideAmounts,
                    onCheckedChange = onTogglePrivacy,
                    tag = "settings_privacy_switch"
                )
            }
        }

        // Backup & Data
        item {
            PilotCard {
                Text(s.backupRestore, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onExportBackup, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Backup, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.exportBackup)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.Restore, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.restoreBackup)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onLoadDemo, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.loadDemoData)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.loss)
                ) {
                    Icon(Icons.Outlined.DeleteForever, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.resetAllData)
                }
            }
        }

        // Logout
        item {
            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.logout)
            }
        }
    }

    if (showEditBiz && biz != null) {
        var name by remember { mutableStateOf(biz.name) }
        var type by remember { mutableStateOf(biz.businessType) }
        var curr by remember { mutableStateOf(biz.currency) }
        var expanded by remember { mutableStateOf(false) }
        val currencies = listOf("SAR", "EGP", "AED", "USD", "EUR", "KWD", "QAR", "JOD", "MAD")

        AlertDialog(
            onDismissRequest = { showEditBiz = false },
            title = { Text(s.businessProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.businessName) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text(s.businessType) }, modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = curr,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(s.currency) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor()
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            currencies.forEach { c ->
                                DropdownMenuItem(text = { Text(c) }, onClick = { curr = c; expanded = false })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBusiness(biz.copy(name = name.trim().ifBlank { biz.name }, businessType = type.trim(), currency = curr))
                        showEditBiz = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) { Text(s.save) }
            },
            dismissButton = { TextButton(onClick = { showEditBiz = false }) { Text(s.cancel) } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(s.resetAllData) },
            text = { Text(if (s.isArabic) "هل أنت متأكد من حذف جميع الفواتير والمنتجات والمصروفات؟" else "Are you sure you want to delete all invoices, products, and expenses?") },
            confirmButton = {
                Button(
                    onClick = { onResetData(); showResetConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) { Text(s.confirm) }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}
