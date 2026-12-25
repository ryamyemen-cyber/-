package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.config.PaymentConfig
import com.example.data.local.UserPrefsState
import com.example.ui.components.EducationalDisclaimerBanner
import com.example.ui.components.bi
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.net.URLEncoder

private enum class LegalDocType { NONE, PRIVACY, TERMS }

@Composable
fun SettingsMonetizationScreen(
    prefs: UserPrefsState,
    userDisplayName: String,
    userEmail: String,
    isAdmin: Boolean,
    isOnline: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onSyncNow: () -> Unit,
    onRedeemVoucher: (String) -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isArabic = prefs.isArabic
    val context = LocalContext.current
    var selectedTierId by remember { mutableStateOf("T1") }
    var voucherCode by remember { mutableStateOf("") }
    var activeLegalDoc by remember { mutableStateOf(LegalDocType.NONE) }

    if (activeLegalDoc != LegalDocType.NONE) {
        LegalDocumentScreen(
            isArabic = isArabic,
            isPrivacy = activeLegalDoc == LegalDocType.PRIVACY,
            onBack = { activeLegalDoc = LegalDocType.NONE }
        )
        return
    }

    val tier = PaymentConfig.pppTiers.firstOrNull { it.id == selectedTierId } ?: PaymentConfig.pppTiers.first()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = bi(isArabic, "رجوع", "Back"))
                    }
                    Text(
                        text = bi(isArabic, "الحساب، الاشتراك Pro والإعدادات", "Account, Pro & Settings"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Account & Sync Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(userDisplayName.ifBlank { "Pharmacist" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (prefs.isProActive) EmeraldGreenContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (prefs.isProActive) {
                                    bi(isArabic, "✓ اشتراك Pro مفعّل (${prefs.proPlan}) — يعمل أوفلاين", "✓ Pro Active (${prefs.proPlan}) — Works Offline")
                                } else {
                                    bi(isArabic, "الخطة الحالية: مجانية (5 استفسارات AI يومياً)", "Current Plan: FREE (5 AI Tutor queries/day)")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (prefs.isProActive) EmeraldGreen else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onSyncNow,
                                enabled = isOnline,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(bi(isArabic, "مزامنة الآن", "Sync Now"))
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(bi(isArabic, "خروج", "Sign Out"))
                            }
                        }
                    }
                }
            }

            // Protected Admin Panel Button (only shown to verified cloud admins / claims)
            if (isAdmin) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bi(isArabic, "لوحة تحكم المدير والمؤسس (Admin)", "Founder Admin Panel"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = bi(isArabic, "توليد أكواد التفعيل، مراجعة البلاغات، استيراد JSON، وفحص صحة النظام", "Voucher batches, error reports, JSON import & diagnostics"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = onOpenAdminPanel,
                                modifier = Modifier.testTag("open_admin_panel_button")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(bi(isArabic, "فتح", "Open"))
                            }
                        }
                    }
                }
            }

            // Preferences (Language & Dark Mode)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(bi(isArabic, "اللغة العربية (RTL) / English (LTR)", "Arabic (RTL) / English (LTR)"), style = MaterialTheme.typography.bodyLarge)
                            Switch(checked = prefs.isArabic, onCheckedChange = { onToggleLanguage() })
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.DarkMode, contentDescription = null)
                                Text(bi(isArabic, "الوضع الليلي (Dark Mode)", "Dark Mode"), style = MaterialTheme.typography.bodyLarge)
                            }
                            Switch(checked = prefs.darkTheme, onCheckedChange = { onToggleDarkTheme() })
                        }
                    }
                }
            }

            // Voucher Code Redemption Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = bi(isArabic, "تفعيل كود الاشتراك (Voucher Code)", "Redeem Activation Voucher Code"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedTextField(
                            value = voucherCode,
                            onValueChange = { voucherCode = it.uppercase() },
                            label = { Text("PHARM-XXXX-XXXX-XXXX") },
                            modifier = Modifier.fillMaxWidth().testTag("voucher_code_input"),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                onRedeemVoucher(voucherCode)
                                voucherCode = ""
                            },
                            enabled = voucherCode.trim().length >= 6,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("redeem_voucher_button")
                        ) {
                            Text(bi(isArabic, "تفعيل الاشتراك فوراً", "Activate Pro Immediately"))
                        }
                    }
                }
            }

            // PPP Paywall + Yemen Local Wallet Checkout
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = EmeraldGreen)
                            Text(
                                text = bi(isArabic, "باقات PharmaPath Pro (تسعير عادل حسب المنطقة PPP)", "PharmaPath Pro Plans (Regional PPP Pricing)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PaymentConfig.pppTiers, key = { it.id }) { t ->
                                FilterChip(
                                    selected = t.id == selectedTierId,
                                    onClick = { selectedTierId = t.id },
                                    label = { Text("${t.id}: ${bi(isArabic, t.regionAr.substringBefore("،"), t.regionEn.substringBefore(","))}") }
                                )
                            }
                        }

                        Text(
                            text = bi(isArabic, tier.titleAr, tier.titleEn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlanPriceTile(
                                title = bi(isArabic, "شهري", "Monthly"),
                                price = tier.monthlyUsd,
                                highlighted = false,
                                modifier = Modifier.weight(1f)
                            )
                            PlanPriceTile(
                                title = bi(isArabic, "باقة الاختبار 3 أشهر ★", "3-Mo Exam Pass ★"),
                                price = tier.examPass3mUsd,
                                highlighted = true,
                                modifier = Modifier.weight(1f)
                            )
                            PlanPriceTile(
                                title = bi(isArabic, "سنوي", "Annual"),
                                price = tier.annualUsd,
                                highlighted = false,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider()

                        // Yemen Local Wallet Checkout (guarded: disabled until real merchant data is configured)
                        Text(
                            text = bi(isArabic, "الدفع بالمحافظ المحلية في اليمن:", "Yemen Local Wallets:"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (PaymentConfig.isWhatsAppCheckoutEnabled()) {
                            PaymentConfig.yemenWallets.filter { it.isConfigured && it.accountValue.isNotBlank() }.forEach { wallet ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(bi(isArabic, wallet.nameAr, wallet.nameEn), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(wallet.accountValue, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily)
                                }
                            }

                            Button(
                                onClick = {
                                    val msg = "السلام عليكم، أرغب بتفعيل باقة PharmaPath Pro (${tier.id} - 3-Month Exam Pass).\nالحساب: $userEmail\nتم التحويل ومرفق صورة الإيصال."
                                    val url = "https://wa.me/${PaymentConfig.MERCHANT_WHATSAPP_NUMBER}?text=${URLEncoder.encode(msg, "UTF-8")}"
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("whatsapp_receipt_button")
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(bi(isArabic, "إرسال إيصال التحويل عبر واتساب لاستلام كود التفعيل", "Send Payment Receipt via WhatsApp"))
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().testTag("wallets_unconfigured_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = bi(
                                            isArabic,
                                            "الدفع المباشر عبر المحافظ المحلية غير مفعّل بعد في هذه النسخة.",
                                            "Direct local wallet payment is not yet activated in this release."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = bi(
                                            isArabic,
                                            "حفاظاً على أمان المستخدمين، تم تعطيل أرقام المحافظ التجريبية ورابط واتساب الدفع حتى اعتماد الحسابات التجارية الرسمية. يمكنك حالياً تفعيل اشتراكك عبر كود التفعيل (Voucher) أعلاه.",
                                            "For user safety, placeholder wallet numbers and WhatsApp checkout links are disabled until official merchant accounts are verified. You can activate Pro using a single-use Voucher Code above."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    PaymentConfig.yemenWallets.forEach { wallet ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                bi(isArabic, wallet.nameAr, wallet.nameEn),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                bi(isArabic, "قيد التجهيز", "Coming soon"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Legal & Compliance Links (Google Play Store Compliance)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { activeLegalDoc = LegalDocType.PRIVACY },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("privacy_policy_button")
                    ) {
                        Icon(Icons.Default.Policy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(bi(isArabic, "سياسة الخصوصية", "Privacy Policy"))
                    }
                    OutlinedButton(
                        onClick = { activeLegalDoc = LegalDocType.TERMS },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("terms_disclaimer_button")
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(bi(isArabic, "الشروط والإخلاء الطبي", "Terms & Disclaimer"))
                    }
                }
            }

            item { EducationalDisclaimerBanner(isArabic = isArabic) }
        }
    }
}

@Composable
private fun PlanPriceTile(
    title: String,
    price: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = if (highlighted) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            Text(price, style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LegalDocumentScreen(
    isArabic: Boolean,
    isPrivacy: Boolean,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = bi(isArabic, "رجوع", "Back"))
            }
            Text(
                text = if (isPrivacy) {
                    bi(isArabic, "سياسة الخصوصية وحماية البيانات (Zero-PHI)", "Privacy Policy & Zero-PHI Commitment")
                } else {
                    bi(isArabic, "شروط الاستخدام وإخلاء المسؤولية الطبية", "Terms of Use & Medical Disclaimer")
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        val bodyText = if (isPrivacy) {
            bi(
                isArabic,
                """
                1. مبدأ عدم جمع بيانات المرضى (Zero-PHI): تطبيق الأدهم فارما (PharmaPath) مصمم حصرياً للتعليم الصيدلاني والتدريب على اختبارات المزاولة والأدوات المرجعية. يُمنع إدخال أي أسماء أو أرقام هوية أو بيانات صحية شخصية لمرضى حقيقيين.
                2. التخزين المحلي والنسخ الاحتياطي للنظام (Offline-First & Android Backup): تُحفظ بيانات كل مستخدم بمعرّف حسابه المستقل (UID) داخل قاعدة بيانات Room (`pharmapath_offline_v1.db` وتشمل بطاقات FSRS-6 ومحاولات الاختبار والحسابات وسجل FEFO والكاش المحلي) وتفضيلات DataStore (`pharmapath_prefs.preferences_pb`)، وتخضع للنسخ الاحتياطي/النقل المشفّر بنظام أندرويد، مع استثناء رموز المصادقة وApp Check.
                3. المزامنة السحابية المحدودة: عند تسجيل الدخول بحساب Google، تُزامن حالة التقدم وصفحات FSRS-6 عبر Firebase Firestore محميةً بقواعد أمان صارمة (Zero-Trust) لا تسمح لأي مستخدم آخر بالوصول لبياناتك.
                4. الذكاء الاصطناعي والشفافية: يفحص الحارس الوقائي كل الاستفسار والسياق قبل أي اتصال سحابي؛ وتُعالج الاستفسارات التعليمية المسموحة عبر Firebase AI Logic بحصة يومية مضبوطة بالخادم، ولا نبيع بياناتك لأي جهة إعلانية أو طرف ثالث.
                5. حذف الحساب: يمكنك طلب حذف حسابك وبياناتك السحابية في أي وقت عبر التواصل مع فريق الدعم.
                """.trimIndent(),
                """
                1. Strict Zero-PHI Architecture: Al-Adham Pharma is strictly an educational pharmacy licensure prep and clinical reference tool. Never enter real patient names, national IDs, phone numbers, or Protected Health Information (PHI).
                2. Offline-First Storage & Android Backup Policy: Per-UID study data (FSRS-6 cards, exam attempts, calc accuracy, FEFO expiry stock, local AI cache) in Room (`pharmapath_offline_v1.db`) and DataStore preferences (`pharmapath_prefs.preferences_pb`) participate in encrypted Android Auto Backup / device transfer while excluding Firebase Auth & App Check SharedPreferences.
                3. Minimal Cloud Sync: When signed in with Google, compact user progress and paged FSRS-6 `syncState` snapshots sync to Firebase Firestore protected by strict per-user Zero-Trust security rules.
                4. AI Transparency & Privacy Guard: Outbound prompts, active question context, and chat history are screened client-side before leaving the device; allowed educational prompts run via Firebase AI Logic under server-enforced daily UTC quotas. We never sell user data.
                5. Account & Data Deletion: You may request deletion of your cloud profile at any time by contacting support.
                """.trimIndent()
            )
        } else {
            bi(
                isArabic,
                """
                1. إخلاء المسؤولية الطبية (FDA Jan 2026 Non-Device CDS & EU AI Act Art. 50): جميع الأسئلة والشروحات والحاسبات السريرية ومخرجات الرفيق الصيدلاني الذكي مخصصة للأغراض التعليمية والتدريبية والمرجعية فقط، ولا تُعد جهازاً طبياً أو تشخيصاً أو وصفة علاجية بديلة عن الطبيب أو البروتوكولات المعتمدة.
                2. التحقق السريري المستقل: تقع على عاتق الممارس الصحي مسؤولية التحقق المستقل من الجرعات والتداخلات من المصادر الرسمية المحلية (SFDA، FDA، BNF، اللوائح الوطنية).
                3. الملكية الفكرية للأصل العلمي: جميع أسئلة بنك PharmaPath مؤلفة بصياغة أصلية وموثقة من مراجع وإرشادات طبية معتمدة دون نسخ أي أسئلة محمية للهيئات المختبرة.
                4. الاشتراكات وأكواد التفعيل: أكواد التفعيل صالحة للاستخدام لمرة واحدة فقط وترتبط بحساب المستخدم بشكل آمن.
                """.trimIndent(),
                """
                1. Non-Device Medical & Educational Disclaimer (FDA Jan 2026 CDS & EU AI Act Art. 50): All QBank rationales, clinical calculators, drug monographs, and AI Study Companion outputs are strictly for educational and reference purposes. They do NOT constitute medical diagnosis, prescribing directives, or clinical decision automation.
                2. Independent Verification: Licensed clinicians must independently verify all dosing and drug interaction decisions against official local guidelines and formularies.
                3. Original Content: All QBank questions are originally authored against public guidelines and textbooks without copying proprietary exam items.
                4. Vouchers & Subscriptions: Activation vouchers are single-use and atomically bound to the redeeming user account.
                """.trimIndent()
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
