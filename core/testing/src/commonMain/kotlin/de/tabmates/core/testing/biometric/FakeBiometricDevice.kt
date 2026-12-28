package de.tabmates.core.testing.biometric

import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricDevice

class FakeBiometricDevice(
    var availability: BiometricAvailability = BiometricAvailability.AVAILABLE,
) : BiometricDevice {
    var forgetCalls: Int = 0
        private set

    override suspend fun availability(): BiometricAvailability = availability

    override fun forget() {
        forgetCalls += 1
    }
}
