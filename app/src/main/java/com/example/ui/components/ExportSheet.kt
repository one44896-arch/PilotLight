package com.example.ui.components

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExportFormat
import com.example.data.ExportReportDocument
import com.example.data.ReportExporter
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PilotThemeExtras
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch

private const val TAG = "ExportReportSheet"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    document: ExportReportDocument,
    initialFormat: ExportFormat = ExportFormat.PDF,
    onDismiss: () -> Unit,
    onResultToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = PilotThemeExtras.colors
    val isArabic = document.isArabic

    var selectedFormat by remember(initialFormat) { mutableStateOf(initialFormat) }
    var busy by remember { mutableStateOf(false) }

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(selectedFormat.mimeType)
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            try {
                ReportExporter.writeToUri(context, uri, document, selectedFormat)
                onResultToast(
                    if (isArabic) "تم حفظ التقرير بنجاح (${selectedFormat.name})"
                    else "Report saved successfully (${selectedFormat.name})"
                )
                onDismiss()
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving report to URI", e)
                onResultToast(
                    if (isArabic) "تعذر حفظ الملف: ${e.localizedMessage}"
                    else "Failed to save file: ${e.localizedMessage}"
                )
            } finally {
                busy = false
            }
        }
    }

    ModalBottomSheet(onDismissRequest = { if (!busy) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = if (isArabic) "تصدير التقرير" else "Export Report",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${document.title} • ${document.rows.size} ${if (isArabic) "صف" else "rows"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Summary Preview Strip
            if (document.summaryCards.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    document.summaryCards.take(3).forEach { (label, valText) ->
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                Text(valText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Format Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FormatOptionCard(
                    title = "PDF",
                    subtitle = if (isArabic) "تقرير منسّق للطباعة" else "Executive styled",
                    icon = Icons.Outlined.PictureAsPdf,
                    selected = selectedFormat == ExportFormat.PDF,
                    accentColor = CrimsonPrimary,
                    onClick = { if (!busy) selectedFormat = ExportFormat.PDF },
                    modifier = Modifier.weight(1f).testTag("export_format_pdf")
                )
                FormatOptionCard(
                    title = "CSV",
                    subtitle = if (isArabic) "جدول متوافق مع Excel" else "Excel spreadsheet",
                    icon = Icons.Outlined.Description,
                    selected = selectedFormat == ExportFormat.CSV,
                    accentColor = if (colors.isDark) Color(0xFF60A5FA) else NavyPrimary,
                    onClick = { if (!busy) selectedFormat = ExportFormat.CSV },
                    modifier = Modifier.weight(1f).testTag("export_format_csv")
                )
            }

            // Primary Actions: Share & Save to Device
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        try {
                            val file = ReportExporter.exportToCacheFile(context, document, selectedFormat)
                            ReportExporter.shareFile(
                                context,
                                file,
                                selectedFormat.mimeType,
                                if (isArabic) "مشاركة التقرير" else "Share Report"
                            )
                            onResultToast(
                                if (isArabic) "تم تجهيز الملف للمشاركة" else "File ready to share"
                            )
                            onDismiss()
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed exporting report for share", e)
                            onResultToast(e.localizedMessage ?: "Export failed")
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_share_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                } else {
                    Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isArabic) "مشاركة ${selectedFormat.name}" else "Share ${selectedFormat.name}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedButton(
                onClick = {
                    if (!busy) {
                        saveLauncher.launch("${document.fileBaseName}.${selectedFormat.extension}")
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_save_device_button")
            ) {
                Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isArabic) "حفظ في الجهاز (${selectedFormat.name})" else "Save to Device (${selectedFormat.name})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun FormatOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else PilotThemeExtras.colors.cardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = if (selected) 0.22f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accentColor, modifier = Modifier.size(20.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
