package de.tabmates.composeapp.lock

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Desktop windows stay in plain sight while other apps are used, so there is no preview to protect.
@Composable
actual fun HideFromRecents(
    isHidden: Boolean,
    coverColor: Color,
) = Unit
