package de.tabmates.core.presentation.biometric

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import de.tabmates.core.domain.biometric.BiometricResult

/** Shows the system's "is this really you" prompt, with the device PIN or password as fallback. */
@Stable
interface BiometricLauncher {
    /** Browsers reject a prompt that no tap started, so there it must not open on its own. */
    val requiresUserGesture: Boolean

    /** Only Android shows both texts: iOS and desktop show just [reason], browsers neither. */
    fun launch(
        title: String,
        reason: String,
    )
}

/**
 * Only launch this while `BiometricDevice.availability()` is `AVAILABLE`: without a usable prompt,
 * desktop and web report success without having asked anyone.
 */
@Composable
expect fun rememberBiometricLauncher(onResult: (BiometricResult) -> Unit): BiometricLauncher
