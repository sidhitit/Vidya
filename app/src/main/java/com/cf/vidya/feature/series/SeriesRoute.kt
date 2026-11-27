package com.cf.vidya.feature.series

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cf.vidya.shared.presentation.series.SeriesEffect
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

    SeriesScreen(state = state, onEvent = viewModel::onEvent)
}
