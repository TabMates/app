package de.tabmates.features.tabgroup.presentation.navigation.profile

import de.tabmates.core.domain.auth.SessionStorage
import de.tabmates.core.domain.auth.UserType
import de.tabmates.core.domain.util.Result
import de.tabmates.features.authentication.domain.AuthService
import de.tabmates.features.notifications.domain.PushNotificationController
import org.koin.core.annotation.Single

/** Ends the active session. Shared by the profile and the app lock, so both treat guests alike. */
@Single
class AccountSignOut(
    private val sessionStorage: SessionStorage,
    private val authService: AuthService,
    private val pushNotificationController: PushNotificationController,
) {
    suspend fun signOut() {
        // Unregister the device token while the session is still valid — the DELETE needs the
        // bearer token, and both calls below clear it. Doing this after would 401 and silently
        // leave a stale token on the server, so the device would keep receiving pushes.
        pushNotificationController.stop()
        val session = sessionStorage.get()
        // Nobody can get back into a guest account after this, so delete it instead of leaving
        // it behind on the server.
        val isGuestDeleted =
            session?.user?.userType == UserType.ANONYMOUS &&
                authService.deleteAccount(password = null) is Result.Success
        // Also the fallback when the deletion fails: offline, or refused because the account was
        // upgraded on another device. An orphaned guest is left to the server's inactivity sweep.
        if (!isGuestDeleted) {
            // Result intentionally ignored: a failed revoke leaves the refresh token live on the
            // server until it expires, which is the accepted cost of sign-out always working —
            // stranding the user in a signed-in app because the network was down is worse.
            authService.logout(session?.refreshToken.orEmpty())
        }
        sessionStorage.set(null)
    }
}
