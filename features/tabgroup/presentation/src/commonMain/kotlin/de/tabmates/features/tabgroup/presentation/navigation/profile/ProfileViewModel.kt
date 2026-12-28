package de.tabmates.features.tabgroup.presentation.navigation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.tabmates.core.domain.auth.SessionStorage
import de.tabmates.core.domain.auth.UserType
import de.tabmates.core.domain.auth.initials
import de.tabmates.core.domain.sync.PendingWrites
import de.tabmates.core.domain.util.onSuccess
import de.tabmates.features.authentication.domain.AuthService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.time.Duration.Companion.seconds

@KoinViewModel
class ProfileViewModel(
    sessionStorage: SessionStorage,
    private val authService: AuthService,
    private val accountSignOut: AccountSignOut,
    pendingWrites: PendingWrites,
) : ViewModel() {
    private val showSignOutDialog = MutableStateFlow(false)

    private val pendingMigrationEmail = MutableStateFlow<String?>(null)

    val state: StateFlow<ProfileState> =
        combine(
            sessionStorage.authState,
            pendingWrites.observeCount(),
            showSignOutDialog,
            pendingMigrationEmail,
        ) { auth, pendingWriteCount, showDialog, migrationEmail ->
            val user = auth?.user
            ProfileState(
                isLoading = false,
                username = user?.username.orEmpty(),
                email = user?.email.orEmpty(),
                initials = user?.initials.orEmpty(),
                userId = user?.id.orEmpty(),
                isRegistered = user?.userType == UserType.REGISTERED,
                pendingMigrationEmail = migrationEmail,
                pendingWriteCount = pendingWriteCount,
                showSignOutDialog = showDialog,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = ProfileState(),
        )

    init {
        refreshAccount()
    }

    /**
     * Re-reads the account (call when the screen resumes).
     *
     * An anonymous account becomes registered by confirming an emailed link, which usually happens
     * on whatever device the mailbox is on — so this device only learns about it by asking. The
     * failure case is deliberately silent: this decorates the screen, it does not gate it.
     */
    fun refreshAccount() {
        viewModelScope.launch {
            authService.refreshAccount().onSuccess { account ->
                // `pendingEmail` means an unconfirmed *change* of address for a registered user and
                // an unconfirmed *migration* for an anonymous one, so only the latter belongs here.
                pendingMigrationEmail.update {
                    account.pendingEmail.takeIf { account.user.userType == UserType.ANONYMOUS }
                }
            }
        }
    }

    private val eventChannel = Channel<ProfileEvent>()
    val events = eventChannel.receiveAsFlow()

    /**
     * Signing out wipes this device's local data, including writes that never reached the server,
     * so anything still queued has to be confirmed away rather than silently dropped. An anonymous
     * account is always confirmed: it only exists on this device and has no credentials to sign
     * back in with, so signing out destroys it outright.
     */
    fun onSignOutClick() {
        if (state.value.pendingWriteCount > 0 || !state.value.isRegistered) {
            showSignOutDialog.update { true }
        } else {
            signOut()
        }
    }

    fun onDismissSignOutDialog() {
        showSignOutDialog.update { false }
    }

    fun onConfirmSignOut() {
        showSignOutDialog.update { false }
        signOut()
    }

    private fun signOut() {
        viewModelScope.launch {
            accountSignOut.signOut()
            eventChannel.send(ProfileEvent.SignedOut)
        }
    }
}
