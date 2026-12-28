package de.tabmates.composeapp.lock

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Browsers give a page no say in how its tab is previewed.
@Composable
actual fun HideFromRecents(
    isHidden: Boolean,
    coverColor: Color,
) = Unit
