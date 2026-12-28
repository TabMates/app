package de.tabmates.core.data.biometric

import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricDevice
import eu.anifantakis.lib.ksafe.biometrics.KSafeBiometrics

/** Touch ID or the login password on macOS, Windows Hello on Windows, nothing on Linux. */
class DesktopBiometricDevice : BiometricDevice {
    override suspend fun availability(): BiometricAvailability =
        when {
            KSafeBiometrics.biometricsAvailable() -> BiometricAvailability.AVAILABLE

            // Windows Hello is opt-in, so "no" there means the user can still set it up.
            isWindows() -> BiometricAvailability.NOT_ENROLLED

            else -> BiometricAvailability.UNSUPPORTED
        }

    override fun forget() = Unit

    private fun isWindows(): Boolean = System.getProperty("os.name").orEmpty().startsWith("Windows")
}
