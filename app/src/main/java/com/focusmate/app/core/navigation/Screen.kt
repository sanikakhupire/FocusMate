package com.focusmate.app.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    data object Launch : Screen("launch")
    data object Main : Screen("main")
    data object Profile : Screen("profile")
}

enum class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME(
        route = "home",
        label = "Home",
        icon = Icons.Rounded.Home
    ),
    FOCUS(
        route = "focus",
        label = "Focus",
        icon = Icons.Rounded.Timer
    ),
    PLANNER(
        route = "planner",
        label = "Planner",
        icon = Icons.Rounded.CalendarToday
    ),
    PROGRESS(
        route = "progress",
        label = "Progress",
        icon = Icons.Rounded.Insights
    ),
    FRIENDS(
        route = "friends",
        label = "Friends",
        icon = Icons.Rounded.Group
    )
}
