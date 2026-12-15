package com.focusmate.app

import com.focusmate.app.core.navigation.BottomNavTab
import com.focusmate.app.core.navigation.Screen
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationRoutesTest {
    @Test
    fun `bottom navigation contains five expected tabs in order`() {
        val expectedRoutes = listOf("home", "focus", "planner", "progress", "friends")
        val actualRoutes = BottomNavTab.entries.map { it.route }
        assertEquals(expectedRoutes, actualRoutes)
    }

    @Test
    fun `top level routes are distinct`() {
        val routes = setOf(Screen.Launch.route, Screen.Main.route, Screen.Profile.route)
        assertEquals(3, routes.size)
    }
}
