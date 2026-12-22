package com.radiosali.app

import com.radiosali.app.billing.SubscriptionPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BazaarBillingPolicyTest {
    private val skus = SubscriptionPolicy.allowedSkus("radiosali_adfree_monthly", "radiosali_adfree_yearly")

    @Test
    fun rsaKeyValidation_rejectsBlankOrShortValues() {
        assertFalse(SubscriptionPolicy.isRsaKeyConfigured(null))
        assertFalse(SubscriptionPolicy.isRsaKeyConfigured(""))
        assertFalse(SubscriptionPolicy.isRsaKeyConfigured("   "))
        assertFalse(SubscriptionPolicy.isRsaKeyConfigured("short-key"))
        assertTrue(SubscriptionPolicy.isRsaKeyConfigured("MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA"))
    }

    @Test
    fun activePurchaseValidation_requiresPurchasedStateTokenAndKnownSku() {
        assertTrue(
            SubscriptionPolicy.isValidActivePurchase(
                productId = "radiosali_adfree_monthly",
                purchaseToken = "tok_12345",
                isPurchasedState = true,
                allowedSkus = skus
            )
        )
        assertFalse(
            SubscriptionPolicy.isValidActivePurchase(
                productId = "unknown_sku",
                purchaseToken = "tok_12345",
                isPurchasedState = true,
                allowedSkus = skus
            )
        )
        assertFalse(
            SubscriptionPolicy.isValidActivePurchase(
                productId = "radiosali_adfree_yearly",
                purchaseToken = "",
                isPurchasedState = true,
                allowedSkus = skus
            )
        )
        assertFalse(
            SubscriptionPolicy.isValidActivePurchase(
                productId = "radiosali_adfree_yearly",
                purchaseToken = "tok_12345",
                isPurchasedState = false,
                allowedSkus = skus
            )
        )
    }

    @Test
    fun periodLabel_mapsMonthlyAndYearly() {
        assertEquals("ماهانه" to "Monthly", SubscriptionPolicy.periodLabelForSku("radiosali_adfree_monthly", "radiosali_adfree_yearly"))
        assertEquals("سالانه" to "Yearly", SubscriptionPolicy.periodLabelForSku("radiosali_adfree_yearly", "radiosali_adfree_yearly"))
    }
}
