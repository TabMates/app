package de.tabmates.core.data.di

import de.tabmates.core.data.biometric.DesktopBiometricDevice
import de.tabmates.core.domain.biometric.BiometricDevice
import eu.anifantakis.lib.ksafe.KSafe
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Module
@Configuration
actual class PlatformCoreDataModule {
    @Single
    fun provideHttpClientEngine(): HttpClientEngine = OkHttp.create()

    @Single
    fun provideBiometricDevice(): BiometricDevice = DesktopBiometricDevice()

    @Single
    @Named("prefs")
    fun providePrefsKSafe(): KSafe =
        KSafe(
            fileName = "prefs",
        )

    @Single
    @Named("vault")
    fun provideVaultKSafe(): KSafe = KSafe(fileName = "vault")
}
