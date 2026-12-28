package de.tabmates.features.tabgroup.presentation.navigation.settings

import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.preferences.ThemeMode

data class SettingsState(
    val isLoading: Boolean = true,
    val username: String = "",
    val email: String = "",
    val initials: String = "",
    /** Seeds the avatar color, so it matches this account everywhere else. */
    val userId: String = "",
    // Anonymous users have no email to show on the card, and something to gain from the upgrade.
    val isRegistered: Boolean = true,
    // Set while an anonymous account has asked to become a registered one and the emailed
    // confirmation link is still unredeemed.
    val pendingMigrationEmail: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    // OS notification permission is denied -> disable the toggle and show a banner.
    val notificationsPermissionBlocked: Boolean = false,
    val appLock: AppLockSetting = AppLockSetting(),
)

data class AppLockSetting(
    val isEnabled: Boolean = false,
    // UNSUPPORTED hides the setting, NOT_ENROLLED disables it and says why.
    val availability: BiometricAvailability = BiometricAvailability.UNSUPPORTED,
    /** Turning it on asks once first; that prompt failed. */
    val hasVerificationFailed: Boolean = false,
)
