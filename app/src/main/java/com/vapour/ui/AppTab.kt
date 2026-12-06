package com.vapour.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME("Home", Icons.Outlined.Home, Icons.Rounded.Home),
    LIBRARY(
        "Library",
        Icons.Outlined.CollectionsBookmark,
        Icons.Rounded.CollectionsBookmark,
    ),
    SEARCH("Search", Icons.Outlined.Search, Icons.Rounded.Search),
}
