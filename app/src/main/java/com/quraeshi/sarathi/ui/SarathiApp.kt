package com.quraeshi.sarathi.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.quraeshi.sarathi.AppViewModel
import com.quraeshi.sarathi.BuildConfig
import com.quraeshi.sarathi.R
import com.quraeshi.sarathi.core.designsystem.theme.SarathiDimens
import com.quraeshi.sarathi.core.designsystem.theme.SarathiTheme
import com.quraeshi.sarathi.feature.chat.HomeScreen
import com.quraeshi.sarathi.feature.memory.HistoryRoute
import com.quraeshi.sarathi.feature.onboarding.OnboardingRoute
import com.quraeshi.sarathi.feature.settings.AboutScreen
import com.quraeshi.sarathi.feature.settings.AppearanceRoute
import com.quraeshi.sarathi.feature.settings.AssistantIdentityRoute
import com.quraeshi.sarathi.feature.settings.DataFlowScreen
import com.quraeshi.sarathi.feature.settings.MemoryRoute
import com.quraeshi.sarathi.feature.settings.ModelsRoute
import com.quraeshi.sarathi.feature.settings.PermissionsRoute
import com.quraeshi.sarathi.feature.settings.PrivacyRoute
import com.quraeshi.sarathi.feature.settings.ProvidersRoute
import com.quraeshi.sarathi.feature.settings.ScheduledRoute
import com.quraeshi.sarathi.feature.settings.ScreenDebugRoute
import com.quraeshi.sarathi.feature.settings.SettingsPlaceholderScreen
import com.quraeshi.sarathi.feature.settings.SettingsScreen
import com.quraeshi.sarathi.feature.settings.SettingsSection
import com.quraeshi.sarathi.feature.settings.UserProfileRoute
import com.quraeshi.sarathi.feature.settings.VaultRoute
import com.quraeshi.sarathi.service.accessibility.AccessibilitySettings

/** Root navigation shell for the application. */
@Composable
fun SarathiApp(viewModel: AppViewModel = hiltViewModel()) {
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()

    when (val completed = onboardingCompleted) {
        null -> LoadingScreen()
        else -> SarathiNavHost(startWithOnboarding = !completed)
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun SarathiNavHost(startWithOnboarding: Boolean) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevelRoutes = TopDestination.entries.map { destination -> destination.route }.toSet()

    Scaffold(
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                SettingsNavigationBar(
                    currentRoute = currentRoute,
                    onDestinationSelected = { destination ->
                        navController.navigate(destination.route) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (startWithOnboarding) Routes.ONBOARDING else Routes.HOME,
            modifier = Modifier.padding(innerPadding),
            // Navigation Compose defaults to a 700 ms cross-fade, which feels sluggish on a
            // phone. Material motion's short duration keeps tab switches and back navigation
            // responsive while the screens still cross-fade instead of snapping.
            enterTransition = { fadeIn(tween(NAVIGATION_TRANSITION_MILLIS)) },
            exitTransition = { fadeOut(tween(NAVIGATION_TRANSITION_MILLIS)) },
            popEnterTransition = { fadeIn(tween(NAVIGATION_TRANSITION_MILLIS)) },
            popExitTransition = { fadeOut(tween(NAVIGATION_TRANSITION_MILLIS)) },
        ) {
            onboardingGraph(navController)
            topLevelGraph(navController)
            settingsGraph(navController)
        }
    }
}

private fun NavGraphBuilder.onboardingGraph(navController: NavHostController) {
    composable(Routes.ONBOARDING) {
        OnboardingRoute(onFinished = { navController.finishOnboarding() })
    }
}

private fun NavGraphBuilder.topLevelGraph(navController: NavHostController) {
    composable(Routes.HOME) {
        val context = LocalContext.current
        HomeScreen(
            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            onOpenAccessibilitySettings = { AccessibilitySettings.open(context) },
        )
    }

    composable(Routes.LIVE) {
        TopLevelPlaceholder(
            title = stringResource(R.string.nav_live),
            body = stringResource(R.string.live_placeholder_body),
        )
    }

    composable(Routes.HISTORY) {
        HistoryRoute(
            onOpenConversation = {
                navController.navigate(Routes.HOME) {
                    popUpTo(Routes.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            },
        )
    }

    composable(Routes.SETTINGS) {
        SettingsScreen(
            onSectionSelected = { section ->
                when (section) {
                    SettingsSection.ASSISTANT_IDENTITY ->
                        navController.navigate(Routes.ASSISTANT_IDENTITY)

                    SettingsSection.ABOUT -> navController.navigate(Routes.ABOUT)

                    SettingsSection.SCREEN_DEBUG -> navController.navigate(Routes.SCREEN_DEBUG)

                    SettingsSection.APPEARANCE -> navController.navigate(Routes.APPEARANCE)

                    SettingsSection.MEMORY -> navController.navigate(Routes.MEMORY)

                    SettingsSection.PERMISSIONS -> navController.navigate(Routes.PERMISSIONS)

                    SettingsSection.SCHEDULED -> navController.navigate(Routes.SCHEDULED)

                    SettingsSection.PRIVACY -> navController.navigate(Routes.PRIVACY)

                    SettingsSection.DATA_FLOW -> navController.navigate(Routes.DATA_FLOW)

                    SettingsSection.PROVIDERS -> navController.navigate(Routes.PROVIDERS)

                    SettingsSection.MODELS -> navController.navigate(Routes.MODELS)

                    SettingsSection.VAULT -> navController.navigate(Routes.VAULT)
                    else -> navController.navigate(Routes.settingsSection(section.name))
                }
            },
        )
    }
}

@Suppress("LongMethod")
private fun NavGraphBuilder.settingsGraph(navController: NavHostController) {
    composable(Routes.ASSISTANT_IDENTITY) {
        AssistantIdentityRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.APPEARANCE) {
        AppearanceRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.MEMORY) {
        MemoryRoute(
            onBack = { navController.popBackStack() },
            onOpenProfile = { navController.navigate(Routes.USER_PROFILE) },
        )
    }

    composable(Routes.USER_PROFILE) {
        UserProfileRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.PERMISSIONS) {
        PermissionsRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.SCREEN_DEBUG) {
        ScreenDebugRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.SCHEDULED) {
        ScheduledRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.PRIVACY) {
        PrivacyRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.DATA_FLOW) {
        DataFlowScreen(onBack = { navController.popBackStack() })
    }

    composable(Routes.PROVIDERS) {
        ProvidersRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.MODELS) {
        ModelsRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.VAULT) {
        VaultRoute(onBack = { navController.popBackStack() })
    }

    composable(Routes.ABOUT) {
        AboutScreen(
            versionName = BuildConfig.VERSION_NAME,
            onBack = { navController.popBackStack() },
        )
    }

    composable(
        route = Routes.SETTINGS_SECTION,
        arguments = listOf(navArgument(Routes.SECTION_ARGUMENT) { type = NavType.StringType }),
    ) { entry ->
        val sectionName = entry.arguments?.getString(Routes.SECTION_ARGUMENT)
        val section = SettingsSection.entries.firstOrNull { it.name == sectionName }
        if (section == null) {
            navController.popBackStack()
        } else {
            SettingsPlaceholderScreen(
                section = section,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

private fun NavHostController.finishOnboarding() {
    navigate(Routes.HOME) {
        popUpTo(Routes.ONBOARDING) { inclusive = true }
    }
}

@Composable
private fun SettingsNavigationBar(
    currentRoute: String?,
    onDestinationSelected: (TopDestination) -> Unit,
) {
    NavigationBar {
        TopDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = { onDestinationSelected(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(destination.labelRes)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopLevelPlaceholder(
    title: String,
    body: String,
) {
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(title) }) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(SarathiDimens.SpacingLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = SarathiDimens.SpacingLg),
            )
        }
    }
}

/** Duration of every screen transition, in milliseconds. */
private const val NAVIGATION_TRANSITION_MILLIS = 160

/** Top-level destinations shown in the bottom bar. */
private enum class TopDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(Routes.HOME, R.string.nav_home, Icons.Filled.Home),
    LIVE(Routes.LIVE, R.string.nav_live, Icons.Filled.PlayArrow),
    HISTORY(Routes.HISTORY, R.string.nav_history, Icons.AutoMirrored.Filled.List),
    SETTINGS(Routes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings),
}

private object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val LIVE = "live"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val ASSISTANT_IDENTITY = "settings/identity"
    const val ABOUT = "settings/about"
    const val SCREEN_DEBUG = "settings/screen-debug"
    const val SCHEDULED = "settings/scheduled"
    const val PRIVACY = "settings/privacy"
    const val DATA_FLOW = "settings/data-flow"
    const val PROVIDERS = "settings/providers"
    const val MODELS = "settings/models"
    const val VAULT = "settings/vault"
    const val APPEARANCE = "settings/appearance"
    const val MEMORY = "settings/memory"
    const val USER_PROFILE = "settings/user-profile"
    const val PERMISSIONS = "settings/permissions"
    const val SECTION_ARGUMENT = "section"
    const val SETTINGS_SECTION = "settings/section/{$SECTION_ARGUMENT}"

    fun settingsSection(section: String): String = "settings/section/$section"
}

@Preview(showBackground = true)
@Composable
internal fun TopLevelPlaceholderPreview() {
    SarathiTheme(dynamicColor = false) {
        TopLevelPlaceholder(
            title = "Live",
            body = "Realtime voice conversation, transcripts, and avatar states arrive in a later update.",
        )
    }
}
