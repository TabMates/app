package de.tabmates.features.notifications.data

import de.tabmates.core.domain.logging.TabMatesLogger
import de.tabmates.core.domain.util.onFailure
import de.tabmates.core.domain.util.onSuccess
import de.tabmates.features.notifications.domain.DevicePlatform
import de.tabmates.features.notifications.domain.NotificationService
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

/**
 * Serializes device-token registration against logout, so that nothing can register the device
 * again once [deactivate] has begun.
 */
class PushTokenRegistrar(
    private val notificationService: NotificationService,
    private val tokenStore: PushTokenStore,
    private val platform: DevicePlatform,
    private val logger: TabMatesLogger,
) {
    private val mutex = Mutex()

    @Volatile
    private var isActive = false

    fun activate() {
        isActive = true
    }

    /** Registers [token] unless it already is; [force] re-sends it, e.g. after a locale change. */
    suspend fun register(
        token: String,
        force: Boolean = false,
    ) {
        mutex.withLock {
            if (!isActive) return
            if (!force && token == tokenStore.lastRegistered()) return
            notificationService
                .registerDevice(token, platform)
                .onSuccess {
                    tokenStore.setLastRegistered(token)
                    tokenStore.setPendingRemovals(tokenStore.pendingRemovals() - token)
                }.onFailure { logger.warning(TAG, "Device registration failed: $it") }
        }
    }

    /**
     * Blocks further registrations, waits for a running one and unregisters every token the backend
     * may hold. [currentToken] can differ from the stored one when registering a rotated token
     * failed. It is only queried while active: before that the messaging SDK is not initialized.
     * Tokens that could not be removed are kept and retried by the next call.
     */
    suspend fun deactivate(currentToken: suspend () -> String?) {
        val wasActive = isActive
        isActive = false
        mutex.withLock {
            val current = if (wasActive) currentToken() else null
            val tokens = tokenStore.pendingRemovals() + setOfNotNull(tokenStore.lastRegistered(), current)
            // Stored before the requests, so that an interrupted removal is retried as well.
            tokenStore.setPendingRemovals(tokens)
            // Clear regardless so the next login always re-registers.
            tokenStore.setLastRegistered(null)
            tokens.forEach { token ->
                notificationService
                    .unregisterDevice(token)
                    .onSuccess { tokenStore.setPendingRemovals(tokenStore.pendingRemovals() - token) }
                    .onFailure { logger.warning(TAG, "Device unregistration failed: $it") }
            }
        }
    }

    private companion object {
        private const val TAG = "PushNotifications"
    }
}
