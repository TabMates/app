package de.tabmates.core.presentation.biometric

import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Biometric
import androidx.biometric.AuthenticationResult
import androidx.biometric.BiometricPrompt
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import de.tabmates.core.domain.biometric.BiometricResult

@Composable
actual fun rememberBiometricLauncher(onResult: (BiometricResult) -> Unit): BiometricLauncher {
    val launcher = rememberAuthenticationLauncher { result -> onResult(result.toBiometricResult()) }
    return remember(launcher) {
        object : BiometricLauncher {
            override val requiresUserGesture = false

            override fun launch(
                title: String,
                reason: String,
            ) {
                launcher.launch(
                    AuthenticationRequest.biometricRequest(title, Biometric.Fallback.DeviceCredential) {
                        setSubtitle(reason)
                        // Class 3 is only needed to unlock keys, and Android 9 and 10 cannot
                        // combine it with the PIN fallback.
                        setMinStrength(Biometric.Strength.Class2)
                    },
                )
            }
        }
    }
}

private fun AuthenticationResult.toBiometricResult(): BiometricResult =
    when (this) {
        is AuthenticationResult.Success -> {
            BiometricResult.SUCCESS
        }

        is AuthenticationResult.Error -> {
            when (errorCode) {
                BiometricPrompt.ERROR_USER_CANCELED,
                BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                BiometricPrompt.ERROR_CANCELED,
                -> BiometricResult.CANCELLED

                else -> BiometricResult.FAILED
            }
        }

        is AuthenticationResult.CustomFallbackSelected -> {
            BiometricResult.CANCELLED
        }
    }
