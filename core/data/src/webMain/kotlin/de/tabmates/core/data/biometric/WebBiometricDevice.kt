package de.tabmates.core.data.biometric

import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricDevice
import eu.anifantakis.lib.ksafe.biometrics.KSafeBiometrics
import eu.anifantakis.lib.ksafe.biometrics.KSafeBiometricsWeb

/** A WebAuthn passkey that never leaves the device; no server is involved. */
class WebBiometricDevice : BiometricDevice {
    override suspend fun availability(): BiometricAvailability =
        if (KSafeBiometrics.biometricsAvailable()) {
            BiometricAvailability.AVAILABLE
        } else {
            BiometricAvailability.UNSUPPORTED
        }

    override fun forget() = KSafeBiometricsWeb.resetRegistration()
}
