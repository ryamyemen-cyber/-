package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CalcAccuracyEntity
import com.example.data.local.FsrsCardEntity
import com.example.data.local.UserPrefsState
import com.example.domain.ExamTracks
import com.example.domain.UserRole
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.ClinicalTeal
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.MedicalNavy
import com.example.ui.theme.MedicalNavyLight
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    prefs: UserPrefsState,
    userDisplayName: String,
    isOnline: Boolean,
    isSyncing: Boolean,
    totalQuestions: Int,
    fsrsCards: List<FsrsCardEntity>,
    calcAccuracies: List<CalcAccuracyEntity>,
    onSelectRole: (UserRole) -> Unit,
    onSelectTrack: (String) -> Unit,
    onSyncNow: () -> Unit,
    onNavigateToTab: (Int) -> Unit,
    onOpenAiTutor: () -> Unit
) {
    val isArabic = prefs.isArabic
    val activeTrack = ExamTracks.byCode(prefs.selectedTrack)
    val now = System.currentTimeMillis()
    val totalAttempts = fsrsCards.sumOf { it.totalAttempts }
    val totalCorrect = fsrsCards.sumOf { it.correctAttempts }
    val accuracyPct = if (totalAttempts > 0) (totalCorrect * 100) / totalAttempts else 0
    val dueToday = fsrsCards.count { (it.dueEpochMs in 1L..now) || it.isMistake }
    val calcAttempts = calcAccuracies.sumOf { it.attempts }
    val calcCorrect = calcAccuracies.sumOf { it.correctCount }
    val calcPct = if (calcAttempts > 0) (calcCorrect * 100) / calcAttempts else 0

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Readiness Header Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(MedicalNavy, MedicalNavyLight, PrimaryBlue)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bi(
                                        isArabic,
                                        "أهلاً د. ${userDisplayName.ifBlank { "صيدلي" }}",
                                        "Welcome, Dr. ${userDisplayName.ifBlank { "Pharmacist" }}"
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = bi(isArabic, activeTrack.nameAr, activeTrack.nameEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (prefs.isProActive) EmeraldGreen else Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (prefs.isProActive) "PRO · ${prefs.proPlan}" else bi(isArabic, "مجاني", "FREE"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // 4 KPI Metrics Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroKpiTile(
                                label = bi(isArabic, "دقة البنك", "QBank"),
                                value = "$accuracyPct%",
                                modifier = Modifier.weight(1f)
                            )
                            HeroKpiTile(
                                label = bi(isArabic, "مستحق اليوم", "Due FSRS"),
                                value = "$dueToday",
                                modifier = Modifier.weight(1f)
                            )
                            HeroKpiTile(
                                label = bi(isArabic, "الحسابات", "Calc Lab"),
                                value = "$calcPct%",
                                modifier = Modifier.weight(1f)
                            )
                            HeroKpiTile(
                                label = bi(isArabic, "سلسلة", "Streak"),
                                value = "${prefs.streakDays}d",
                                icon = Icons.Default.LocalFireDepartment,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Quick Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNavigateToTab(1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_start_qbank_button")
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(bi(isArabic, "ابدأ التدريب", "Practice QBank"))
                            }
                            OutlinedButton(
                                onClick = onOpenAiTutor,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("home_open_ai_tutor_button"),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(bi(isArabic, "الرفيق الذكي", "AI Companion"), color = Color.White)
                            }
                        }
                    }
                }
            }

            // Role Selector (4 Pharmacy Roles)
            item {
                Text(
                    text = bi(isArabic, "اختر مسارك المهني (4 أدوار)", "Select Your Role (4 Pharmacy Tracks)"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserRole.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { role ->
                                val selected = prefs.role == role
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 84.dp)
                                        .clickable { onSelectRole(role) }
                                        .testTag("role_card_${role.code.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        }
                                    ),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = bi(isArabic, role.labelAr, role.labelEn),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = bi(isArabic, role.subtitleAr, role.subtitleEn),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Exam Track Selector (All 13 2026-2027 Licensure Tracks)
            item {
                Text(
                    text = bi(isArabic, "مسار اختبار المزاولة (13 اختباراً معتمداً)", "Licensure Exam Track (13 Verified Presets)"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ExamTracks.all, key = { it.code }) { track ->
                        FilterChip(
                            selected = track.code == prefs.selectedTrack,
                            onClick = { onSelectTrack(track.code) },
                            label = {
                                Text(bi(isArabic, track.nameAr, track.nameEn))
                            },
                            modifier = Modifier.testTag("track_chip_${track.code.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Blueprint Summary Card for Active Track
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = ClinicalTeal, modifier = Modifier.size(20.dp))
                            Text(
                                text = bi(isArabic, activeTrack.authorityAr, activeTrack.authorityEn),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = bi(isArabic, activeTrack.blueprintSummaryAr, activeTrack.blueprintSummaryEn),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (activeTrack.specialNoteEn.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = bi(isArabic, activeTrack.specialNoteAr, activeTrack.specialNoteEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Modules Launcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickModuleCard(
                        title = bi(isArabic, "مختبر الحسابات", "Calc Lab"),
                        subtitle = bi(isArabic, "10 مولّدات أوفلاين", "10 Offline Topics"),
                        icon = Icons.Default.Calculate,
                        accent = PrimaryBlue,
                        onClick = { onNavigateToTab(2) },
                        modifier = Modifier.weight(1f).testTag("home_jump_calc")
                    )
                    QuickModuleCard(
                        title = bi(isArabic, "مراجعة FSRS-6", "FSRS-6 Review"),
                        subtitle = bi(isArabic, "$dueToday بطاقة مستحقة", "$dueToday Due Cards"),
                        icon = Icons.Default.Replay,
                        accent = EmeraldGreen,
                        onClick = { onNavigateToTab(3) },
                        modifier = Modifier.weight(1f).testTag("home_jump_fsrs")
                    )
                    QuickModuleCard(
                        title = bi(isArabic, "الأدوات السريرية", "Clinical Tools"),
                        subtitle = bi(isArabic, "40 دواء + FEFO", "40 Drugs + FEFO"),
                        icon = Icons.Default.MedicalServices,
                        accent = ClinicalTeal,
                        onClick = { onNavigateToTab(4) },
                        modifier = Modifier.weight(1f).testTag("home_jump_tools")
                    )
                }
            }

            // Offline Pack & Ultra-Low-Read Manual Sync Card
            item {
                val syncLabel = if (prefs.lastSyncEpochMs > 0L) {
                    val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault())
                    fmt.format(Date(prefs.lastSyncEpochMs))
                } else {
                    bi(isArabic, "لم تتم المزامنة بعد", "Not synced yet")
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = bi(
                                    isArabic,
                                    "الحزمة المحلية جاهزة أوفلاين ($totalQuestions سؤالاً)",
                                    "Offline Pack Ready ($totalQuestions Verified MCQs)"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi(
                                    isArabic,
                                    "آخر مزامنة سحابية: $syncLabel",
                                    "Last cloud sync: $syncLabel"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onSyncNow,
                            enabled = !isSyncing && isOnline,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_sync_now_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(bi(isArabic, "مزامنة الآن", "Sync Now"))
                        }
                    }
                }
            }

            item {
                EducationalDisclaimerBanner(isArabic = isArabic)
            }
        }
    }
}

@Composable
private fun HeroKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun QuickModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
