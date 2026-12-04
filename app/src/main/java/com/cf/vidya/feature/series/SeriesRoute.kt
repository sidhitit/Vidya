package com.cf.vidya.feature.series

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cf.vidya.shared.presentation.series.SeriesEffect
import com.cf.vidya.shared.presentation.series.SeriesEvent
import com.cf.vidya.shared.presentation.series.SeriesViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SeriesRoute(
    seriesId: String,
    onBack: () -> Unit,
    onOpenVideo: (String) -> Unit,
    viewModel: SeriesViewModel = koinViewModel { parametersOf(seriesId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val back by rememberUpdatedState(onBack)
    val openVideo by rememberUpdatedState(onOpenVideo)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SeriesEffect.GoBack -> back()
                is SeriesEffect.OpenVideo -> openVideo(effect.videoId)
            }
        }
    }

    // Back from the player: progress changed, so refresh the button and the bars.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(SeriesEvent.ScreenResumed) }

    SeriesScreen(state = state, onEvent = viewModel::onEvent)
}
