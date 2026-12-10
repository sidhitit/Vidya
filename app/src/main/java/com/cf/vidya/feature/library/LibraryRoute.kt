package com.cf.vidya.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cf.vidya.shared.presentation.library.LibraryEffect
import com.cf.vidya.shared.presentation.library.LibraryEvent
import com.cf.vidya.shared.presentation.library.LibraryViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LibraryRoute(
    onOpenSeries: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenExplore: () -> Unit,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openSeries by rememberUpdatedState(onOpenSeries)
    val openVideo by rememberUpdatedState(onOpenVideo)
    val openExplore by rememberUpdatedState(onOpenExplore)

    // Runs every time the tab is opened, so episodes saved from Explore show up.
    LaunchedEffect(Unit) { viewModel.onEvent(LibraryEvent.ScreenShown) }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is LibraryEffect.OpenSeries -> openSeries(effect.seriesId)
                is LibraryEffect.OpenVideo -> openVideo(effect.videoId)
                LibraryEffect.OpenExplore -> openExplore()
            }
        }
    }

    LibraryScreen(state = state, onEvent = viewModel::onEvent)
}
