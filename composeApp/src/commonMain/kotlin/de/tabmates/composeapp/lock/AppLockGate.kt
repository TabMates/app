package de.tabmates.composeapp.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import de.tabmates.core.designsystem.buttons.TabMatesButton
import de.tabmates.core.designsystem.buttons.TabMatesButtonStyle
import de.tabmates.core.designsystem.preview.PreviewThemes
import de.tabmates.core.designsystem.spacer.VerticalSpacer
import de.tabmates.core.designsystem.theme.TabMatesTheme
import de.tabmates.core.presentation.biometric.rememberBiometricLauncher
import de.tabmates.core.presentation.util.ObserveAsEvents
import de.tabmates.features.tabgroup.presentation.navigation.profile.SignOutDialog
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import tabmatesapp.composeapp.generated.resources.Res
import tabmatesapp.composeapp.generated.resources.app_lock_desc
import tabmatesapp.composeapp.generated.resources.app_lock_failed
import tabmatesapp.composeapp.generated.resources.app_lock_prompt_reason
import tabmatesapp.composeapp.generated.resources.app_lock_prompt_title
import tabmatesapp.composeapp.generated.resources.app_lock_sign_out
import tabmatesapp.composeapp.generated.resources.app_lock_title
import tabmatesapp.composeapp.generated.resources.app_lock_unlock
import tabmatesapp.composeapp.generated.resources.ic_lock

/**
 * Shows [content] only while the app is unlocked.
 *
 * While locked, [content] leaves the composition instead of being covered: a dialog or bottom sheet
 * is its own window and would stay visible on top of any cover. Its saveable state is kept, so
 * unlocking returns to the same screen.
 *
 * That screen's input lives in its ViewModel, and a `NavDisplay` clears those as soon as it leaves
 * the composition. [content] therefore gets a [ViewModelStoreProvider] that outlives the lock and
 * has to be used for the screens in it.
 */
@Composable
fun AppLockGate(
    viewModel: AppLockViewModel,
    content: @Composable (ViewModelStoreProvider) -> Unit,
) {
    // Not lifecycle-aware on purpose: that would start collecting only after the app is visible
    // again, a moment too late to hide what the lock is for.
    val state by viewModel.state.collectAsState()
    val contentState = rememberSaveableStateHolder()
    val contentViewModels = key(state.contentGeneration) { rememberViewModelStoreProvider() }
    val promptTitle = stringResource(Res.string.app_lock_prompt_title)
    val promptReason = stringResource(Res.string.app_lock_prompt_reason)
    val launcher = rememberBiometricLauncher(onResult = viewModel::onPromptResult)
    val openPrompt = {
        if (viewModel.onPromptOpening()) launcher.launch(title = promptTitle, reason = promptReason)
    }

    HideFromRecents(isHidden = state.isHiddenFromRecents, coverColor = MaterialTheme.colorScheme.background)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onEnteredBackground() }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onEnteredForeground() }
    ObserveAsEvents(viewModel.promptRequests) {
        if (!launcher.requiresUserGesture) openPrompt()
    }

    when (state.status) {
        AppLockStatus.RESOLVING -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
        }

        AppLockStatus.LOCKED -> {
            LaunchedEffect(Unit) { viewModel.onLockShown() }
            AppLockScreen(
                state = state,
                onUnlockClick = openPrompt,
                onSignOutClick = viewModel::onSignOutClick,
                onConfirmSignOut = viewModel::onConfirmSignOut,
                onDismissSignOutDialog = viewModel::onDismissSignOutDialog,
            )
        }

        AppLockStatus.UNLOCKED -> {
            contentState.SaveableStateProvider(state.contentGeneration) { content(contentViewModels) }
        }
    }
}

@Composable
private fun AppLockScreen(
    state: AppLockState,
    onUnlockClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onConfirmSignOut: () -> Unit,
    onDismissSignOutDialog: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier =
                Modifier
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            VerticalSpacer(16.dp)
            Text(
                text = stringResource(Res.string.app_lock_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            VerticalSpacer(8.dp)
            Text(
                text =
                    if (state.hasError) {
                        stringResource(Res.string.app_lock_failed)
                    } else {
                        stringResource(Res.string.app_lock_desc)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (state.hasError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 340.dp),
            )
            VerticalSpacer(32.dp)
            TabMatesButton(
                text = stringResource(Res.string.app_lock_unlock),
                onClick = onUnlockClick,
                enabled = !state.isAuthenticating && !state.isSigningOut,
                modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(),
            )
            VerticalSpacer(8.dp)
            TabMatesButton(
                text = stringResource(Res.string.app_lock_sign_out),
                onClick = onSignOutClick,
                enabled = !state.isAuthenticating,
                isLoading = state.isSigningOut,
                style = TabMatesButtonStyle.Text,
                modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth(),
            )
        }
    }

    if (state.showSignOutDialog) {
        SignOutDialog(
            isRegistered = state.isRegistered,
            pendingWriteCount = state.pendingWriteCount,
            onConfirm = onConfirmSignOut,
            onDismiss = onDismissSignOutDialog,
            onUpgradeAccount = null,
        )
    }
}

@PreviewThemes
@Composable
private fun AppLockScreenPreview() {
    TabMatesTheme {
        AppLockScreen(
            state = AppLockState(status = AppLockStatus.LOCKED),
            onUnlockClick = {},
            onSignOutClick = {},
            onConfirmSignOut = {},
            onDismissSignOutDialog = {},
        )
    }
}
