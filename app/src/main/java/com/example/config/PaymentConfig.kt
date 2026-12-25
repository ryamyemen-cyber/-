package com.example.config

data class PricingTier(
    val id: String,
    val titleEn: String,
    val titleAr: String,
    val regionEn: String,
    val regionAr: String,
    val monthlyUsd: String,
    val examPass3mUsd: String,
    val annualUsd: String
)

data class LocalWalletOption(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val accountLabel: String,
    val accountValue: String,
    val isConfigured: Boolean = false
)

/**
 * Payment & local wallet configuration.
 * Security & Honesty Guardrail:
 * - All unverified placeholder wallet accounts and merchant phone numbers are intentionally REMOVED.
 * - Direct local wallet checkout & WhatsApp receipt redirects remain DISABLED until
 *   real, founder-verified merchant accounts are explicitly configured here.
 */
object PaymentConfig {
    const val IS_MERCHANT_PAYMENT_CONFIGURED: Boolean = false

    // Leave empty until a real verified merchant WhatsApp number is configured for production
    const val MERCHANT_WHATSAPP_NUMBER: String = ""

    fun isWhatsAppCheckoutEnabled(): Boolean =
        IS_MERCHANT_PAYMENT_CONFIGURED &&
            MERCHANT_WHATSAPP_NUMBER.matches(Regex("^[1-9][0-9]{8,14}$"))

    val pppTiers = listOf(
        PricingTier(
            id = "T1",
            titleEn = "Yemen & Low-Income (T1)",
            titleAr = "اليمن والدول منخفضة الدخل (T1)",
            regionEn = "Yemen (Sana'a / Aden / Taiz)",
            regionAr = "اليمن (صنعاء / عدن / تعز)",
            monthlyUsd = "$4.99",
            examPass3mUsd = "$11.99",
            annualUsd = "$29.99"
        ),
        PricingTier(
            id = "T2",
            titleEn = "MENA & South Asia (T2)",
            titleAr = "مصر والأردن والعرب وجنوب آسيا (T2)",
            regionEn = "Egypt, Jordan, Sudan, Iraq, Asia",
            regionAr = "مصر، الأردن، السودان، العراق",
            monthlyUsd = "$9.99",
            examPass3mUsd = "$24.99",
            annualUsd = "$59.99"
        ),
        PricingTier(
            id = "T3",
            titleEn = "Saudi Arabia & GCC (T3)",
            titleAr = "السعودية ودول الخليج (T3)",
            regionEn = "KSA (SPLE), UAE (DHA), Qatar, Oman",
            regionAr = "السعودية، الإمارات، قطر، عُمان، البحرين",
            monthlyUsd = "$24.99",
            examPass3mUsd = "$59.99",
            annualUsd = "$149.99"
        ),
        PricingTier(
            id = "T4",
            titleEn = "Global Licensure (T4)",
            titleAr = "أمريكا وكندا وبريطانيا وأستراليا (T4)",
            regionEn = "US (NAPLEX/FPGEE), CA, UK, AU",
            regionAr = "أمريكا، كندا، بريطانيا، أستراليا",
            monthlyUsd = "$39.99",
            examPass3mUsd = "$99.99",
            annualUsd = "$249.99"
        )
    )

    val yemenWallets = listOf(
        LocalWalletOption(
            id = "kuraimi",
            nameEn = "Kuraimi Jawal / Hasib",
            nameAr = "الكريمي جوال / حاسب",
            accountLabel = "حساب حاسب / الكريمي",
            accountValue = "",
            isConfigured = false
        ),
        LocalWalletOption(
            id = "onecash",
            nameEn = "OneCash Yemen",
            nameAr = "ون كاش (OneCash)",
            accountLabel = "محفظة ون كاش",
            accountValue = "",
            isConfigured = false
        ),
        LocalWalletOption(
            id = "jawali",
            nameEn = "Jawali Wallet",
            nameAr = "محفظة جوالي (Jawali)",
            accountLabel = "محفظة جوالي",
            accountValue = "",
            isConfigured = false
        ),
        LocalWalletOption(
            id = "floosak",
            nameEn = "Floosak Wallet",
            nameAr = "محفظة فلوسك (Floosak)",
            accountLabel = "محفظة فلوسك",
            accountValue = "",
            isConfigured = false
        )
    )
}
