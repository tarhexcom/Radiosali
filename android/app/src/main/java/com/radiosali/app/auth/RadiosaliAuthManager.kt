package com.radiosali.app.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.gson.Gson
import com.radiosali.app.BuildConfig
import com.radiosali.app.data.local.UserPreferences
import com.radiosali.app.data.remote.AuthErrorResponse
import com.radiosali.app.data.remote.AuthGoogleBody
import com.radiosali.app.data.remote.AuthMeResponse
import com.radiosali.app.data.remote.AuthOtpRequestBody
import com.radiosali.app.data.remote.AuthOtpRequestResponse
import com.radiosali.app.data.remote.AuthOtpVerifyBody
import com.radiosali.app.data.remote.AuthProfileUpdateBody
import com.radiosali.app.data.remote.AuthSessionResponse
import com.radiosali.app.data.remote.AuthUserDto
import com.radiosali.app.data.remote.NetworkModule
import com.radiosali.app.domain.util.GmailUtils
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UserAccountInfo(
    val uid: String,
    val email: String,
    val isGmail: Boolean,
    val emailVerified: Boolean,
    val displayName: String,
    val photoUrl: String
)

data class AuthUiState(
    val configured: Boolean = true,
    val authReady: Boolean = false,
    val user: UserAccountInfo? = null,
    val signingIn: Boolean = false,
    val savingName: Boolean = false,
    val rememberedEmail: String = "",
    val errorMessage: String? = null,
    val noticeMessage: String? = null,
    val otpSent: Boolean = false,
    val otpEmail: String = "",
    val otpCooldownSeconds: Int = 0
)

/**
 * Non-Firebase Gmail / Google sign-in manager for Android.
 *
 * Dual authentication strategy (zero Firebase / zero google-services.json):
 * 1) Passwordless 6-digit Gmail OTP via Radiosali API (`POST auth/email/request` & `auth/email/verify`)
 *    — works reliably on Iranian internet without VPN.
 * 2) Direct Google ID Token via Android Credential Manager verified server-side (`POST auth/google`).
 *
 * Security: Session Bearer token is held strictly in memory (never written to disk/backup).
 */
class RadiosaliAuthManager(
    private val appContext: Context,
    private val preferences: UserPreferences
) {
    private val tag = "RadiosaliAuth"
    private val gson = Gson()
    private val exceptionHandler = CoroutineExceptionHandler { _, err ->
        Log.e(tag, "Auth coroutine error", err)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    @Volatile
    private var sessionToken: String? = null

    @Volatile
    private var started = false

    private var cooldownJob: Job? = null

    fun start() {
        if (started) return
        started = true

        scope.launch {
            val savedEmail = runCatching {
                preferences.rememberedEmail.firstOrNull().orEmpty()
            }.getOrDefault("")

            _state.update {
                it.copy(
                    configured = true,
                    authReady = true,
                    rememberedEmail = GmailUtils.normalizeEmail(savedEmail)
                )
            }
        }
    }

    fun setRememberedEmail(email: String) {
        persistRememberedEmail(email)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null, noticeMessage = null) }
    }

    fun resetOtpFlow() {
        cooldownJob?.cancel()
        cooldownJob = null
        _state.update {
            it.copy(
                otpSent = false,
                otpEmail = "",
                otpCooldownSeconds = 0,
                errorMessage = null,
                noticeMessage = null
            )
        }
    }

    fun requestEmailOtp(rawEmail: String) {
        if (_state.value.signingIn) return
        val email = GmailUtils.normalizeEmail(rawEmail)
        if (!GmailUtils.isValidEmail(email)) {
            _state.update {
                it.copy(
                    errorMessage = "لطفاً یک آدرس جیمیل یا ایمیل معتبر وارد کنید.",
                    noticeMessage = null
                )
            }
            return
        }

        _state.update { it.copy(signingIn = true, errorMessage = null, noticeMessage = null) }
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    NetworkModule.api.requestEmailOtp(AuthOtpRequestBody(email = email))
                }
                if (!response.isSuccessful) {
                    val errText = parseErrorMessage(
                        response.errorBody()?.string(),
                        fallback = if (response.code() == 405 || response.code() == 404) {
                            "سرویس ارسال کد ایمیل روی سرور رادیوسالی هنوز فعال نشده است."
                        } else {
                            "ارسال کد تأیید جیمیل انجام نشد. دوباره تلاش کنید."
                        }
                    )
                    _state.update {
                        it.copy(signingIn = false, errorMessage = errText, noticeMessage = null)
                    }
                    return@launch
                }

                val body = response.body()?.string().orEmpty()
                val parsed = runCatching {
                    gson.fromJson(body, AuthOtpRequestResponse::class.java)
                }.getOrNull()

                persistRememberedEmail(email)
                val cooldown = (parsed?.cooldownSeconds ?: 60).coerceIn(15, 300)
                startCooldownTimer(cooldown)
                _state.update {
                    it.copy(
                        signingIn = false,
                        otpSent = true,
                        otpEmail = email,
                        errorMessage = null,
                        noticeMessage = "کد تأیید ۶ رقمی به جیمیل شما ارسال شد."
                    )
                }
            } catch (err: Throwable) {
                Log.w(tag, "requestEmailOtp failed", err)
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "ارتباط با سرور ارسال کد برقرار نشد. اینترنت را بررسی کنید."
                    )
                }
            }
        }
    }

    fun verifyEmailOtp(rawCode: String) {
        if (_state.value.signingIn) return
        val email = GmailUtils.normalizeEmail(_state.value.otpEmail.ifBlank { _state.value.rememberedEmail })
        val code = rawCode.trim()
        if (!GmailUtils.isValidEmail(email)) {
            _state.update { it.copy(errorMessage = "آدرس ایمیل مشخص نیست. دوباره درخواست کد دهید.") }
            return
        }
        if (!Regex("^\\d{6}$").matches(code)) {
            _state.update { it.copy(errorMessage = "کد تأیید ۶ رقمی را کامل وارد کنید.") }
            return
        }

        _state.update { it.copy(signingIn = true, errorMessage = null, noticeMessage = null) }
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) {
                    NetworkModule.api.verifyEmailOtp(AuthOtpVerifyBody(email = email, code = code))
                }
                if (!response.isSuccessful) {
                    val errText = parseErrorMessage(
                        response.errorBody()?.string(),
                        fallback = "کد تأیید واردشده معتبر نیست."
                    )
                    _state.update { it.copy(signingIn = false, errorMessage = errText) }
                    return@launch
                }

                val body = response.body()?.string().orEmpty()
                val session = runCatching {
                    gson.fromJson(body, AuthSessionResponse::class.java)
                }.getOrNull()

                val token = session?.token?.trim().orEmpty()
                val user = session?.user?.toAccountInfo()
                if (token.isEmpty() || user == null) {
                    _state.update {
                        it.copy(
                            signingIn = false,
                            errorMessage = "پاسخ سرور ورود ناقص بود. دوباره تلاش کنید."
                        )
                    }
                    return@launch
                }

                cooldownJob?.cancel()
                cooldownJob = null
                sessionToken = token
                persistRememberedEmail(user.email)
                _state.update {
                    it.copy(
                        signingIn = false,
                        user = user,
                        otpSent = false,
                        otpEmail = "",
                        otpCooldownSeconds = 0,
                        errorMessage = null,
                        noticeMessage = null
                    )
                }
            } catch (err: Throwable) {
                Log.w(tag, "verifyEmailOtp failed", err)
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "ارتباط با سرور تأیید کد برقرار نشد."
                    )
                }
            }
        }
    }

    fun signInWithGoogle(activityContext: Context, emailHint: String? = null) {
        if (_state.value.signingIn) return
        val hintClean = GmailUtils.normalizeEmail(emailHint)
        if (hintClean.isNotEmpty() && GmailUtils.isValidEmail(hintClean)) {
            persistRememberedEmail(hintClean)
        }

        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty()) {
            _state.update {
                it.copy(
                    errorMessage = "شناسه ورود مستقیم گوگل تنظیم نشده است؛ از ورود با کد ۶ رقمی جیمیل استفاده کنید."
                )
            }
            return
        }

        val activity = activityContext.findActivity()
        if (activity == null) {
            _state.update {
                it.copy(errorMessage = "امکان باز کردن پنجره انتخاب حساب گوگل وجود ندارد.")
            }
            return
        }

        _state.update { it.copy(signingIn = true, errorMessage = null, noticeMessage = null) }

        scope.launch {
            try {
                val credentialManager = CredentialManager.create(activity)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val response = credentialManager.getCredential(
                    context = activity,
                    request = request
                )

                val credential = response.credential
                if (credential !is CustomCredential ||
                    credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    _state.update {
                        it.copy(
                            signingIn = false,
                            errorMessage = "نوع حساب دریافت‌شده پشتیبانی نمی‌شود."
                        )
                    }
                    return@launch
                }

                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleCred.idToken

                val apiResp = withContext(Dispatchers.IO) {
                    NetworkModule.api.authGoogle(AuthGoogleBody(idToken = idToken))
                }
                if (!apiResp.isSuccessful) {
                    val errText = parseErrorMessage(
                        apiResp.errorBody()?.string(),
                        fallback = if (apiResp.code() == 405 || apiResp.code() == 404) {
                            "سرویس تأیید حساب گوگل روی سرور رادیوسالی هنوز فعال نشده است."
                        } else {
                            "تأیید حساب گوگل در سرور انجام نشد."
                        }
                    )
                    _state.update { it.copy(signingIn = false, errorMessage = errText) }
                    return@launch
                }

                val body = apiResp.body()?.string().orEmpty()
                val session = runCatching {
                    gson.fromJson(body, AuthSessionResponse::class.java)
                }.getOrNull()

                val token = session?.token?.trim().orEmpty()
                val user = session?.user?.toAccountInfo()
                if (token.isEmpty() || user == null) {
                    _state.update {
                        it.copy(
                            signingIn = false,
                            errorMessage = "پاسخ سرور ورود گوگل ناقص بود."
                        )
                    }
                    return@launch
                }

                sessionToken = token
                persistRememberedEmail(user.email)
                _state.update {
                    it.copy(
                        signingIn = false,
                        user = user,
                        otpSent = false,
                        otpEmail = "",
                        otpCooldownSeconds = 0,
                        errorMessage = null,
                        noticeMessage = null
                    )
                }
            } catch (_: GetCredentialCancellationException) {
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "پنجره انتخاب جیمیل بسته شد. هر زمان آماده بودید دوباره تلاش کنید."
                    )
                }
            } catch (_: NoCredentialException) {
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "حساب جیمیل فعالی روی گوشی پیدا نشد. از روش کد تأیید ۶ رقمی جیمیل استفاده کنید."
                    )
                }
            } catch (err: GoogleIdTokenParsingException) {
                Log.w(tag, "Invalid Google ID token", err)
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "دریافت تأییدیه گوگل ناموفق بود. دوباره تلاش کنید."
                    )
                }
            } catch (err: GetCredentialException) {
                Log.w(tag, "CredentialManager error: ${err.type}", err)
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "دسترسی به سرویس گوگل روی این اینترنت یا گوشی برقرار نشد. از روش ارسال کد جیمیل استفاده کنید."
                    )
                }
            } catch (err: Throwable) {
                Log.w(tag, "Google sign-in failed", err)
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "ورود با حساب گوگل انجام نشد. از روش کد ۶ رقمی جیمیل استفاده کنید."
                    )
                }
            }
        }
    }

    fun updateDisplayName(name: String, onComplete: (Boolean) -> Unit = {}) {
        val currentUser = _state.value.user
        if (currentUser == null) {
            onComplete(false)
            return
        }
        val clean = GmailUtils.sanitizeDisplayName(name, currentUser.email)
        val token = sessionToken
        _state.update { it.copy(savingName = true, errorMessage = null) }

        scope.launch {
            val ok = try {
                if (!token.isNullOrBlank()) {
                    val resp = withContext(Dispatchers.IO) {
                        NetworkModule.api.updateAuthProfile(
                            bearer = "Bearer $token",
                            body = AuthProfileUpdateBody(displayName = clean)
                        )
                    }
                    if (!resp.isSuccessful) {
                        val errText = parseErrorMessage(
                            resp.errorBody()?.string(),
                            fallback = "ذخیره نام نمایشی انجام نشد."
                        )
                        _state.update { it.copy(savingName = false, errorMessage = errText) }
                        onComplete(false)
                        return@launch
                    }
                    val parsed = runCatching {
                        gson.fromJson(resp.body()?.string().orEmpty(), AuthMeResponse::class.java)
                    }.getOrNull()
                    val updatedUser = parsed?.user?.toAccountInfo() ?: currentUser.copy(displayName = clean)
                    _state.update { it.copy(user = updatedUser, savingName = false, errorMessage = null) }
                    true
                } else {
                    _state.update {
                        it.copy(user = currentUser.copy(displayName = clean), savingName = false)
                    }
                    true
                }
            } catch (err: Throwable) {
                Log.w(tag, "updateDisplayName failed", err)
                _state.update {
                    it.copy(
                        savingName = false,
                        errorMessage = "ذخیره نام نمایشی انجام نشد. دوباره تلاش کنید."
                    )
                }
                false
            }
            onComplete(ok)
        }
    }

    fun signOut() {
        val token = sessionToken
        sessionToken = null
        cooldownJob?.cancel()
        cooldownJob = null
        _state.update {
            it.copy(
                user = null,
                otpSent = false,
                otpEmail = "",
                otpCooldownSeconds = 0,
                errorMessage = null,
                noticeMessage = null
            )
        }

        scope.launch {
            if (!token.isNullOrBlank()) {
                runCatching {
                    withContext(Dispatchers.IO) {
                        NetworkModule.api.logoutAuth("Bearer $token")
                    }
                }
            }
            runCatching {
                CredentialManager.create(appContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    fun release() {
        cooldownJob?.cancel()
        cooldownJob = null
        started = false
    }

    private fun startCooldownTimer(seconds: Int) {
        cooldownJob?.cancel()
        _state.update { it.copy(otpCooldownSeconds = seconds) }
        cooldownJob = scope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _state.update { it.copy(otpCooldownSeconds = remaining) }
            }
        }
    }

    private fun persistRememberedEmail(email: String) {
        val clean = GmailUtils.normalizeEmail(email)
        _state.update { it.copy(rememberedEmail = clean) }
        scope.launch(Dispatchers.IO) {
            runCatching { preferences.setRememberedEmail(clean) }
        }
    }

    private fun parseErrorMessage(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        val parsed = runCatching {
            gson.fromJson(raw, AuthErrorResponse::class.java)
        }.getOrNull()
        return parsed?.error?.trim()?.takeIf { it.isNotEmpty() }
            ?: parsed?.message?.trim()?.takeIf { it.isNotEmpty() }
            ?: fallback
    }

    private fun AuthUserDto.toAccountInfo(): UserAccountInfo? {
        val normalizedEmail = GmailUtils.normalizeEmail(email)
        if (!GmailUtils.isValidEmail(normalizedEmail)) return null
        val safeUid = uid?.trim()?.takeIf { it.isNotEmpty() } ?: normalizedEmail
        return UserAccountInfo(
            uid = safeUid,
            email = normalizedEmail,
            isGmail = isGmail ?: GmailUtils.isGmailAddress(normalizedEmail),
            emailVerified = emailVerified ?: true,
            displayName = GmailUtils.sanitizeDisplayName(displayName, normalizedEmail),
            photoUrl = GmailUtils.sanitizePhotoUrl(photoUrl)
        )
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
