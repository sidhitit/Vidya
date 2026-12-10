package com.cf.vidya.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cf.vidya.R
import com.cf.vidya.designsystem.components.BottomBarItem
import com.cf.vidya.designsystem.components.PlaceholderScreen
import com.cf.vidya.designsystem.components.VidyaBottomBar
import com.cf.vidya.designsystem.theme.VidyaColors
import com.cf.vidya.designsystem.theme.VidyaSpacing
import com.cf.vidya.feature.auth.LoginRoute
import com.cf.vidya.feature.auth.OtpRoute
import com.cf.vidya.feature.explore.ExploreRoute
import com.cf.vidya.feature.home.HomeRoute
import com.cf.vidya.feature.library.LibraryRoute
import com.cf.vidya.feature.player.PlayerRoute
import com.cf.vidya.feature.premium.PremiumRoute
import com.cf.vidya.feature.profile.ProfileRoute
import com.cf.vidya.feature.series.SeriesRoute
import com.cf.vidya.feature.settings.ManageSubscriptionRoute
import com.cf.vidya.feature.settings.SettingsRoute
import com.cf.vidya.shared.core.session.SessionEvents
import com.cf.vidya.shared.domain.usecase.IsLoggedInUseCase
import org.koin.compose.koinInject

/** App root: the navigation graph plus the floating bottom bar on tab screens. */
@Composable
fun VidyaApp(navController: NavHostController = rememberNavController()) {
    // A saved session opens straight to Home; decided once, while the splash screen is up.
    val isLoggedIn = koinInject<IsLoggedInUseCase>()
    val startDestination: Any = remember { if (isLoggedIn()) HomeDestination else LoginDestination }

    // The server rejected our refresh token (expired, or the session was ended elsewhere): back to Login.
    val sessionEvents = koinInject<SessionEvents>()
    val context = LocalContext.current
    LaunchedEffect(sessionEvents) {
        sessionEvents.expired.collect {
            Toast.makeText(context, R.string.session_expired, Toast.LENGTH_LONG).show()
            navController.navigate(LoginDestination) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val selectedTab = TopLevelDestination.entries.indexOfFirst { it.matches(currentDestination) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VidyaColors.Background),
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable<LoginDestination> {
                LoginRoute(onOpenOtp = { navController.navigate(OtpDestination(it)) })
            }
            composable<OtpDestination> { entry ->
                OtpRoute(
                    mobile = entry.toRoute<OtpDestination>().mobile,
                    onLoggedIn = {
                        navController.navigate(HomeDestination) {
                            // Remove Login and OTP so Back from Home closes the app instead of returning here.
                            popUpTo<LoginDestination> { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() },
                )
            }
            composable<HomeDestination> {
                HomeRoute(
                    onOpenSeries = { navController.navigate(SeriesDestination(it)) },
                    onOpenVideo = { navController.navigate(VideoDestination(it)) },
                    onOpenSearch = { navController.navigate(SearchDestination) },
                    onOpenProfile = { navController.navigate(ProfileDestination) },
                )
            }
            composable<ExploreDestination> {
                ExploreRoute(onOpenSeries = { navController.navigate(SeriesDestination(it)) })
            }
            composable<LibraryDestination> {
                LibraryRoute(
                    onOpenSeries = { navController.navigate(SeriesDestination(it)) },
                    onOpenVideo = { navController.navigate(VideoDestination(it)) },
                    onOpenExplore = { navController.navigateToTab(TopLevelDestination.EXPLORE) },
                )
            }
            composable<PremiumDestination> { PremiumRoute() }
            composable<ProfileDestination> {
                ProfileRoute(
                    onBack = { navController.popBackStack() },
                    onOpenSeries = { navController.navigate(SeriesDestination(it)) },
                    onOpenVideo = { navController.navigate(VideoDestination(it)) },
                    onOpenPremium = { navController.navigateToTab(TopLevelDestination.PREMIUM) },
                    onOpenSettings = { navController.navigate(SettingsDestination) },
                    onOpenManageSubscription = { navController.navigate(ManageSubscriptionDestination) },
                )
            }
            composable<SettingsDestination> {
                SettingsRoute(
                    onBack = { navController.popBackStack() },
                    onLoggedOut = {
                        navController.navigate(LoginDestination) {
                            // Clear everything, so Back from Login closes the app instead of reopening Settings.
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                )
            }
            composable<ManageSubscriptionDestination> {
                ManageSubscriptionRoute(onBack = { navController.popBackStack() })
            }
            composable<SearchDestination> { PlaceholderScreen(stringResource(R.string.search)) }
            composable<SeriesDestination> { entry ->
                val seriesId = entry.toRoute<SeriesDestination>().seriesId
                SeriesRoute(
                    seriesId = seriesId,
                    onBack = { navController.popBackStack() },
                    onOpenVideo = { navController.navigate(VideoDestination(it, seriesId)) },
                )
            }
            composable<VideoDestination> { entry ->
                val route = entry.toRoute<VideoDestination>()
                PlayerRoute(
                    videoId = route.videoId,
                    seriesId = route.seriesId,
                    onBack = { navController.popBackStack() },
                    onOpenPremium = { navController.navigateToTab(TopLevelDestination.PREMIUM) },
                    onPlayEpisode = { nextVideoId ->
                        navController.navigate(VideoDestination(nextVideoId, route.seriesId)) {
                            // Replace this episode, so Back goes to the Series page, not the previous episode.
                            popUpTo<VideoDestination> { inclusive = true }
                        }
                    },
                )
            }
        }

        if (selectedTab >= 0) {
            VidyaBottomBar(
                items = TopLevelDestination.entries.map {
                    BottomBarItem(stringResource(it.label), it.icon, it.selectedIcon, it.highlighted)
                },
                selectedIndex = selectedTab,
                onItemClick = { index -> navController.navigateToTab(TopLevelDestination.entries[index]) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = VidyaSpacing.m),
            )
        }
    }
}

private fun NavHostController.navigateToTab(tab: TopLevelDestination) {
    navigate(tab.route) {
        // Keep one copy of each tab and remember its scroll position.
        // Home is the root of the tabs (Login is removed from the back stack after sign-in).
        popUpTo<HomeDestination> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
