package de.tabmates.core.data.di

import android.content.Context
import de.tabmates.core.data.biometric.AndroidBiometricDevice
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
    fun provideBiometricDevice(context: Context): BiometricDevice = AndroidBiometricDevice(context)

    @Single
    @Named("prefs")
    fun providePrefsKSafe(context: Context): KSafe =
        KSafe(
            context = context,
            fileName = "prefs",
        )

    @Single
    @Named("vault")
    fun provideVaultKSafe(context: Context): KSafe =
        KSafe(
            context = context,
            fileName = "vault",
        )
}
