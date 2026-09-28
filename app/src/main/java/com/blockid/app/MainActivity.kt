package com.blockid.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.blockid.app.core.designsystem.component.BlockIDBottomBar
import com.blockid.app.core.designsystem.component.BlockIDOfflineBanner
import com.blockid.app.core.designsystem.component.bottomNavTabs
import com.blockid.app.core.designsystem.theme.BlockIDTheme
import com.blockid.app.core.navigation.AccessRoute
import com.blockid.app.core.navigation.ActivityRoute
import com.blockid.app.core.navigation.BlockIDNavGraph
import com.blockid.app.core.navigation.HomeRoute
import com.blockid.app.core.navigation.IdentityRoute
import com.blockid.app.core.network.NetworkConnectivityManager
import com.blockid.app.core.preferences.ThemeMode
import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.core.security.BiometricHelper
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * BlockID Main Activity
 *
 * Extends FragmentActivity to host native AndroidX BiometricPrompt.
 * Controls theme observation, session lifecycle, and edge-to-edge layout.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var biometricHelper: BiometricHelper

    @Inject
    lateinit var networkConnectivityManager: NetworkConnectivityManager

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install splash screen before super.onCreate
        installSplashScreen()

        super.onCreate(savedInstanceState)

        // Enable edge-to-edge display
        enableEdgeToEdge()

        setContent {
            val themeMode by preferencesRepository.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val isOnline by networkConnectivityManager.isOnline.collectAsStateWithLifecycle(initialValue = true)

            BlockIDTheme(themeMode = themeMode) {
                BlockIDApp(
                    sessionManager = sessionManager,
                    preferencesRepository = preferencesRepository,
                    biometricHelper = biometricHelper,
                    isOnline = isOnline,
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Lock session with biometrics when moving to background
        sessionManager.lockWithBiometrics()
    }
}

@Composable
private fun BlockIDApp(
    sessionManager: SessionManager,
    preferencesRepository: UserPreferencesRepository,
    biometricHelper: BiometricHelper,
    isOnline: Boolean,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val userRole by sessionManager.userRole.collectAsStateWithLifecycle()

    val (activeTabs, mainTabRoutes, rootRoute) = when (userRole) {
        com.blockid.app.feature.access.domain.model.UserRole.COMPANY -> {
            Triple(
                com.blockid.app.core.designsystem.component.companyBottomNavTabs,
                listOf(
                    com.blockid.app.core.navigation.CompanyDashboardRoute::class.qualifiedName,
                    com.blockid.app.core.navigation.CompanyAccountingRoute::class.qualifiedName,
                    com.blockid.app.core.navigation.VerifierRequestsRoute::class.qualifiedName,
                    com.blockid.app.core.navigation.ActivityRoute::class.qualifiedName,
                ),
                com.blockid.app.core.navigation.CompanyDashboardRoute,
            )
        }
        com.blockid.app.feature.access.domain.model.UserRole.VERIFIER -> {
            Triple(
                com.blockid.app.core.designsystem.component.verifierBottomNavTabs,
                listOf(
                    com.blockid.app.core.navigation.VerifierDashboardRoute::class.qualifiedName,
                    com.blockid.app.core.navigation.VerifierRequestsRoute::class.qualifiedName,
                    com.blockid.app.core.navigation.VerifierSearchRoute::class.qualifiedName,
                    com.blockid.app.core.navigation.ActivityRoute::class.qualifiedName,
                ),
                com.blockid.app.core.navigation.VerifierDashboardRoute,
            )
        }
        else -> {
            Triple(
                com.blockid.app.core.designsystem.component.userBottomNavTabs,
                listOf(
                    HomeRoute::class.qualifiedName,
                    IdentityRoute::class.qualifiedName,
                    AccessRoute::class.qualifiedName,
                    ActivityRoute::class.qualifiedName,
                ),
                HomeRoute,
            )
        }
    }

    val shouldShowBottomBar = currentRoute in mainTabRoutes

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (shouldShowBottomBar) {
                BlockIDBottomBar(
                    currentRoute = currentRoute,
                    tabs = activeTabs,
                    onTabSelected = { route ->
                        navController.navigate(route) {
                            popUpTo(rootRoute) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Subtle offline banner at top
            BlockIDOfflineBanner(isOffline = !isOnline)

            Box(modifier = Modifier.weight(1f)) {
                BlockIDNavGraph(
                    navController = navController,
                    sessionManager = sessionManager,
                    preferencesRepository = preferencesRepository,
                    biometricHelper = biometricHelper,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
