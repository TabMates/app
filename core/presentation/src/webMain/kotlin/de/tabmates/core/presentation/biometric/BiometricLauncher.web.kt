package de.tabmates.core.presentation.biometric

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import de.tabmates.core.domain.biometric.BiometricResult
import eu.anifantakis.lib.ksafe.biometrics.KSafeBiometrics
import kotlinx.coroutines.launch

// The browser words the dialog itself. The title it takes becomes the passkey's permanent name in
// the user's password manager, so it is the app's name and not whatever this prompt is about.
private const val PASSKEY_NAME = "TabMates"

@Composable
actual fun rememberBiometricLauncher(onResult: (BiometricResult) -> Unit): BiometricLauncher {
    val currentOnResult by rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()
    return remember(scope) {
        object : BiometricLauncher {
            override val requiresUserGesture = true

            override fun launch(
                title: String,
                reason: String,
            ) {
                scope.launch {
                    val verified = KSafeBiometrics.verifyBiometric(reason = reason, title = PASSKEY_NAME)
                    // A plain boolean: backing out and failing look the same here.
                    currentOnResult(if (verified) BiometricResult.SUCCESS else BiometricResult.FAILED)
                }
            }
        }
    }
}
