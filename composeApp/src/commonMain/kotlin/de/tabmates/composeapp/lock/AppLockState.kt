package de.tabmates.composeapp.lock

enum class AppLockStatus {
    /** The setting has not been read yet, so it is unknown whether anything may be shown. */
    RESOLVING,

    LOCKED,

    UNLOCKED,
}

data class AppLockState(
    val status: AppLockStatus = AppLockStatus.RESOLVING,
    val isEnabled: Boolean = false,
    /** Held back until the first unlock, so nothing else competes with the biometric prompt. */
    val hasBeenUnlocked: Boolean = false,
    /**
     * Goes up when the account was signed out from the lock screen. The screens kept behind the
     * lock belong to that account and must not come back.
     */
    val contentGeneration: Int = 0,
    val isAuthenticating: Boolean = false,
    val hasError: Boolean = false,
    // Guests lose their account by signing out, so claiming one is the cautious default.
    val isRegistered: Boolean = false,
    val pendingWriteCount: Int = 0,
    val showSignOutDialog: Boolean = false,
    val isSigningOut: Boolean = false,
) {
    /** The lock screen itself has nothing to hide. */
    val isHiddenFromRecents: Boolean
        get() = isEnabled && status != AppLockStatus.LOCKED
}
