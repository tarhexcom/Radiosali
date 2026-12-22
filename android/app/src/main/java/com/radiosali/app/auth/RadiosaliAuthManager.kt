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
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.radiosali.app.BuildConfig
import com.radiosali.app.data.local.UserPreferences
import com.radiosali.app.domain.util.GmailUtils
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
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
    val configured: Boolean = false,
    val authReady: Boolean = false,
    val user: UserAccountInfo? = null,
    val signingIn: Boolean = false,
    val savingName: Boolean = false,
    val rememberedEmail: String = "",
    val errorMessage: String? = null
)

/**
 * Simple one-tap Google/Gmail sign-in manager for Android using Credential Manager +
 * Firebase Auth + Firestore profile sync on the named database matching the web app.
 * Safe by design: never crashes on startup if google-services.json is missing or if
 * Google Play Services is unavailable on the device.
 */
class RadiosaliAuthManager(
    private val appContext: Context,
    private val preferences: UserPreferences
) {
    private val tag = "RadiosaliAuth"
    private val exceptionHandler = CoroutineExceptionHandler { _, err ->
        Log.e(tag, "Auth coroutine error", err)
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    @Volatile
    private var firebaseApp: FirebaseApp? = null

    @Volatile
    private var firebaseAuth: FirebaseAuth? = null

    @Volatile
    private var firestoreDb: FirebaseFirestore? = null

    @Volatile
    private var authListener: FirebaseAuth.AuthStateListener? = null

    @Volatile
    private var started = false

    @Volatile
    private var lastSyncedUid: String? = null

    fun start() {
        if (started) return
        started = true

        scope.launch {
            val savedEmail = runCatching {
                preferences.rememberedEmail.firstOrNull().orEmpty()
            }.getOrDefault("")
            _state.update { it.copy(rememberedEmail = savedEmail) }

            val app = try {
                FirebaseApp.getApps(appContext).firstOrNull()
                    ?: FirebaseApp.initializeApp(appContext)
            } catch (err: Throwable) {
                Log.w(tag, "FirebaseApp unavailable (google-services.json missing?)", err)
                null
            }

            if (app == null) {
                _state.update { it.copy(configured = false, authReady = true) }
                return@launch
            }

            firebaseApp = app
            val auth = runCatching { FirebaseAuth.getInstance(app) }.getOrNull()
            if (auth == null) {
                _state.update { it.copy(configured = false, authReady = true) }
                return@launch
            }
            firebaseAuth = auth
            firestoreDb = runCatching {
                FirebaseFirestore.getInstance(app, BuildConfig.FIREBASE_DATABASE_ID)
            }.onFailure { err ->
                Log.w(tag, "Firestore named DB init failed", err)
            }.getOrNull()

            _state.update { it.copy(configured = true) }

            val listener = FirebaseAuth.AuthStateListener { fa ->
                handleAuthStateChanged(fa.currentUser)
            }
            authListener = listener
            runCatching { auth.addAuthStateListener(listener) }
                .onFailure { _state.update { it.copy(authReady = true) } }
        }
    }

    private fun handleAuthStateChanged(fbUser: FirebaseUser?) {
        if (fbUser == null) {
            lastSyncedUid = null
            _state.update { it.copy(user = null, authReady = true) }
            return
        }

        val info = toAccountInfo(fbUser)
        _state.update { it.copy(user = info, authReady = true) }
        if (info.email.isNotEmpty()) {
            persistRememberedEmail(info.email)
        }

        // Load saved displayName once per session without redundant Firestore writes
        if (lastSyncedUid != fbUser.uid && fbUser.isEmailVerified) {
            lastSyncedUid = fbUser.uid
            scope.launch {
                val savedName = fetchSavedDisplayName(fbUser.uid)
                if (!savedName.isNullOrBlank()) {
                    _state.update { st ->
                        val cur = st.user
                        if (cur != null && cur.uid == fbUser.uid) {
                            st.copy(user = toAccountInfo(fbUser, savedName))
                        } else {
                            st
                        }
                    }
                }
            }
        }
    }

    fun setRememberedEmail(email: String) {
        persistRememberedEmail(email)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun signInWithGoogle(activityContext: Context, emailHint: String? = null) {
        if (_state.value.signingIn) return
        val hintClean = GmailUtils.normalizeEmail(emailHint)
        if (hintClean.isNotEmpty() && GmailUtils.isValidEmail(hintClean)) {
            persistRememberedEmail(hintClean)
        }

        val auth = firebaseAuth
        if (auth == null || !_state.value.configured) {
            _state.update {
                it.copy(
                    errorMessage = "برای فعال‌سازی ورود با جیمیل در نسخه اندروید، فایل google-services.json پروژه Firebase را در پوشه android/app قرار دهید و دوباره APK بسازید."
                )
            }
            return
        }

        val webClientId = BuildConfig.FIREBASE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty()) {
            _state.update {
                it.copy(errorMessage = "شناسه ورود گوگل تنظیم نشده است.")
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

        _state.update { it.copy(signingIn = true, errorMessage = null) }

        scope.launch {
            try {
                val credentialManager = CredentialManager.create(activity)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(true)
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
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val fbUser = authResult.user
                if (fbUser == null) {
                    _state.update {
                        it.copy(
                            signingIn = false,
                            errorMessage = "ورود با حساب گوگل انجام نشد. لطفاً دوباره تلاش کنید."
                        )
                    }
                    return@launch
                }

                val email = GmailUtils.normalizeEmail(fbUser.email)
                if (email.isNotEmpty()) {
                    persistRememberedEmail(email)
                }

                var syncedName: String? = null
                try {
                    lastSyncedUid = fbUser.uid
                    syncedName = syncProfileToFirestore(fbUser)
                } catch (err: Throwable) {
                    Log.w(tag, "Firestore profile sync skipped after sign-in", err)
                }

                _state.update {
                    it.copy(
                        user = toAccountInfo(fbUser, syncedName),
                        signingIn = false,
                        errorMessage = null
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
                        errorMessage = "حساب جیمیل فعالی روی گوشی پیدا نشد. یک حساب گوگل در تنظیمات گوشی اضافه کنید."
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
                        errorMessage = "دسترسی به سرویس حساب گوگل روی این گوشی برقرار نشد. اینترنت و Google Play Services را بررسی کنید."
                    )
                }
            } catch (err: FirebaseAuthException) {
                Log.w(tag, "FirebaseAuth error: ${err.errorCode}", err)
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = mapFirebaseAuthError(err.errorCode)
                    )
                }
            } catch (err: Throwable) {
                Log.w(tag, "Google sign-in failed", err)
                _state.update {
                    it.copy(
                        signingIn = false,
                        errorMessage = "ورود با حساب گوگل انجام نشد. اتصال اینترنت را بررسی کنید."
                    )
                }
            }
        }
    }

    fun updateDisplayName(name: String, onComplete: (Boolean) -> Unit = {}) {
        val fbUser = firebaseAuth?.currentUser
        if (fbUser == null) {
            onComplete(false)
            return
        }
        val clean = GmailUtils.sanitizeDisplayName(name, fbUser.email)
        _state.update { it.copy(savingName = true, errorMessage = null) }

        scope.launch {
            val ok = try {
                runCatching {
                    val req = UserProfileChangeRequest.Builder()
                        .setDisplayName(clean)
                        .build()
                    fbUser.updateProfile(req).await()
                }
                if (fbUser.isEmailVerified) {
                    upsertDisplayNameInFirestore(fbUser, clean)
                }
                _state.update {
                    it.copy(
                        user = toAccountInfo(fbUser, clean),
                        savingName = false,
                        errorMessage = null
                    )
                }
                true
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
        _state.update { it.copy(errorMessage = null) }
        scope.launch {
            runCatching { firebaseAuth?.signOut() }
            runCatching {
                CredentialManager.create(appContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            lastSyncedUid = null
            _state.update { it.copy(user = null) }
        }
    }

    fun release() {
        val auth = firebaseAuth
        val listener = authListener
        if (auth != null && listener != null) {
            runCatching { auth.removeAuthStateListener(listener) }
        }
        authListener = null
        started = false
    }

    private fun persistRememberedEmail(email: String) {
        val clean = GmailUtils.normalizeEmail(email)
        _state.update { it.copy(rememberedEmail = clean) }
        scope.launch(Dispatchers.IO) {
            runCatching { preferences.setRememberedEmail(clean) }
        }
    }

    private suspend fun fetchSavedDisplayName(uid: String): String? = withContext(Dispatchers.IO) {
        val db = firestoreDb ?: return@withContext null
        if (!GmailUtils.isValidUid(uid)) return@withContext null
        runCatching {
            val snap = db.collection("users").document(uid).get().await()
            if (snap.exists()) {
                snap.getString("displayName")?.trim()?.takeIf { it.isNotEmpty() }
            } else null
        }.getOrNull()
    }

    private suspend fun syncProfileToFirestore(fbUser: FirebaseUser): String? = withContext(Dispatchers.IO) {
        val db = firestoreDb ?: return@withContext null
        val uid = fbUser.uid
        val email = fbUser.email?.trim().orEmpty()
        if (!GmailUtils.isValidUid(uid) || !GmailUtils.isValidEmail(email) || !fbUser.isEmailVerified) {
            return@withContext null
        }

        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        val safeName = GmailUtils.sanitizeDisplayName(fbUser.displayName, email)
        val safePhoto = GmailUtils.sanitizePhotoUrl(fbUser.photoUrl?.toString())
        val isGmail = GmailUtils.isGmailAddress(email)

        if (!snap.exists()) {
            val payload = hashMapOf<String, Any>(
                "uid" to uid,
                "email" to email,
                "isGmail" to isGmail,
                "displayName" to safeName,
                "photoUrl" to safePhoto,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSignInAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            return@withContext safeName
        }

        val existingName = snap.getString("displayName")?.trim().orEmpty()
        val keptName = if (existingName.isNotEmpty()) {
            GmailUtils.sanitizeDisplayName(existingName, email)
        } else {
            safeName
        }

        val updatePayload = hashMapOf<String, Any>(
            "displayName" to keptName,
            "photoUrl" to safePhoto,
            "isGmail" to isGmail,
            "updatedAt" to FieldValue.serverTimestamp(),
            "lastSignInAt" to FieldValue.serverTimestamp()
        )
        docRef.update(updatePayload).await()
        keptName
    }

    private suspend fun upsertDisplayNameInFirestore(fbUser: FirebaseUser, cleanName: String) = withContext(Dispatchers.IO) {
        val db = firestoreDb ?: return@withContext
        val uid = fbUser.uid
        val email = fbUser.email?.trim().orEmpty()
        if (!GmailUtils.isValidUid(uid) || !GmailUtils.isValidEmail(email)) return@withContext

        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (snap.exists()) {
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val payload = hashMapOf<String, Any>(
                "uid" to uid,
                "email" to email,
                "isGmail" to GmailUtils.isGmailAddress(email),
                "displayName" to cleanName,
                "photoUrl" to GmailUtils.sanitizePhotoUrl(fbUser.photoUrl?.toString()),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
                "lastSignInAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
        }
    }

    private fun toAccountInfo(fbUser: FirebaseUser, overrideDisplayName: String? = null): UserAccountInfo {
        val email = GmailUtils.normalizeEmail(fbUser.email)
        return UserAccountInfo(
            uid = fbUser.uid,
            email = email,
            isGmail = GmailUtils.isGmailAddress(email),
            emailVerified = fbUser.isEmailVerified,
            displayName = GmailUtils.sanitizeDisplayName(overrideDisplayName ?: fbUser.displayName, email),
            photoUrl = GmailUtils.sanitizePhotoUrl(fbUser.photoUrl?.toString())
        )
    }

    private fun mapFirebaseAuthError(code: String): String = when (code) {
        "ERROR_NETWORK_REQUEST_FAILED" -> "خطا در اتصال اینترنت برای ورود با جیمیل. اتصال را بررسی کنید."
        "ERROR_USER_DISABLED" -> "این حساب کاربری غیرفعال شده است."
        "ERROR_OPERATION_NOT_ALLOWED" -> "ورود با گوگل در تنظیمات پروژه Firebase فعال نیست."
        "ERROR_INVALID_CREDENTIAL" -> "اعتبارنامه حساب گوگل نامعتبر است. دوباره تلاش کنید."
        else -> "ورود با حساب گوگل انجام نشد. لطفاً دوباره تلاش کنید."
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
