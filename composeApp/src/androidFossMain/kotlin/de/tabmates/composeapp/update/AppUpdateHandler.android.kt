package de.tabmates.composeapp.update

import androidx.compose.runtime.Composable
import de.tabmates.features.appupdate.domain.AppUpdateStatus

/**
 * FOSS update handler.
 *
 * Google Play Core is proprietary and absent from this build, so there is no native in-app update
 * flow. Optional updates are ignored: F-Droid clients offer them on their own, and their repository
 * lags behind the release tag, so the prompt would nag about a version the user cannot get there yet.
 * Only the forced-update gate shows the shared dialog, because the user has to be told the build is
 * no longer supported.
 */
@Composable
actual fun AppUpdateHandler(
    status: AppUpdateStatus,
    onDismiss: () -> Unit,
) {
    if (status !is AppUpdateStatus.Forced) return
    DefaultUpdateHandler(status = status, onDismiss = onDismiss, updateUrlOverride = GITHUB_RELEASES_URL)
}
