package com.example.config

/**
 * Modular Feature-Flag & Upgrade Toggle Architecture (T0 to T6).
 * All paid toggles are safely set to false at $0 launch and can be flipped
 * without rewriting the application once revenue thresholds are crossed.
 */
object FeatureFlags {
    // T1 ($100 revenue): Paid Gemini tier escalation & expanded rate limits
    const val ENABLE_PAID_GEMINI_TIER: Boolean = false

    // T2 ($200 revenue): Custom domain deep links
    const val ENABLE_CUSTOM_DOMAIN_LINKS: Boolean = false

    // T3 ($400 revenue): Google Play Billing native subscriptions
    const val ENABLE_PLAY_BILLING: Boolean = false

    // T4 ($1,000 revenue): Commercial DDI API (RxLabelGuard / RxCheck)
    const val ENABLE_COMMERCIAL_DDI_API: Boolean = false

    // T6 ($20,000+ revenue): GCC & Global payment gateways (Stripe UAE / Moyasar mada)
    const val ENABLE_STRIPE_GCC_GATEWAYS: Boolean = false

    // Optional non-intrusive free-tier native banner slot
    const val ENABLE_NATIVE_ADS: Boolean = false

    // Active at T0 ($0 launch): Local Zero-PHI Clinical Calculators, Monographs, FEFO, OTC
    const val ENABLE_CLINICAL_MODULES: Boolean = true

    // SHA-256 of normalized lowercase founder admin email matching firestore.rules (no plaintext PII in client APK)
    const val ADMIN_EMAIL_SHA256: String = "8fea21b9b789d5346d16224e42270b1d86e8a38dd7515aaf9fa1905f72ceecb2"

    fun isBootstrapAdminEmail(email: String?): Boolean {
        val clean = email?.trim()?.lowercase().orEmpty()
        if (clean.isBlank()) return false
        return com.example.domain.QBankPackEngine.sha256Hex(clean) == ADMIN_EMAIL_SHA256
    }

    // Daily AI Companion query caps
    const val FREE_DAILY_AI_LIMIT: Int = 5
    const val PRO_DAILY_AI_LIMIT: Int = 50
}
