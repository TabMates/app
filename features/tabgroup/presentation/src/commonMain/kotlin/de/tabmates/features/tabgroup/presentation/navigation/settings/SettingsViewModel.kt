package de.tabmates.features.tabgroup.presentation.navigation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.tabmates.core.domain.auth.SessionStorage
import de.tabmates.core.domain.auth.UserType
import de.tabmates.core.domain.auth.initials
import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricDevice
import de.tabmates.core.domain.biometric.BiometricResult
import de.tabmates.core.domain.preferences.AppPreferencesRepository
import de.tabmates.core.domain.preferences.ThemeMode
import de.tabmates.core.domain.util.onSuccess
import de.tabmates.features.authentication.domain.AuthService
import de.tabmates.features.notifications.domain.NotificationPermissionController
import de.tabmates.features.notifications.domain.NotificationPermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Duration.Companion.seconds

@KoinViewModel
class SettingsViewModel(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val authService: AuthService,
    private val notificationPermissionController: NotificationPermissionController,
    private val biometricDevice: BiometricDevice,
    sessionStorage: SessionStorage,
) : ViewModel() {
    private val pendingMigrationEmail = MutableStateFlow<String?>(null)

    private val biometricAvailability = MutableStateFlow(BiometricAvailability.UNSUPPORTED)

    private val hasAppLockVerificationFailed = MutableStateFlow(false)

    private val appLock =
        combine(
            appPreferencesRepository.appLockEnabled(),
            biometricAvailability,
            hasAppLockVerificationFailed,
            ::AppLockSetting,
        )

    // Grouped because `combine` has typed overloads for up to five flows.
    private val notifications =
        combine(
            appPreferencesRepository.notificationsEnabled(),
            notificationPermissionController.status,
            ::Pair,
        )

    val state: StateFlow<SettingsState> =
        combine(
            sessionStorage.authState,
            appPreferencesRepository.themeMode(),
            notifications,
            pendingMigrationEmail,
            appLock,
        ) { auth, themeMode, (notificationsEnabled, permissionStatus), migrationEmail, appLock ->
            val user = auth?.user
            SettingsState(
                isLoading = false,
                username = user?.username.orEmpty(),
                email = user?.email.orEmpty(),
                initials = user?.initials.orEmpty(),
                userId = user?.id.orEmpty(),
                isRegistered = user?.userType == UserType.REGISTERED,
                pendingMigrationEmail = migrationEmail,
                themeMode = themeMode,
                notificationsEnabled = notificationsEnabled,
                notificationsPermissionBlocked = permissionStatus == NotificationPermissionStatus.DENIED,
                appLock = appLock,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = SettingsState(),
        )

    init {
        refreshNotificationPermission()
        refreshBiometricAvailability()
        refreshAccount()
    }

    /** Re-read OS permission (call when the screen resumes — user may change it in settings). */
    fun refreshNotificationPermission() {
        viewModelScope.launch { notificationPermissionController.refresh() }
    }

    /** Re-read whether a screen lock is set up (call when the screen resumes, for the same reason). */
    fun refreshBiometricAvailability() {
        viewModelScope.launch {
            val availability = biometricDevice.availability()
            biometricAvailability.update { availability }
        }
    }

    /**
     * Re-reads the account (call when the screen resumes).
     *
     * An anonymous account becomes registered by confirming an emailed link, which usually happens
     * on whatever device the mailbox is on — so this device only learns about it by asking. The
     * failure case is deliberately silent: this decorates the screen, it does not gate it.
     */
    fun refreshAccount() {
        viewModelScope.launch {
            authService.refreshAccount().onSuccess { account ->
                // `pendingEmail` means an unconfirmed *change* of address for a registered user and
                // an unconfirmed *migration* for an anonymous one, so only the latter belongs here.
                pendingMigrationEmail.update {
                    account.pendingEmail.takeIf { account.user.userType == UserType.ANONYMOUS }
                }
            }
        }
    }

    fun onOpenNotificationSettings() {
        notificationPermissionController.openSettings()
    }

    fun onThemeSelected(mode: ThemeMode) {
        viewModelScope.launch { appPreferencesRepository.setThemeMode(mode) }
    }

    fun onNotificationsToggle(enabled: Boolean) {
        viewModelScope.launch { appPreferencesRepository.setNotificationsEnabled(enabled) }
    }

    /**
     * Turning the lock on goes through the prompt first, so a device whose prompt does not work
     * cannot lock the user out of the app.
     */
    fun onAppLockVerified(result: BiometricResult) {
        hasAppLockVerificationFailed.update { result == BiometricResult.FAILED }
        if (result == BiometricResult.SUCCESS) {
            viewModelScope.launch { appPreferencesRepository.setAppLockEnabled(true) }
        }
    }

    fun onAppLockDisabled() {
        hasAppLockVerificationFailed.update { false }
        viewModelScope.launch {
            appPreferencesRepository.setAppLockEnabled(false)
            biometricDevice.forget()
        }
    }
}
