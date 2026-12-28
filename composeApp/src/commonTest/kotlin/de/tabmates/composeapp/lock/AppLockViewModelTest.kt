package de.tabmates.composeapp.lock

import app.cash.turbine.test
import de.tabmates.composeapp.session.FakeLocalDataResetter
import de.tabmates.composeapp.session.FakePendingWrites
import de.tabmates.composeapp.session.FakeStaleSessionStore
import de.tabmates.composeapp.session.staleSession
import de.tabmates.composeapp.session.user
import de.tabmates.core.domain.auth.AuthInfo
import de.tabmates.core.domain.auth.UserType
import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricResult
import de.tabmates.core.domain.preferences.AppLanguage
import de.tabmates.core.domain.preferences.AppPreferencesRepository
import de.tabmates.core.domain.preferences.ThemeMode
import de.tabmates.core.domain.util.DataError
import de.tabmates.core.domain.util.EmptyResult
import de.tabmates.core.testing.biometric.FakeBiometricDevice
import de.tabmates.features.authentication.testing.FakeAuthService
import de.tabmates.features.authentication.testing.FakeSessionStorage
import de.tabmates.features.notifications.domain.PushNotificationController
import de.tabmates.features.tabgroup.presentation.navigation.profile.AccountSignOut
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AppLockViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    private val preferences = FakePreferences()
    private val sessionStorage = FakeSessionStorage(authInfo())
    private val staleSessionStore = FakeStaleSessionStore()
    private val biometricDevice = FakeBiometricDevice()
    private val localDataResetter = FakeLocalDataResetter()
    private val fakeClock = FakeClock()
    private var authService = FakeAuthService()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun launchStaysOpenWhileTheSettingIsOff() =
        runTest(testDispatcher) {
            preferences.appLock.value = false
            assertEquals(AppLockStatus.UNLOCKED, createViewModel().state.value.status)
        }

    @Test
    fun launchIsLockedUntilThePromptSucceeds() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            assertEquals(AppLockStatus.LOCKED, viewModel.state.value.status)
            assertFalse(viewModel.state.value.hasBeenUnlocked)

            assertTrue(viewModel.onPromptOpening())
            viewModel.onPromptResult(BiometricResult.SUCCESS)

            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
            assertTrue(viewModel.state.value.hasBeenUnlocked)
            assertEquals(0, viewModel.state.value.contentGeneration)
        }

    @Test
    fun launchWithoutASessionHasNothingToLock() =
        runTest(testDispatcher) {
            sessionStorage.set(null)
            assertEquals(AppLockStatus.UNLOCKED, createViewModel().state.value.status)
        }

    @Test
    fun anExpiredSessionIsLockedToo() =
        runTest(testDispatcher) {
            // The app still opens on the local data then, so the lock has to hold as well.
            sessionStorage.set(null)
            staleSessionStore.set(staleSession())
            assertEquals(AppLockStatus.LOCKED, createViewModel().state.value.status)
        }

    @Test
    fun aSessionExpiringBehindTheLockDoesNotOpenIt() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()

            // Same order as the session invalidator.
            staleSessionStore.set(staleSession())
            sessionStorage.set(null)
            advanceUntilIdle()

            assertEquals(AppLockStatus.LOCKED, viewModel.state.value.status)
        }

    @Test
    fun onlyAFailedPromptShowsAnError() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onPromptOpening()
            viewModel.onPromptResult(BiometricResult.CANCELLED)
            assertEquals(AppLockStatus.LOCKED, viewModel.state.value.status)
            assertFalse(viewModel.state.value.hasError)

            viewModel.onPromptOpening()
            viewModel.onPromptResult(BiometricResult.FAILED)
            assertEquals(AppLockStatus.LOCKED, viewModel.state.value.status)
            assertTrue(viewModel.state.value.hasError)
        }

    @Test
    fun onlyOnePromptOpensAtATime() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            assertTrue(viewModel.onPromptOpening())
            assertFalse(viewModel.onPromptOpening())
        }

    @Test
    fun theLockScreenAsksForThePromptByItself() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.promptRequests.test {
                viewModel.onLockShown()
                awaitItem()
            }
        }

    @Test
    fun aRemovedScreenLockDoesNotLockTheOwnerOut() =
        runTest(testDispatcher) {
            biometricDevice.availability = BiometricAvailability.NOT_ENROLLED
            val viewModel = createViewModel()

            viewModel.onLockShown()
            advanceUntilIdle()

            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
            // Kept, so the lock is back as soon as the screen lock is.
            assertTrue(preferences.appLock.value)
        }

    @Test
    fun turningTheSettingOnDoesNotLockTheOpenApp() =
        runTest(testDispatcher) {
            preferences.appLock.value = false
            val viewModel = createViewModel()

            preferences.setAppLockEnabled(true)
            advanceUntilIdle()

            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
        }

    @Test
    fun theOpenAppIsHiddenFromRecentsWhileTheSettingIsOn() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            assertFalse(viewModel.state.value.isHiddenFromRecents)

            viewModel.onPromptOpening()
            viewModel.onPromptResult(BiometricResult.SUCCESS)
            assertTrue(viewModel.state.value.isHiddenFromRecents)

            preferences.setAppLockEnabled(false)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isHiddenFromRecents)
        }

    @Test
    fun aShortTripToAnotherAppStaysUnlocked() =
        runTest(testDispatcher) {
            val viewModel = createUnlockedViewModel()
            viewModel.leaveFor(29.seconds)
            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
        }

    @Test
    fun aLongerAbsenceLocksAgain() =
        runTest(testDispatcher) {
            val viewModel = createUnlockedViewModel()
            viewModel.leaveFor(30.seconds)
            assertEquals(AppLockStatus.LOCKED, viewModel.state.value.status)
        }

    @Test
    fun settingTheClockBackDoesNotExtendTheGracePeriod() =
        runTest(testDispatcher) {
            val viewModel = createUnlockedViewModel()
            viewModel.leaveFor((-1).hours)
            assertEquals(AppLockStatus.LOCKED, viewModel.state.value.status)
        }

    @Test
    fun anAbsenceWithTheSettingOffDoesNotLock() =
        runTest(testDispatcher) {
            preferences.appLock.value = false
            val viewModel = createViewModel()
            viewModel.leaveFor(1.hours)
            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
        }

    @Test
    fun returningToTheLockScreenAsksAgain() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.promptRequests.test {
                viewModel.leaveFor(1.seconds)
                awaitItem()
            }
        }

    @Test
    fun thePinScreenOfOlderAndroidVersionsIsNotAnAbsence() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()
            viewModel.onPromptOpening()

            // It replaces the app on screen; asking again on the way back would loop forever.
            viewModel.promptRequests.test {
                viewModel.leaveFor(1.hours)
                viewModel.onPromptResult(BiometricResult.CANCELLED)
                expectNoEvents()
            }
        }

    @Test
    fun registeredSignOutKeepsTheAccountAndTurnsTheLockOff() =
        runTest(testDispatcher) {
            val viewModel = createViewModel()

            viewModel.onSignOutClick()
            advanceUntilIdle()

            assertEquals(listOf("refresh"), authService.logoutCalls)
            assertTrue(authService.deleteAccountCalls.isEmpty())
            assertNull(sessionStorage.get())
            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
            assertFalse(preferences.appLock.value)
            assertEquals(1, biometricDevice.forgetCalls)
            // The screens left behind the lock belong to the account that is gone.
            assertEquals(1, viewModel.state.value.contentGeneration)
        }

    @Test
    fun guestSignOutIsConfirmedBeforeTheAccountIsDeleted() =
        runTest(testDispatcher) {
            sessionStorage.set(authInfo(UserType.ANONYMOUS))
            val viewModel = createViewModel()

            viewModel.onSignOutClick()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.showSignOutDialog)
            assertFalse(viewModel.state.value.isRegistered)
            assertTrue(authService.deleteAccountCalls.isEmpty())
            assertNotNull(sessionStorage.get())

            viewModel.onConfirmSignOut()
            advanceUntilIdle()

            assertEquals(listOf<String?>(null), authService.deleteAccountCalls)
            assertNull(sessionStorage.get())
        }

    @Test
    fun unsyncedChangesAreConfirmedForRegisteredUsersToo() =
        runTest(testDispatcher) {
            val viewModel = createViewModel(pendingWriteCount = 2)

            viewModel.onSignOutClick()
            advanceUntilIdle()

            assertTrue(viewModel.state.value.showSignOutDialog)
            assertTrue(viewModel.state.value.isRegistered)
            assertEquals(2, viewModel.state.value.pendingWriteCount)
            assertNotNull(sessionStorage.get())
        }

    @Test
    fun theAppStaysCoveredUntilSignOutHasFinished() =
        runTest(testDispatcher) {
            val serverReplied = CompletableDeferred<Unit>()
            authService =
                object : FakeAuthService() {
                    override suspend fun logout(refreshToken: String): EmptyResult<DataError.Remote> {
                        serverReplied.await()
                        return super.logout(refreshToken)
                    }
                }
            val viewModel = createViewModel()

            viewModel.onSignOutClick()
            advanceUntilIdle()

            // Tapping "sign out" must not reveal the groups while a slow server is still replying.
            assertEquals(AppLockStatus.LOCKED, viewModel.state.value.status)
            assertTrue(viewModel.state.value.isSigningOut)

            serverReplied.complete(Unit)
            advanceUntilIdle()

            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
            assertFalse(viewModel.state.value.isSigningOut)
        }

    @Test
    fun signingOutOfAnExpiredSessionWipesTheDevice() =
        runTest(testDispatcher) {
            sessionStorage.set(null)
            staleSessionStore.set(staleSession())
            val viewModel = createViewModel()

            viewModel.onSignOutClick()
            advanceUntilIdle()

            assertEquals(1, localDataResetter.resetCalls)
            assertEquals(1, authService.clearCachedTokensCalls)
            assertNull(staleSessionStore.get())
            assertTrue(authService.logoutCalls.isEmpty())
            assertEquals(AppLockStatus.UNLOCKED, viewModel.state.value.status)
        }

    private fun AppLockViewModel.leaveFor(duration: Duration) {
        onEnteredBackground()
        fakeClock.time += duration
        onEnteredForeground()
    }

    private fun createUnlockedViewModel(): AppLockViewModel =
        createViewModel().apply {
            onPromptOpening()
            onPromptResult(BiometricResult.SUCCESS)
        }

    private fun createViewModel(pendingWriteCount: Int = 0): AppLockViewModel =
        AppLockViewModel(
            appPreferencesRepository = preferences,
            sessionStorage = sessionStorage,
            staleSessionStore = staleSessionStore,
            biometricDevice = biometricDevice,
            pendingWrites = FakePendingWrites(pendingWriteCount),
            accountSignOut = AccountSignOut(sessionStorage, authService, NoOpPushNotificationController()),
            authService = authService,
            localDataResetter = localDataResetter,
        ).also { it.clock = fakeClock }

    private fun authInfo(userType: UserType = UserType.REGISTERED) =
        AuthInfo(accessToken = "access", refreshToken = "refresh", user = user(userType = userType))

    private class FakeClock(
        var time: Instant = Instant.fromEpochSeconds(1_800_000_000),
    ) : Clock {
        override fun now(): Instant = time
    }

    private class NoOpPushNotificationController : PushNotificationController {
        override fun start() = Unit

        override suspend fun refreshRegistration() = Unit

        override suspend fun stop() = Unit
    }

    private class FakePreferences : AppPreferencesRepository {
        val appLock = MutableStateFlow(true)

        override fun appLockEnabled(): Flow<Boolean> = appLock

        override suspend fun setAppLockEnabled(enabled: Boolean) {
            appLock.value = enabled
        }

        override fun themeMode(): Flow<ThemeMode> = flowOf(ThemeMode.SYSTEM)

        override suspend fun setThemeMode(mode: ThemeMode) = Unit

        override fun notificationsEnabled(): Flow<Boolean> = flowOf(true)

        override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit

        override fun appLanguage(): Flow<AppLanguage> = flowOf(AppLanguage.SYSTEM)

        override suspend fun setAppLanguage(language: AppLanguage) = Unit

        override fun androidAppPromoSnoozedUntil(): Flow<Instant?> = flowOf(null)

        override suspend fun snoozeAndroidAppPromo(until: Instant) = Unit

        override suspend fun lastCurrencySync(): Instant? = null

        override suspend fun setLastCurrencySync(instant: Instant?) = Unit
    }
}
