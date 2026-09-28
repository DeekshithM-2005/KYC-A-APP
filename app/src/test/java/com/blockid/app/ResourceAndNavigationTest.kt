package com.blockid.app

import com.blockid.app.core.common.Resource
import com.blockid.app.core.designsystem.component.bottomNavTabs
import com.blockid.app.core.navigation.HomeRoute
import com.blockid.app.core.navigation.IdentityRoute
import com.blockid.app.core.navigation.AccessRoute
import com.blockid.app.core.navigation.ActivityRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResourceAndNavigationTest {

    @Test
    fun resourceStates_workCorrectly() {
        val loading: Resource<String> = Resource.Loading
        assertTrue(loading is Resource.Loading)

        val success = Resource.Success("verified")
        assertEquals("verified", success.data)

        val error = Resource.Error("Network failure")
        assertEquals("Network failure", error.message)

        val empty: Resource<String> = Resource.Empty
        assertTrue(empty is Resource.Empty)
    }

    @Test
    fun bottomNavTabs_matchExpectedRoutes() {
        assertEquals(4, bottomNavTabs.size)
        assertEquals("Home", bottomNavTabs[0].label)
        assertEquals(HomeRoute, bottomNavTabs[0].route)
        assertEquals("Identity", bottomNavTabs[1].label)
        assertEquals(IdentityRoute, bottomNavTabs[1].route)
        assertEquals("Access", bottomNavTabs[2].label)
        assertEquals(AccessRoute, bottomNavTabs[2].route)
        assertEquals("Activity", bottomNavTabs[3].label)
        assertEquals(ActivityRoute, bottomNavTabs[3].route)
    }
}
