package de.tabmates.features.tabgroup.presentation.navigation.profile

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import de.tabmates.core.designsystem.buttons.TabMatesButton
import de.tabmates.core.designsystem.buttons.TabMatesButtonStyle
import org.jetbrains.compose.resources.stringResource
import tabmatesapp.features.tabgroup.presentation.generated.resources.Res
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_dialog_confirm
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_dialog_create_account
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_dialog_dismiss
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_dialog_text_one
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_dialog_text_other
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_dialog_title
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_guest_dialog_text
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_guest_dialog_text_pending_writes
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_guest_dialog_text_pending_writes_other
import tabmatesapp.features.tabgroup.presentation.generated.resources.profile_sign_out_guest_dialog_title

/**
 * Says what signing out destroys before it happens.
 *
 * @param onUpgradeAccount null where a guest cannot get to the upgrade, i.e. behind the app lock.
 */
@Composable
fun SignOutDialog(
    isRegistered: Boolean,
    pendingWriteCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onUpgradeAccount: (() -> Unit)?,
) {
    // Guests are steered to the upgrade instead: signing out destroys the only way back into the
    // account, so the safe action gets the emphasis position.
    val upgradeInstead = onUpgradeAccount.takeIf { !isRegistered }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text =
                    if (isRegistered) {
                        stringResource(Res.string.profile_sign_out_dialog_title)
                    } else {
                        stringResource(Res.string.profile_sign_out_guest_dialog_title)
                    },
            )
        },
        text = { Text(text = signOutDialogText(isRegistered, pendingWriteCount)) },
        confirmButton = {
            if (upgradeInstead != null) {
                TabMatesButton(
                    text = stringResource(Res.string.profile_sign_out_dialog_create_account),
                    onClick = upgradeInstead,
                    style = TabMatesButtonStyle.Text,
                )
            } else {
                TabMatesButton(
                    text = stringResource(Res.string.profile_sign_out_dialog_confirm),
                    onClick = onConfirm,
                    style = TabMatesButtonStyle.Text,
                )
            }
        },
        dismissButton = {
            if (upgradeInstead != null) {
                TabMatesButton(
                    text = stringResource(Res.string.profile_sign_out_dialog_confirm),
                    onClick = onConfirm,
                    style = TabMatesButtonStyle.Text,
                )
            } else {
                TabMatesButton(
                    text = stringResource(Res.string.profile_sign_out_dialog_dismiss),
                    onClick = onDismiss,
                    style = TabMatesButtonStyle.Text,
                )
            }
        },
    )
}

@Composable
private fun signOutDialogText(
    isRegistered: Boolean,
    pendingWriteCount: Int,
): String {
    return when {
        isRegistered && pendingWriteCount == 1 -> {
            stringResource(Res.string.profile_sign_out_dialog_text_one)
        }

        isRegistered -> {
            stringResource(Res.string.profile_sign_out_dialog_text_other, pendingWriteCount)
        }

        pendingWriteCount == 0 -> {
            stringResource(Res.string.profile_sign_out_guest_dialog_text)
        }

        pendingWriteCount == 1 -> {
            stringResource(Res.string.profile_sign_out_guest_dialog_text_pending_writes, pendingWriteCount)
        }

        else -> {
            stringResource(Res.string.profile_sign_out_guest_dialog_text_pending_writes_other, pendingWriteCount)
        }
    }
}
