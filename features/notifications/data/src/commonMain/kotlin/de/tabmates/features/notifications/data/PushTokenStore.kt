package de.tabmates.features.notifications.data

interface PushTokenStore {
    /** The device token last registered with the backend, to skip redundant registrations. */
    fun lastRegistered(): String?

    fun setLastRegistered(value: String?)

    /** Tokens the backend may still hold although they should be gone, to retry removing them. */
    fun pendingRemovals(): Set<String>

    fun setPendingRemovals(value: Set<String>)
}
