package zm.konza.app.data.repository

import android.app.Activity
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import zm.konza.app.core.util.PhoneValidator
import zm.konza.app.data.local.FirebaseConfigHelper
import zm.konza.app.data.local.KonzaDemoStore
import zm.konza.app.data.local.PreferencesManager
import zm.konza.app.data.remote.FirebaseMappers.toFirestoreMap
import zm.konza.app.data.remote.FirebaseMappers.toUserProfile
import zm.konza.app.data.seed.KonzaSeedData
import zm.konza.app.domain.model.UserProfile
import zm.konza.app.domain.model.UserRole
import zm.konza.app.domain.repository.AuthRepository
import zm.konza.app.domain.repository.OtpStartResult
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val configHelper: FirebaseConfigHelper,
    private val demoStore: KonzaDemoStore,
    private val preferencesManager: PreferencesManager
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val currentUser: Flow<UserProfile?> = demoStore.currentUser
    override val isLiveFirebaseMode: Boolean
        get() = configHelper.isLiveFirebaseConfigured

    init {
        // Restore persisted session on app cold start
        scope.launch {
            if (isLiveFirebaseMode) {
                val fbUser = firebaseAuth.currentUser
                if (fbUser != null) {
                    val doc = runCatching { firestore.collection("users").document(fbUser.uid).get().await() }.getOrNull()
                    val profile = doc?.toUserProfile() ?: UserProfile(
                        id = fbUser.uid,
                        phone = fbUser.phoneNumber.orEmpty(),
                        role = UserRole.CUSTOMER
                    )
                    demoStore.setCurrentUser(profile)
                }
            } else {
                val saved = preferencesManager.savedSession.firstOrNull()
                if (saved != null) {
                    val role = runCatching { UserRole.valueOf(saved.roleName) }.getOrDefault(UserRole.CUSTOMER)
                    val restored = when (role) {
                        UserRole.ADMIN -> KonzaSeedData.demoAdminUser
                        UserRole.WORKER -> KonzaSeedData.demoWorkerUser.copy(
                            id = saved.userId,
                            phone = saved.phone,
                            name = saved.name.ifBlank { KonzaSeedData.demoWorkerUser.name }
                        )
                        UserRole.CUSTOMER -> UserProfile(
                            id = saved.userId,
                            phone = saved.phone,
                            name = saved.name,
                            address = saved.address,
                            defaultAreaId = saved.defaultAreaId,
                            role = UserRole.CUSTOMER
                        )
                    }
                    demoStore.setCurrentUser(restored)
                }
            }
        }
    }

    override suspend fun startPhoneVerification(
        phoneNumber: String,
        intendedRole: UserRole,
        activity: Activity?
    ): OtpStartResult {
        val normalized = PhoneValidator.normalizeZambianPhone(phoneNumber)
            ?: return OtpStartResult.Error("Enter a valid Zambian mobile number (e.g. 0971 234 567).")

        if (!isLiveFirebaseMode || activity == null) {
            delay(450)
            return OtpStartResult.CodeSent(
                verificationId = "demo_otp_${System.currentTimeMillis()}",
                isDemoMode = true,
                hintCode = "123456"
            )
        }

        return suspendCancellableCoroutine { cont ->
            val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    scope.launch {
                        val result = signInWithFirebaseCredential(credential, normalized, intendedRole)
                        if (cont.isActive) {
                            result.fold(
                                onSuccess = { cont.resume(OtpStartResult.AutoVerified(it)) },
                                onFailure = { cont.resume(OtpStartResult.Error(it.message ?: "Phone sign-in failed.")) }
                            )
                        }
                    }
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    if (cont.isActive) {
                        cont.resume(OtpStartResult.Error(e.localizedMessage ?: "Could not send SMS code."))
                    }
                }

                override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                    if (cont.isActive) {
                        cont.resume(OtpStartResult.CodeSent(verificationId = verificationId, isDemoMode = false))
                    }
                }
            }

            val options = PhoneAuthOptions.newBuilder(firebaseAuth)
                .setPhoneNumber(normalized)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .build()

            PhoneAuthProvider.verifyPhoneNumber(options)
        }
    }

    override suspend fun verifyOtpCode(
        verificationId: String,
        smsCode: String,
        phoneNumber: String,
        intendedRole: UserRole
    ): Result<UserProfile> {
        val cleanCode = smsCode.trim()
        if (cleanCode.length != 6 || !cleanCode.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit SMS code."))
        }

        val normalized = PhoneValidator.normalizeZambianPhone(phoneNumber)
            ?: return Result.failure(IllegalArgumentException("Invalid Zambian phone number."))

        if (!isLiveFirebaseMode || verificationId.startsWith("demo_otp_")) {
            delay(400)
            if (cleanCode != "123456") {
                return Result.failure(IllegalArgumentException("Incorrect code. In demo mode use 123456."))
            }
            val user = demoStore.findOrCreateUserByPhone(normalized, intendedRole)
            persistSession(user)
            return Result.success(user)
        }

        val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
        return signInWithFirebaseCredential(credential, normalized, intendedRole)
    }

    private suspend fun signInWithFirebaseCredential(
        credential: PhoneAuthCredential,
        phone: String,
        intendedRole: UserRole
    ): Result<UserProfile> = runCatching {
        val authResult = firebaseAuth.signInWithCredential(credential).await()
        val uid = authResult.user?.uid ?: error("Firebase authentication returned empty UID")
        val docRef = firestore.collection("users").document(uid)
        val snapshot = docRef.get().await()

        val profile = if (snapshot.exists()) {
            snapshot.toUserProfile()!!
        } else {
            val safeRole = if (intendedRole == UserRole.ADMIN) UserRole.CUSTOMER else intendedRole
            val created = UserProfile(
                id = uid,
                phone = phone,
                role = safeRole
            )
            docRef.set(created.toFirestoreMap()).await()
            created
        }
        demoStore.setCurrentUser(profile)
        persistSession(profile)
        profile
    }

    override suspend fun quickDemoLogin(role: UserRole): Result<UserProfile> = runCatching {
        val user = when (role) {
            UserRole.CUSTOMER -> KonzaSeedData.demoCustomer
            UserRole.WORKER -> KonzaSeedData.demoWorkerUser
            UserRole.ADMIN -> KonzaSeedData.demoAdminUser
        }
        demoStore.setCurrentUser(user)
        persistSession(user)
        user
    }

    override suspend fun updateCustomerProfile(
        name: String,
        address: String,
        defaultAreaId: String
    ): Result<UserProfile> = runCatching {
        val cleanName = name.trim()
        val cleanAddress = address.trim()
        require(cleanName.length >= 2) { "Please enter your name." }
        require(cleanAddress.length >= 4) { "Please enter your house/plot address." }

        val updated = demoStore.updateCurrentUserProfile(cleanName, cleanAddress, defaultAreaId)
        if (isLiveFirebaseMode) {
            firestore.collection("users").document(updated.id)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "address" to cleanAddress,
                        "defaultAreaId" to defaultAreaId
                    )
                ).await()
        }
        persistSession(updated)
        updated
    }

    override suspend fun updateFcmToken(token: String) {
        val user = demoStore.currentUser.value ?: return
        demoStore.setCurrentUser(user.copy(fcmToken = token))
        if (isLiveFirebaseMode) {
            runCatching {
                firestore.collection("users").document(user.id).update("fcmToken", token).await()
            }
        }
    }

    override suspend fun signOut() {
        if (isLiveFirebaseMode) {
            runCatching { firebaseAuth.signOut() }
        }
        demoStore.setCurrentUser(null)
        preferencesManager.clearSession()
    }

    private suspend fun persistSession(user: UserProfile) {
        preferencesManager.saveSession(
            userId = user.id,
            phone = user.phone,
            roleName = user.role.name,
            name = user.name,
            address = user.address,
            defaultAreaId = user.defaultAreaId
        )
    }
}
