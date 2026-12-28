package de.tabmates.composeapp.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.tabmates.core.domain.auth.SessionStorage
import de.tabmates.core.domain.auth.StaleSessionStore
import de.tabmates.core.domain.auth.UserType
import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricDevice
import de.tabmates.core.domain.biometric.BiometricResult
import de.tabmates.core.domain.preferences.AppPreferencesRepository
import de.tabmates.core.domain.sync.LocalDataResetter
import de.tabmates.core.domain.sync.PendingWrites
import de.tabmates.features.authentication.domain.AuthService
import de.tabmates.features.tabgroup.presentation.navigation.profile.AccountSignOut
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Decides whether the app is covered by the lock screen.
 *
 * This only guards the UI against someone holding an unlocked device. It does not encrypt anything,
 * and the app keeps syncing behind it.
 */
@KoinViewModel
class AppLockViewModel(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val sessionStorage: SessionStorage,
    private val staleSessionStore: StaleSessionStore,
    private val biometricDevice: BiometricDevice,
    private val pendingWrites: PendingWrites,
    private val accountSignOut: AccountSignOut,
    private val authService: AuthService,
    private val localDataResetter: LocalDataResetter,
) : ViewModel() {
    private val _state = MutableStateFlow(AppLockState())
    val state: StateFlow<AppLockState> = _state.asStateFlow()

    private val promptChannel = Channel<Unit>(Channel.CONFLATED)

    /** Asks the UI to open the prompt without waiting for a tap. */
    val promptRequests = promptChannel.receiveAsFlow()

    private var backgroundedAt: Instant? = null

    // Wall clock on purpose: a monotonic one stands still while the phone sleeps, which would leave
    // the app open after a night on the table.
    internal var clock: Clock = Clock.System

    init {
        observeSetting()
        observeSession()
    }

    private fun observeSetting() {
        appPreferencesRepository
            .appLockEnabled()
            .onEach { enabled ->
                _state.update { it.copy(isEnabled = enabled) }
                when {
                    !enabled -> unlock()
                    // Only a launch starts out locked. Turning the setting on just took a
                    // successful prompt, so asking again right away would be absurd.
                    _state.value.status == AppLockStatus.RESOLVING -> if (hasLocalSession()) lock() else unlock()
                }
            }.launchIn(viewModelScope)
    }

    private fun observeSession() {
        // An expired session counts: its data is still on the device and the app opens on it.
        combine(sessionStorage.authState, staleSessionStore.state) { _, _ -> hasLocalSession() }
            .onEach { hasSession ->
                if (!hasSession && _state.value.status == AppLockStatus.LOCKED) unlock()
            }.launchIn(viewModelScope)
    }

    /** Called whenever the lock screen appears. */
    fun onLockShown() {
        viewModelScope.launch {
            if (biometricDevice.availability() == BiometricAvailability.AVAILABLE) {
                requestPrompt()
            } else {
                // The screen lock is gone, so no prompt could ever succeed again, and removing it
                // took the very PIN this would ask for. Staying locked would only cost the owner
                // their data. The setting is kept, so the lock returns along with the screen lock.
                unlock()
            }
        }
    }

    /** @return whether to open the prompt; false while one is already up. */
    fun onPromptOpening(): Boolean {
        if (_state.value.status != AppLockStatus.LOCKED || _state.value.isAuthenticating) return false
        _state.update { it.copy(isAuthenticating = true, hasError = false) }
        return true
    }

    fun onPromptResult(result: BiometricResult) {
        _state.update { it.copy(isAuthenticating = false, hasError = result == BiometricResult.FAILED) }
        if (result == BiometricResult.SUCCESS) unlock()
    }

    fun onEnteredBackground() {
        // Older Android versions ask for the PIN on a separate screen, which stops ours.
        if (_state.value.isAuthenticating) return
        backgroundedAt = clock.now()
    }

    fun onEnteredForeground() {
        val since = backgroundedAt ?: return
        backgroundedAt = null
        when (_state.value.status) {
            AppLockStatus.LOCKED -> requestPrompt()

            AppLockStatus.UNLOCKED -> {
                // Outside the range also covers a clock that was set back in the meantime.
                val isWithinGracePeriod = clock.now() - since in Duration.ZERO..<GRACE_PERIOD
                if (_state.value.isEnabled && hasLocalSession() && !isWithinGracePeriod) lock()
            }

            AppLockStatus.RESOLVING -> Unit
        }
    }

    fun onSignOutClick() {
        viewModelScope.launch {
            val userType = sessionStorage.get()?.user?.userType ?: staleSessionStore.get()?.userType
            val isRegistered = userType == UserType.REGISTERED
            val pendingWriteCount = pendingWrites.observeCount().first()
            if (isRegistered && pendingWriteCount == 0) {
                signOut()
            } else {
                _state.update {
                    it.copy(
                        showSignOutDialog = true,
                        isRegistered = isRegistered,
                        pendingWriteCount = pendingWriteCount,
                    )
                }
            }
        }
    }

    fun onDismissSignOutDialog() {
        _state.update { it.copy(showSignOutDialog = false) }
    }

    fun onConfirmSignOut() {
        viewModelScope.launch { signOut() }
    }

    private suspend fun signOut() {
        if (_state.value.isSigningOut) return
        _state.update { it.copy(showSignOutDialog = false, isSigningOut = true) }
        if (sessionStorage.get() != null) {
            accountSignOut.signOut()
        } else {
            // Expired session: nothing left to revoke. Same order as switching accounts on the
            // re-auth screen, where it is explained.
            localDataResetter.resetLocalData()
            authService.clearCachedTokens()
            staleSessionStore.clear()
        }
        // Whoever has to leave this way could not get past the prompt, so do not put them in front
        // of it again after they sign back in. Only now: turning the lock off uncovers the app, and
        // until here the account was still in it.
        appPreferencesRepository.setAppLockEnabled(false)
        biometricDevice.forget()
        _state.update { it.copy(isSigningOut = false) }
    }

    private fun requestPrompt() {
        promptChannel.trySend(Unit)
    }

    private fun lock() {
        _state.update { it.copy(status = AppLockStatus.LOCKED, hasError = false) }
    }

    private fun unlock() {
        val hasSession = hasLocalSession()
        _state.update {
            val isAccountGone = it.status == AppLockStatus.LOCKED && !hasSession
            it.copy(
                status = AppLockStatus.UNLOCKED,
                hasBeenUnlocked = true,
                contentGeneration = if (isAccountGone) it.contentGeneration + 1 else it.contentGeneration,
                showSignOutDialog = false,
            )
        }
    }

    private fun hasLocalSession(): Boolean = sessionStorage.get() != null || staleSessionStore.get() != null

    private companion object {
        // Looking something up in another app should not cost a prompt.
        private val GRACE_PERIOD = 30.seconds
    }
}
