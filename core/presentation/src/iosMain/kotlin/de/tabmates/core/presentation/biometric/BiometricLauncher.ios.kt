package de.tabmates.core.presentation.biometric

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import de.tabmates.core.domain.biometric.BiometricResult
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAErrorAppCancel
import platform.LocalAuthentication.LAErrorSystemCancel
import platform.LocalAuthentication.LAErrorUserCancel
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import kotlin.coroutines.resume

@Composable
actual fun rememberBiometricLauncher(onResult: (BiometricResult) -> Unit): BiometricLauncher {
    val currentOnResult by rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()
    return remember(scope) {
        object : BiometricLauncher {
            override val requiresUserGesture = false

            override fun launch(
                title: String,
                reason: String,
            ) {
                // The system replies on a private queue; resuming in this scope brings the result
                // back to the main thread.
                scope.launch { currentOnResult(evaluateDeviceOwner(reason)) }
            }
        }
    }
}

private suspend fun evaluateDeviceOwner(reason: String): BiometricResult =
    suspendCancellableCoroutine { continuation ->
        val context = LAContext()
        continuation.invokeOnCancellation { context.invalidate() }
        context.evaluatePolicy(LAPolicyDeviceOwnerAuthentication, localizedReason = reason) { success, error ->
            val result =
                when {
                    success -> BiometricResult.SUCCESS
                    error?.code in cancelCodes -> BiometricResult.CANCELLED
                    else -> BiometricResult.FAILED
                }
            if (continuation.isActive) continuation.resume(result)
        }
    }

private val cancelCodes = setOf(LAErrorUserCancel, LAErrorSystemCancel, LAErrorAppCancel)
