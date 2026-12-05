package com.example.myapplication.ui.theme

import android.os.Build

/**
 * Whether real blur is available. Modifier.blur() silently does nothing below
 * Android 12, so the UI has to know to draw a scrim instead of relying on it.
 */
val supportsRealBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S