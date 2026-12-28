package de.tabmates.core.data.biometric

import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricDevice
import kotlinx.cinterop.ExperimentalForeignApi
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication

/** The policy falls back to the passcode, so it is only unavailable while no passcode is set. */
class AppleBiometricDevice : BiometricDevice {
    @OptIn(ExperimentalForeignApi::class)
    override suspend fun availability(): BiometricAvailability =
        if (LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)) {
            BiometricAvailability.AVAILABLE
        } else {
            BiometricAvailability.NOT_ENROLLED
        }

    override fun forget() = Unit
}
