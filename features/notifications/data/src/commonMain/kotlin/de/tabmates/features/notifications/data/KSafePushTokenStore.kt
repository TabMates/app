package de.tabmates.features.notifications.data

import de.tabmates.core.data.security.SecureStore
import org.koin.core.annotation.Single

/** Keeps the tokens **encrypted** via [SecureStore] (the shared vault). */
@Single(binds = [PushTokenStore::class])
class KSafePushTokenStore(
    secureStore: SecureStore,
) : PushTokenStore {
    private var token: String? by secureStore(null, key = "pushToken")
    private var pending: Set<String> by secureStore(emptySet(), key = "pushTokenPendingRemovals")

    override fun lastRegistered(): String? = token

    override fun setLastRegistered(value: String?) {
        token = value
    }

    override fun pendingRemovals(): Set<String> = pending

    override fun setPendingRemovals(value: Set<String>) {
        pending = value
    }
}
