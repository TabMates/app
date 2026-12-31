package de.tabmates.androidapp

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * Play-flavor notification setup: Firebase Cloud Messaging delivers pushes, so the app needs the
 * notification channels the backend routes by and the `POST_NOTIFICATIONS` runtime permission.
 *
 * The FOSS flavor supplies no-op twins of both functions — see the `foss` source set. Neither
 * belongs in `src/main`: `POST_NOTIFICATIONS` reaches the merged manifest only through the
 * Firebase AARs, so in a FOSS build requesting it would be denied instantly and strand the user in
 * the "open settings" prompt on every cold start.
 */
internal fun Application.installNotificationChannels() {
    NotificationChannels.register(this)
}

/** Which notification-permission prompt to surface, if any. */
internal enum class NotificationPermissionPrompt {
    /** User denied but can be asked again — explain why, then re-request. */
    RATIONALE,

    /** Permanently denied ("don't ask again") — direct the user to app settings. */
    SETTINGS,
}

/**
 * Picks the follow-up after the system dialog returned without a grant. Android reports a swiped
 * away dialog exactly like a permanent denial: not granted and [canExplain] false. Only the latter
 * is preceded by a first denial, so without [deniedBefore] nothing is shown and the next start asks
 * again.
 */
internal fun promptAfterRefusal(
    canExplain: Boolean,
    deniedBefore: Boolean,
): NotificationPermissionPrompt? =
    when {
        canExplain -> NotificationPermissionPrompt.RATIONALE
        deniedBefore -> NotificationPermissionPrompt.SETTINGS
        else -> null
    }

/**
 * Asks for `POST_NOTIFICATIONS` on first composition and surfaces the follow-up prompt when the
 * user says no. No-op below API 33, where the permission does not exist.
 */
@Composable
internal fun NotificationPermissionGate() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

    val context = LocalContext.current
    val activity = LocalActivity.current ?: return
    var prompt by remember { mutableStateOf<NotificationPermissionPrompt?>(null) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val canExplain = activity.shouldExplainNotifications()
            prompt = if (granted) null else promptAfterRefusal(canExplain, context.wasNotificationDenied())
            context.setNotificationDenied(!granted && (canExplain || context.wasNotificationDenied()))
        }

    LaunchedEffect(Unit) {
        if (context.hasNotificationPermission()) return@LaunchedEffect

        // If the system flags a prior denial, explain before re-asking; otherwise ask directly.
        if (activity.shouldExplainNotifications()) {
            context.setNotificationDenied(true)
            prompt = NotificationPermissionPrompt.RATIONALE
        } else {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    prompt?.let { current ->
        NotificationPermissionDialog(
            prompt = current,
            onConfirm = {
                prompt = null
                when (current) {
                    NotificationPermissionPrompt.RATIONALE -> {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }

                    NotificationPermissionPrompt.SETTINGS -> {
                        context.openNotificationSettings()
                    }
                }
            },
            onDismiss = { prompt = null },
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun Context.hasNotificationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun android.app.Activity.shouldExplainNotifications(): Boolean =
    ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)

private fun Context.permissionPreferences() = getSharedPreferences("notification_permission", Context.MODE_PRIVATE)

/** Whether the user has explicitly denied before; persisted, as a permanent denial outlives the process. */
private fun Context.wasNotificationDenied(): Boolean = permissionPreferences().getBoolean(KEY_DENIED, false)

private fun Context.setNotificationDenied(denied: Boolean) {
    permissionPreferences().edit { putBoolean(KEY_DENIED, denied) }
}

private const val KEY_DENIED = "denied"

private fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        },
    )
}

@Composable
private fun NotificationPermissionDialog(
    prompt: NotificationPermissionPrompt,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val confirmLabel =
        when (prompt) {
            NotificationPermissionPrompt.RATIONALE -> stringResource(R.string.notification_permission_allow)
            NotificationPermissionPrompt.SETTINGS -> stringResource(R.string.notification_permission_open_settings)
        }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notification_permission_title)) },
        text = { Text(stringResource(R.string.notification_permission_message)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.notification_permission_dismiss)) }
        },
    )
}
