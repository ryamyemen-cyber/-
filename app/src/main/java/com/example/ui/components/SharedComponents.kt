package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.OnEmeraldGreenContainer
import com.example.ui.theme.OnWarningAmberContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

fun bi(isArabic: Boolean, ar: String, en: String): String = if (isArabic) ar else en

/**
 * Mandatory Persistent Educational Disclaimer Banner (FDA Jan 2026 Non-Device CDS & EU AI Act Art. 50).
 */
@Composable
fun EducationalDisclaimerBanner(
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("educational_disclaimer_banner"),
        shape = RoundedCornerShape(12.dp),
        color = WarningAmberContainer,
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = bi(isArabic, "تنبيه تعليمي", "Educational notice"),
                tint = WarningAmber,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Text(
                text = bi(
                    isArabic,
                    "للتعليم والمراجعة والمرجعية الصيدلانية فقط — لا يُعد تشخيصاً أو وصفاً طبياً ولا يغني عن الطبيب أو البروتوكولات المعتمدة. لا تُدخل بيانات مرضى حقيقية (Zero-PHI).",
                    "Educational & Pharmacy Reference Tool ONLY — NOT a medical device, diagnosis, or prescription directive. Do not enter real patient identifiers (Zero-PHI)."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = OnWarningAmberContainer
            )
        }
    }
}

@Composable
fun OfflineStatusPill(
    isOnline: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isOnline) EmeraldGreenContainer else WarningAmberContainer
    val fg = if (isOnline) OnEmeraldGreenContainer else OnWarningAmberContainer
    val dot = if (isOnline) EmeraldGreen else WarningAmber
    Surface(
        modifier = modifier.testTag("offline_status_pill"),
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Icon(
                imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                contentDescription = bi(isArabic, "حالة الاتصال", "Connection status"),
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isOnline) {
                    bi(isArabic, "متصل", "Online")
                } else {
                    bi(isArabic, "أوفلاين", "Offline")
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun LanguageToggleChip(
    isArabic: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onToggle,
        modifier = modifier.testTag("language_toggle_button"),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Icon(
            imageVector = Icons.Default.Language,
            contentDescription = bi(isArabic, "تغيير اللغة", "Switch language"),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (isArabic) "EN" else "عربي",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ReportErrorDialog(
    isArabic: Boolean,
    questionId: String,
    reportType: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.ReportProblem,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = if (reportType == "AI_FLAG") {
                    bi(isArabic, "الإبلاغ عن رد الذكاء الاصطناعي", "Flag AI Tutor Response")
                } else {
                    bi(isArabic, "الإبلاغ عن خطأ علمي ($questionId)", "Report Scientific Error ($questionId)")
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = bi(
                        isArabic,
                        "أوضح الملاحظة العلمية أو المرجع المحدث (يُحفظ أوفلاين ويُرسل تلقائياً عند توفر الاتصال):",
                        "Describe the scientific issue or updated guideline citation (saved offline and auto-synced when online):"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_error_input"),
                    minLines = 3,
                    maxLines = 5,
                    placeholder = {
                        Text(bi(isArabic, "مثال: الجرعة المحدثة وفق إرشادات 2026...", "e.g. Updated dose per 2026 guideline..."))
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(details)
                    onDismiss()
                },
                enabled = details.trim().length >= 3,
                modifier = Modifier.testTag("submit_error_report_button")
            ) {
                Text(bi(isArabic, "إرسال البلاغ", "Submit Report"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(isArabic, "إلغاء", "Cancel"))
            }
        }
    )
}
