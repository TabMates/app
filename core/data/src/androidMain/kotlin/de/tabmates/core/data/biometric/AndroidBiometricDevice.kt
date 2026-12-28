package de.tabmates.core.data.biometric

import android.app.KeyguardManager
import android.content.Context
import de.tabmates.core.domain.biometric.BiometricAvailability
import de.tabmates.core.domain.biometric.BiometricDevice

/**
 * The prompt always accepts the screen lock as a fallback, and Android only lets a biometric be
 * enrolled on top of one, so having a screen lock is the whole question.
 */
class AndroidBiometricDevice(
    private val context: Context,
) : BiometricDevice {
    override suspend fun availability(): BiometricAvailability =
        if (context.getSystemService(KeyguardManager::class.java).isDeviceSecure) {
            BiometricAvailability.AVAILABLE
        } else {
            BiometricAvailability.NOT_ENROLLED
        }

    override fun forget() = Unit
}
