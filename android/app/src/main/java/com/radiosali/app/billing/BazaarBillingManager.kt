package com.radiosali.app.billing

import android.content.Context
import android.util.Log
import androidx.activity.result.ActivityResultRegistry
import com.radiosali.app.BuildConfig
import com.radiosali.app.data.local.UserPreferences
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.ConnectionState
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseInfo
import ir.cafebazaar.poolakey.entity.PurchaseState
import ir.cafebazaar.poolakey.request.PurchaseRequest
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

data class SubscriptionPlan(
    val sku: String,
    val title: String,
    val description: String,
    val price: String,
    val periodLabelFa: String,
    val periodLabelEn: String
)

data class BillingUiState(
    val configured: Boolean = false,
    val connected: Boolean = false,
    val loading: Boolean = false,
    val purchasingSku: String? = null,
    val isAdFree: Boolean = false,
    val activeSku: String? = null,
    val plans: List<SubscriptionPlan> = emptyList(),
    val statusMessage: String? = null,
    val isError: Boolean = false
)

/**
 * Pure JVM helper rules for subscription verification and SKU matching.
 */
object SubscriptionPolicy {
    val MONTHLY_SKU: String get() = BuildConfig.BAZAAR_SKU_MONTHLY
    val YEARLY_SKU: String get() = BuildConfig.BAZAAR_SKU_YEARLY

    fun allowedSkus(monthlySku: String, yearlySku: String): Set<String> =
        listOf(monthlySku.trim(), yearlySku.trim())
            .filter { it.isNotEmpty() }
            .toSet()

    fun isRsaKeyConfigured(rsaPublicKey: String?): Boolean =
        !rsaPublicKey.isNullOrBlank() && rsaPublicKey.trim().length >= 32

    fun isValidActivePurchase(
        productId: String?,
        purchaseToken: String?,
        isPurchasedState: Boolean,
        allowedSkus: Set<String>
    ): Boolean {
        val cleanId = productId?.trim().orEmpty()
        val cleanToken = purchaseToken?.trim().orEmpty()
        return isPurchasedState && cleanId.isNotEmpty() && cleanToken.isNotEmpty() && cleanId in allowedSkus
    }

    fun periodLabelForSku(sku: String, yearlySku: String): Pair<String, String> =
        if (sku == yearlySku) "سالانه" to "Yearly" else "ماهانه" to "Monthly"
}

/**
 * Native Kotlin Cafe Bazaar In-App Billing integration using official Poolakey SDK.
 *
 * Security notes:
 * - RSA public key is injected at build time from `CAFE_BAZAAR_RSA_PUBLIC_KEY` (never hardcoded).
 * - Local RSA signature checking (`SecurityCheck.Enable`) is strictly required; if the key
 *   is missing, billing fails closed and never unlocks ad-free access without verification.
 * - Active subscription state is re-verified live with Cafe Bazaar on start, resume, and manual
 *   restore; DataStore only caches the last Bazaar-verified result for offline resilience.
 */
class BazaarBillingManager(
    context: Context,
    private val preferences: UserPreferences,
    private val rsaPublicKey: String = BuildConfig.BAZAAR_RSA_PUBLIC_KEY,
    private val monthlySku: String = BuildConfig.BAZAAR_SKU_MONTHLY,
    private val yearlySku: String = BuildConfig.BAZAAR_SKU_YEARLY
) {
    private val appContext = context.applicationContext
    private val scopeErrorHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w("RadiosaliBilling", "op=billing_scope ex=${throwable.javaClass.name} msg=${throwable.message.orEmpty()}")
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + scopeErrorHandler)
    private val supportedSkus = SubscriptionPolicy.allowedSkus(monthlySku, yearlySku)
    private val isConfigured = SubscriptionPolicy.isRsaKeyConfigured(rsaPublicKey)

    private val _state = MutableStateFlow(BillingUiState(configured = isConfigured))
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private var payment: Payment? = null
    private var connection: Connection? = null
    private var started = false
    private var lastLiveCheckMs = 0L

    init {
        scope.launch {
            if (!isConfigured) {
                runCatching { preferences.setAdFreeSubscription(active = false, sku = null) }
                _state.value = BillingUiState(
                    configured = false,
                    isAdFree = false,
                    statusMessage = null,
                    isError = false
                )
                return@launch
            }
            val cachedActive = runCatching { preferences.adFreeActive.first() }.getOrDefault(false)
            val cachedSku = runCatching { preferences.adFreeSku.first() }.getOrNull()
            if (cachedActive && (cachedSku == null || cachedSku in supportedSkus)) {
                _state.value = _state.value.copy(
                    isAdFree = true,
                    activeSku = cachedSku
                )
            }
        }
    }

    fun start() {
        if (!isConfigured) return
        try {
            if (started && connection?.getState() == ConnectionState.Connected) {
                refreshAll(showFeedback = false)
                return
            }
            started = true
            connectAndRefresh(showFeedback = false)
        } catch (t: Throwable) {
            Log.w("RadiosaliBilling", "op=billing_start ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            _state.value = _state.value.copy(connected = false, loading = false)
        }
    }

    fun refreshSubscriptionOnResume() {
        if (!isConfigured) return
        try {
            val now = System.currentTimeMillis()
            if (now - lastLiveCheckMs < 45_000L) return
            if (connection?.getState() == ConnectionState.Connected) {
                queryActiveSubscriptions(showFeedback = false)
            } else {
                connectAndRefresh(showFeedback = false)
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliBilling", "op=billing_resume ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            _state.value = _state.value.copy(connected = false, loading = false)
        }
    }

    fun refreshAll(showFeedback: Boolean = true) {
        if (!isConfigured) {
            _state.value = _state.value.copy(
                configured = false,
                loading = false,
                statusMessage = "کلید عمومی کافه بازار در این بیلد تنظیم نشده است.",
                isError = true
            )
            return
        }
        try {
            if (connection?.getState() == ConnectionState.Connected) {
                querySkuDetails()
                queryActiveSubscriptions(showFeedback = showFeedback)
            } else {
                connectAndRefresh(showFeedback = showFeedback)
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliBilling", "op=billing_refresh ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            _state.value = _state.value.copy(
                connected = false,
                loading = false,
                statusMessage = if (showFeedback) friendlyBazaarError(t, "ارتباط با کافه بازار برقرار نشد.") else _state.value.statusMessage,
                isError = showFeedback
            )
        }
    }

    fun startSubscriptionPurchase(
        registry: ActivityResultRegistry,
        sku: String
    ) {
        if (!isConfigured) {
            _state.value = _state.value.copy(
                statusMessage = "کلید عمومی کافه بازار تنظیم نشده است. ابتدا کلید RSA را در بیلد قرار دهید.",
                isError = true
            )
            return
        }
        if (sku !in supportedSkus) {
            _state.value = _state.value.copy(
                statusMessage = "شناسه اشتراک انتخاب‌شده نامعتبر است.",
                isError = true
            )
            return
        }
        if (_state.value.purchasingSku != null) return

        val launchFlow = {
            val activePayment = payment
            if (activePayment == null) {
                _state.value = _state.value.copy(
                    purchasingSku = null,
                    statusMessage = "اتصال به کافه بازار برقرار نشد.",
                    isError = true
                )
            } else {
                val noncePayload = "radiosali:${sku}:${UUID.randomUUID()}"
                val request = PurchaseRequest(
                    productId = sku,
                    payload = noncePayload,
                    dynamicPriceToken = null
                )
                _state.value = _state.value.copy(
                    purchasingSku = sku,
                    statusMessage = null,
                    isError = false
                )
                try {
                    activePayment.subscribeProduct(
                        registry = registry,
                        request = request
                    ) {
                        purchaseFlowBegan {
                            // Bazaar checkout sheet opened
                        }
                        failedToBeginFlow { err ->
                            _state.value = _state.value.copy(
                                purchasingSku = null,
                                statusMessage = friendlyBazaarError(err, "باز کردن صفحه پرداخت کافه بازار ممکن نشد."),
                                isError = true
                            )
                        }
                        purchaseSucceed { purchaseInfo ->
                            handleVerifiedPurchase(purchaseInfo)
                        }
                        purchaseCanceled {
                            _state.value = _state.value.copy(
                                purchasingSku = null,
                                statusMessage = "خرید اشتراک لغو شد.",
                                isError = false
                            )
                        }
                        purchaseFailed { err ->
                            _state.value = _state.value.copy(
                                purchasingSku = null,
                                statusMessage = friendlyBazaarError(err, "پرداخت اشتراک با خطا مواجه شد."),
                                isError = true
                            )
                        }
                    }
                } catch (t: Throwable) {
                    Log.w("RadiosaliBilling", "op=billing_subscribe ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
                    _state.value = _state.value.copy(
                        purchasingSku = null,
                        statusMessage = friendlyBazaarError(t, "باز کردن صفحه پرداخت کافه بازار ممکن نشد."),
                        isError = true
                    )
                }
            }
        }

        if (connection?.getState() == ConnectionState.Connected && payment != null) {
            launchFlow()
        } else {
            connectInternal(onConnected = { launchFlow() }, onFailure = { err ->
                _state.value = _state.value.copy(
                    purchasingSku = null,
                    statusMessage = friendlyBazaarError(err, "اتصال به کافه بازار ممکن نشد. لطفاً نصب و به‌روزرسانی بودن برنامه بازار را بررسی کنید."),
                    isError = true
                )
            })
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(statusMessage = null, isError = false)
    }

    fun release() {
        runCatching { connection?.disconnect() }
        connection = null
        started = false
    }

    private fun ensurePayment(): Payment {
        payment?.let { return it }
        val config = PaymentConfiguration(
            localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaPublicKey.trim()),
            shouldSupportSubscription = true
        )
        return Payment(context = appContext, config = config).also { payment = it }
    }

    private fun connectAndRefresh(showFeedback: Boolean) {
        _state.value = _state.value.copy(loading = true, isError = false)
        connectInternal(
            onConnected = {
                querySkuDetails()
                queryActiveSubscriptions(showFeedback = showFeedback)
            },
            onFailure = { err ->
                _state.value = _state.value.copy(
                    connected = false,
                    loading = false,
                    statusMessage = if (showFeedback) {
                        friendlyBazaarError(err, "ارتباط با کافه بازار برقرار نشد. مطمئن شوید اپلیکیشن کافه بازار نصب است.")
                    } else null,
                    isError = showFeedback
                )
            }
        )
    }

    private fun connectInternal(
        onConnected: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        if (!isConfigured) {
            onFailure(IllegalStateException("Cafe Bazaar RSA public key is not configured"))
            return
        }
        runCatching { connection?.disconnect() }
        try {
            val instance = ensurePayment()
            connection = instance.connect {
                connectionSucceed {
                    _state.value = _state.value.copy(connected = true)
                    onConnected()
                }
                connectionFailed { throwable ->
                    _state.value = _state.value.copy(connected = false, loading = false)
                    onFailure(throwable)
                }
                disconnected {
                    _state.value = _state.value.copy(connected = false)
                }
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliBilling", "op=billing_connect ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            _state.value = _state.value.copy(connected = false, loading = false)
            onFailure(t)
        }
    }

    private fun querySkuDetails() {
        val activePayment = payment ?: return
        try {
            activePayment.getSubscriptionSkuDetails(skuIds = supportedSkus.toList()) {
                getSkuDetailsSucceed { details ->
                    val plans = details
                        .filter { it.sku in supportedSkus }
                        .sortedBy { if (it.sku == monthlySku) 0 else 1 }
                        .map { item ->
                            val (labelFa, labelEn) = SubscriptionPolicy.periodLabelForSku(item.sku, yearlySku)
                            SubscriptionPlan(
                                sku = item.sku,
                                title = item.title.ifBlank {
                                    if (item.sku == yearlySku) "اشتراک سالانه بدون آگهی" else "اشتراک ماهانه بدون آگهی"
                                },
                                description = item.description.ifBlank {
                                    "پخش رادیو زنده و موسیقی بدون آگهی صوتی و بنر تبلیغاتی"
                                },
                                price = item.price,
                                periodLabelFa = labelFa,
                                periodLabelEn = labelEn
                            )
                        }
                    _state.value = _state.value.copy(plans = plans, loading = false)
                }
                getSkuDetailsFailed {
                    _state.value = _state.value.copy(loading = false)
                }
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliBilling", "op=billing_sku_query ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            _state.value = _state.value.copy(loading = false)
        }
    }

    private fun queryActiveSubscriptions(showFeedback: Boolean) {
        val activePayment = payment ?: return
        try {
            activePayment.getSubscribedProducts {
                querySucceed { subscriptions ->
                    lastLiveCheckMs = System.currentTimeMillis()
                    val activePurchase = subscriptions.firstOrNull { isPurchaseValid(it) }
                    val active = activePurchase != null
                    val sku = activePurchase?.productId
                    scope.launch {
                        runCatching { preferences.setAdFreeSubscription(active = active, sku = sku) }
                    }
                    _state.value = _state.value.copy(
                        loading = false,
                        isAdFree = active,
                        activeSku = sku,
                        statusMessage = when {
                            !showFeedback -> _state.value.statusMessage
                            active -> "اشتراک بدون آگهی شما فعال است."
                            else -> "اشتراک فعالی روی حساب کافه بازار شما پیدا نشد."
                        },
                        isError = false
                    )
                }
                queryFailed { err ->
                    _state.value = _state.value.copy(
                        loading = false,
                        statusMessage = if (showFeedback) {
                            friendlyBazaarError(err, "بررسی وضعیت اشتراک انجام نشد.")
                        } else _state.value.statusMessage,
                        isError = showFeedback
                    )
                }
            }
        } catch (t: Throwable) {
            Log.w("RadiosaliBilling", "op=billing_active_query ex=${t.javaClass.name} msg=${t.message.orEmpty()}")
            _state.value = _state.value.copy(
                loading = false,
                statusMessage = if (showFeedback) friendlyBazaarError(t, "بررسی وضعیت اشتراک انجام نشد.") else _state.value.statusMessage,
                isError = showFeedback
            )
        }
    }

    private fun handleVerifiedPurchase(info: PurchaseInfo) {
        if (!isPurchaseValid(info)) {
            _state.value = _state.value.copy(
                purchasingSku = null,
                statusMessage = "تأیید خرید اشتراک انجام نشد. لطفاً دوباره بررسی کنید.",
                isError = true
            )
            return
        }
        lastLiveCheckMs = System.currentTimeMillis()
        scope.launch {
            runCatching { preferences.setAdFreeSubscription(active = true, sku = info.productId) }
        }
        _state.value = _state.value.copy(
            purchasingSku = null,
            isAdFree = true,
            activeSku = info.productId,
            statusMessage = "اشتراک بدون آگهی با موفقیت فعال شد! از شنیدن رادیو بدون تبلیغات لذت ببرید.",
            isError = false
        )
    }

    private fun isPurchaseValid(info: PurchaseInfo): Boolean =
        SubscriptionPolicy.isValidActivePurchase(
            productId = info.productId,
            purchaseToken = info.purchaseToken,
            isPurchasedState = info.purchaseState == PurchaseState.PURCHASED,
            allowedSkus = supportedSkus
        )

    private fun friendlyBazaarError(err: Throwable, fallback: String): String {
        val msg = err.message.orEmpty().lowercase()
        return when {
            "bazaar" in msg && ("not installed" in msg || "install" in msg) ->
                "اپلیکیشن کافه بازار روی دستگاه نصب نیست."
            "disconnected" in msg || "disconnect" in msg ->
                "اتصال با کافه بازار قطع شد. دوباره تلاش کنید."
            "signature" in msg || "security" in msg ->
                "تأیید امضای خرید ناموفق بود."
            "login" in msg || "sign in" in msg ->
                "ابتدا وارد حساب کاربری خود در کافه بازار شوید."
            else -> fallback
        }
    }
}
