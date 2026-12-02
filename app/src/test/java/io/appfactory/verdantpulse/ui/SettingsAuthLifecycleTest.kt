package io.appfactory.verdantpulse.ui

import android.app.Activity
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import io.appfactory.verdantpulse.AppContainer
import io.appfactory.verdantpulse.data.prefs.UserPreferencesRepository
import io.appfactory.verdantpulse.platform.AccountAuthRepository
import io.appfactory.verdantpulse.platform.AccountState
import io.appfactory.verdantpulse.platform.AuthProviderKind
import io.appfactory.verdantpulse.platform.CloudSyncRepository
import io.appfactory.verdantpulse.platform.CloudSyncState
import io.appfactory.verdantpulse.platform.CloudSyncStatus
import io.appfactory.verdantpulse.platform.DeleteAccountResult
import io.appfactory.verdantpulse.platform.LocalPreviewEntitlementRepository
import io.appfactory.verdantpulse.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class SettingsAuthLifecycleTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var tempDir: File
    private lateinit var eventLog: MutableList<String>
    private lateinit var fakeAuth: FakeAccountAuthRepository
    private lateinit var fakeCloudSync: FakeCloudSyncRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context: Context = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("vp_settings_auth_test").toFile()
        val dataStoreScope = TestScope(testDispatcher + Job())
        val prefsStore =
            PreferenceDataStoreFactory.create(scope = dataStoreScope) {
                File(tempDir, "prefs.preferences_pb")
            }
        val entitlementStore =
            PreferenceDataStoreFactory.create(scope = dataStoreScope) {
                File(tempDir, "entitlements.preferences_pb")
            }

        eventLog = mutableListOf()
        fakeAuth = FakeAccountAuthRepository(eventLog)
        fakeCloudSync = FakeCloudSyncRepository(eventLog)
        val container =
            AppContainer(
                context = context,
                userPreferencesRepositoryOverride = UserPreferencesRepository(prefsStore),
                entitlementRepositoryOverride =
                LocalPreviewEntitlementRepository(
                    dataStore = entitlementStore,
                    scope = dataStoreScope,
                ),
                accountAuthRepositoryOverride = fakeAuth,
                cloudSyncRepositoryOverride = fakeCloudSync,
            )
        viewModel = SettingsViewModel(container)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        tempDir.deleteRecursively()
    }

    @Test
    fun googleAndEmailSignIn_updatesAccountStateAndInvokesSuccessCallback() = runTest(testDispatcher) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        var googleSuccess = false
        viewModel.signIn(activity = null) { googleSuccess = true }

        val googleState = viewModel.uiState.value
        assertTrue(googleSuccess)
        assertFalse(googleState.authBusy)
        val signedInGoogle = googleState.accountState as AccountState.SignedIn
        assertEquals(AuthProviderKind.GOOGLE, signedInGoogle.providerKind)
        assertEquals("Signed in as ${signedInGoogle.displayName}", googleState.statusMessage)

        viewModel.signOut()
        assertEquals(AccountState.SignedOut, viewModel.uiState.value.accountState)

        var emailSuccess = false
        viewModel.signInWithEmail("clara@botany.org", "fern-pass") { emailSuccess = true }

        val emailState = viewModel.uiState.value
        assertTrue(emailSuccess)
        val signedInEmail = emailState.accountState as AccountState.SignedIn
        assertEquals(AuthProviderKind.EMAIL, signedInEmail.providerKind)
        assertEquals("clara@botany.org", signedInEmail.email)
        assertEquals("Welcome back, ${signedInEmail.displayName}", emailState.statusMessage)
    }

    @Test
    fun createAccountAndForgotPassword_updatesAccountAndResetBanner() = runTest(testDispatcher) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        var created = false
        viewModel.createAccountWithEmail("Clara Fern", "clara@botany.org", "fern-pass") { created = true }

        assertTrue(created)
        val signedIn = viewModel.uiState.value.accountState as AccountState.SignedIn
        assertEquals("Clara Fern", signedIn.displayName)
        assertEquals("clara@botany.org", signedIn.email)
        assertEquals("Created account for Clara Fern", viewModel.uiState.value.statusMessage)

        viewModel.sendPasswordReset(" clara@botany.org ")
        assertEquals(listOf(" clara@botany.org "), fakeAuth.resetEmails)
        assertEquals(
            "Password reset email sent to clara@botany.org.",
            viewModel.uiState.value.passwordResetMessage,
        )
        assertNull(viewModel.uiState.value.authErrorMessage)
    }

    @Test
    fun syncNowAndSignOut_syncsAndClearsSessionAndSyncMetadata() = runTest(testDispatcher) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.signInWithEmail("clara@botany.org", "fern-pass")
        viewModel.syncNow()

        assertEquals(listOf("uid-email" to false), fakeCloudSync.syncCalls)
        assertEquals(CloudSyncStatus.SYNCED, viewModel.uiState.value.syncState.status)
        assertEquals(3, viewModel.uiState.value.syncState.syncedPlantCount)

        viewModel.signOut()
        assertEquals(AccountState.SignedOut, viewModel.uiState.value.accountState)
        assertEquals(CloudSyncState(), viewModel.uiState.value.syncState)
        assertEquals(1, fakeCloudSync.clearMetadataCalls)
        assertNull(viewModel.uiState.value.pendingReauthForDelete)
        assertEquals(
            "Signed out. Local conservatory data stays safe on this device.",
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun deleteAccount_happyPath_deletesCloudDataBeforeAuthDelete() = runTest(testDispatcher) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.signInWithEmail("clara@botany.org", "fern-pass")
        viewModel.syncNow()
        eventLog.clear()

        viewModel.requestDeleteAccount()

        assertEquals(
            listOf("cloud:delete:uid-email", "auth:delete:uid-email"),
            eventLog,
        )
        assertEquals(AccountState.SignedOut, viewModel.uiState.value.accountState)
        assertEquals(CloudSyncState(), viewModel.uiState.value.syncState)
        assertNull(viewModel.uiState.value.pendingReauthForDelete)
        assertEquals(
            "Cloud account deleted. Returned to offline mode.",
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun deleteAccount_requiresRecentLogin_waitsForReauthBeforeDeletingCloudData() = runTest(testDispatcher) {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }

        viewModel.signInWithEmail("clara@botany.org", "fern-pass")
        viewModel.syncNow()
        fakeAuth.requireRecentLoginBeforeDelete = true
        eventLog.clear()

        viewModel.requestDeleteAccount()

        val pending = viewModel.uiState.value.pendingReauthForDelete
        assertTrue(pending is DeleteAccountResult.RequiresRecentLogin)
        assertEquals(AuthProviderKind.EMAIL, pending?.providerKind)
        assertTrue(fakeCloudSync.deleteCalls.isEmpty())
        assertTrue(viewModel.uiState.value.accountState is AccountState.SignedIn)

        viewModel.reauthenticatePasswordAndDelete("fern-pass")

        assertEquals(
            listOf("auth:reauth:password", "cloud:delete:uid-email", "auth:delete:uid-email"),
            eventLog,
        )
        assertNull(viewModel.uiState.value.pendingReauthForDelete)
        assertEquals(AccountState.SignedOut, viewModel.uiState.value.accountState)
        assertEquals(CloudSyncState(), viewModel.uiState.value.syncState)
        assertEquals(
            "Cloud account deleted. Returned to offline mode.",
            viewModel.uiState.value.statusMessage,
        )
    }
}

private class FakeAccountAuthRepository(
    private val eventLog: MutableList<String>,
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()
    override val isFirebaseConfigured: Boolean = true
    override val supportsCloudAccounts: Boolean = true

    var requireRecentLoginBeforeDelete: Boolean = false
    val resetEmails = mutableListOf<String>()

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-google",
                displayName = "Google Botanist",
                email = "google@botany.org",
                provider = "Google",
                providerKind = AuthProviderKind.GOOGLE,
                isPreviewSession = false,
            )
        _accountState.value = signedIn
        eventLog += "auth:signin:google"
        return Result.success(signedIn)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email",
                displayName = email.substringBefore("@"),
                email = email.trim(),
                provider = "Email & Password",
                providerKind = AuthProviderKind.EMAIL,
                isPreviewSession = false,
            )
        _accountState.value = signedIn
        eventLog += "auth:signin:email"
        return Result.success(signedIn)
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-created",
                displayName = displayName.ifBlank { email.substringBefore("@") },
                email = email.trim(),
                provider = "Email & Password",
                providerKind = AuthProviderKind.EMAIL,
                isPreviewSession = false,
            )
        _accountState.value = signedIn
        eventLog += "auth:create:email"
        return Result.success(signedIn)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        resetEmails += email
        eventLog += "auth:reset"
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithGoogle(activity: Activity?): Result<Unit> {
        requireRecentLoginBeforeDelete = false
        eventLog += "auth:reauth:google"
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        requireRecentLoginBeforeDelete = false
        eventLog += "auth:reauth:password"
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        eventLog += "auth:signout"
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        return when {
            current == null -> DeleteAccountResult.Failure("No signed-in account found.")
            requireRecentLoginBeforeDelete ->
                DeleteAccountResult.RequiresRecentLogin(
                    providerKind = current.providerKind,
                    email = current.email,
                    message = "Please verify your sign-in before deleting your account.",
                )
            else -> {
                val cleanup = beforeAuthDelete(current.uid)
                if (cleanup.isFailure) {
                    DeleteAccountResult.Failure(cleanup.exceptionOrNull()?.message ?: "Cloud cleanup failed")
                } else {
                    eventLog += "auth:delete:${current.uid}"
                    _accountState.value = AccountState.SignedOut
                    DeleteAccountResult.Success
                }
            }
        }
    }
}

private class FakeCloudSyncRepository(
    private val eventLog: MutableList<String>,
) : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()
    override val isCloudSyncSupported: Boolean = true

    val syncCalls = mutableListOf<Pair<String, Boolean>>()
    val deleteCalls = mutableListOf<Pair<String, Boolean>>()
    var clearMetadataCalls = 0

    override suspend fun syncNow(uid: String, isPreviewSession: Boolean): Result<CloudSyncState> {
        syncCalls += uid to isPreviewSession
        eventLog += "cloud:sync:$uid"
        val synced =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = 1_750_000_000_000L,
                syncedPlantCount = 3,
                message = "Synced 3 plants to cloud",
            )
        _syncState.value = synced
        return Result.success(synced)
    }

    override suspend fun deleteUserCloudData(uid: String, isPreviewSession: Boolean): Result<Unit> {
        deleteCalls += uid to isPreviewSession
        eventLog += "cloud:delete:$uid"
        _syncState.value = CloudSyncState()
        return Result.success(Unit)
    }

    override suspend fun clearLocalSyncMetadata() {
        clearMetadataCalls++
        _syncState.value = CloudSyncState()
    }
}
