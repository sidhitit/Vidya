package com.cf.vidya.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cf.vidya.shared.presentation.home.HomeEffect
import com.cf.vidya.shared.presentation.home.HomeEvent
import com.cf.vidya.shared.presentation.home.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Connects [HomeViewModel] to [HomeScreen] and turns effects into navigation. */
@Composable
fun HomeRoute(
    onOpenSeries: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openSeries by rememberUpdatedState(onOpenSeries)
    val openVideo by rememberUpdatedState(onOpenVideo)
    val openSearch by rememberUpdatedState(onOpenSearch)
    val openProfile by rememberUpdatedState(onOpenProfile)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HomeEffect.OpenSeries -> openSeries(effect.seriesId)
                is HomeEffect.OpenVideo -> openVideo(effect.videoId)
                HomeEffect.OpenSearch -> openSearch()
                HomeEffect.OpenProfile -> openProfile()
            }
        }
    }

    // Back from the player (or another tab, or the background): refresh Continue Watching's progress.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(HomeEvent.ScreenResumed) }

    HomeScreen(state = state, onEvent = viewModel::onEvent)
}
