package com.blockid.app.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.theme.Motion
import com.blockid.app.core.designsystem.theme.Spacing

/**
 * Bottom navigation tab definition.
 */
data class BottomNavTab(
    val label: String,
    val icon: ImageVector,
    val route: Any,
)

/**
 * Standard bottom navigation tabs for Citizens / Users.
 */
val bottomNavTabs = listOf(
    BottomNavTab(
        label = "Home",
        icon = Icons.Rounded.Home,
        route = com.blockid.app.core.navigation.HomeRoute,
    ),
    BottomNavTab(
        label = "Identity",
        icon = Icons.Rounded.Person,
        route = com.blockid.app.core.navigation.IdentityRoute,
    ),
    BottomNavTab(
        label = "Access",
        icon = Icons.Rounded.Security,
        route = com.blockid.app.core.navigation.AccessRoute,
    ),
    BottomNavTab(
        label = "Activity",
        icon = Icons.Rounded.Timeline,
        route = com.blockid.app.core.navigation.ActivityRoute,
    ),
)

val userBottomNavTabs = bottomNavTabs

/**
 * Bottom navigation tabs for Verifiers / Financial Institutions.
 */
val verifierBottomNavTabs = listOf(
    BottomNavTab(
        label = "Dashboard",
        icon = Icons.Rounded.Home,
        route = com.blockid.app.core.navigation.VerifierDashboardRoute,
    ),
    BottomNavTab(
        label = "Requests",
        icon = Icons.Rounded.Security,
        route = com.blockid.app.core.navigation.VerifierRequestsRoute,
    ),
    BottomNavTab(
        label = "Verify",
        icon = Icons.Rounded.Person,
        route = com.blockid.app.core.navigation.VerifierSearchRoute,
    ),
    BottomNavTab(
        label = "Activity",
        icon = Icons.Rounded.Timeline,
        route = com.blockid.app.core.navigation.ActivityRoute,
    ),
)

/**
 * Bottom navigation tabs for Enterprise Companies.
 */
val companyBottomNavTabs = listOf(
    BottomNavTab(
        label = "Dashboard",
        icon = Icons.Rounded.Home,
        route = com.blockid.app.core.navigation.CompanyDashboardRoute,
    ),
    BottomNavTab(
        label = "Accounting",
        icon = Icons.Rounded.AccountBalanceWallet,
        route = com.blockid.app.core.navigation.CompanyAccountingRoute,
    ),
    BottomNavTab(
        label = "Requests",
        icon = Icons.Rounded.Security,
        route = com.blockid.app.core.navigation.VerifierRequestsRoute,
    ),
    BottomNavTab(
        label = "Activity",
        icon = Icons.Rounded.Timeline,
        route = com.blockid.app.core.navigation.ActivityRoute,
    ),
)

/**
 * BlockID Bottom Navigation Bar
 *
 * Premium bottom navigation with subtle animations.
 * Dynamically switches between User and Verifier tabs based on active role.
 */
@Composable
fun BlockIDBottomBar(
    currentRoute: Any?,
    onTabSelected: (Any) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<BottomNavTab> = bottomNavTabs,
) {
    NavigationBar(
        modifier = modifier.height(Spacing.bottomNavHeight),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        tonalElevation = 0.dp,
    ) {
        tabs.forEach { tab ->
            val isSelected = currentRoute == tab.route::class.qualifiedName

            val iconScale by animateFloatAsState(
                targetValue = if (isSelected) 1.05f else 1f,
                animationSpec = Motion.springQuick(),
                label = "nav_icon_scale_${tab.label}",
            )

            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab.route) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        modifier = Modifier.scale(iconScale),
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
