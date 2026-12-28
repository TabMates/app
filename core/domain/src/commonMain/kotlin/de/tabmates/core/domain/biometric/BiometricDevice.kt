package de.tabmates.core.domain.biometric

/** Whether this device can check who is holding it. */
enum class BiometricAvailability {
    /** The prompt can be shown: a biometric or its PIN/password fallback is set up. */
    AVAILABLE,

    /** Supported here, but the user has not set up a screen lock yet. */
    NOT_ENROLLED,

    /** This platform has nothing to show, e.g. desktop Linux or a browser without WebAuthn. */
    UNSUPPORTED,
}

/** How a single prompt ended. */
enum class BiometricResult {
    SUCCESS,

    /** The user backed out. Only Android and iOS can tell this apart from [FAILED]. */
    CANCELLED,

    FAILED,
}

/**
 * What the device offers for confirming its owner. The prompt itself is Compose-side
 * (`rememberBiometricLauncher` in `:core:presentation`), because Android ties it to the activity.
 */
interface BiometricDevice {
    suspend fun availability(): BiometricAvailability

    /**
     * Drops whatever the platform keeps between prompts. Call it when the app lock is turned off:
     * the browser remembers a passkey, and one the user has since deleted would fail every prompt.
     */
    fun forget()
}
