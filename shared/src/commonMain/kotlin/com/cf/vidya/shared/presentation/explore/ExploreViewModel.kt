package com.cf.vidya.shared.presentation.explore

import androidx.lifecycle.viewModelScope
import com.cf.vidya.shared.core.MviViewModel
import com.cf.vidya.shared.core.onFailure
import com.cf.vidya.shared.core.onSuccess
import com.cf.vidya.shared.domain.model.ExploreClip
import com.cf.vidya.shared.domain.usecase.GetExploreClipsUseCase
import com.cf.vidya.shared.domain.usecase.RefreshClipUrlUseCase
import com.cf.vidya.shared.domain.usecase.SetVideoSavedUseCase
import kotlinx.coroutines.launch

class ExploreViewModel(
    private val getClips: GetExploreClipsUseCase,
    private val refreshClipUrl: RefreshClipUrlUseCase,
    private val setSaved: SetVideoSavedUseCase,
) : MviViewModel<ExploreState, ExploreEvent, ExploreEffect>(ExploreState()) {

    /** Clips that already got a fresh link once; a second failure means the clip itself is broken. */
    private val refreshedClipIds = mutableSetOf<String>()

    init {
        load()
    }

    override fun onEvent(event: ExploreEvent) {
        when (event) {
            ExploreEvent.RetryClicked -> load()
            is ExploreEvent.ClipShown -> if (event.index >= currentState.clips.size - LOAD_MORE_WHEN_LEFT) loadMore()
            is ExploreEvent.ClipFailed -> refreshLink(event.clipId)
            is ExploreEvent.SaveClicked -> clip(event.clipId)?.let(::toggleSaved)
            is ExploreEvent.ShareClicked -> clip(event.clipId)?.let {
                sendEffect(ExploreEffect.ShareSeries(it.series.title))
            }
            is ExploreEvent.WatchNowClicked -> clip(event.clipId)?.let {
                sendEffect(ExploreEffect.OpenSeries(it.series.id))
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            setState { copy(isLoading = true, error = null) }
            getClips()
                .onSuccess { page -> setState { copy(isLoading = false, clips = page.items, nextCursor = page.nextCursor) } }
                .onFailure { setState { copy(isLoading = false, error = it) } }
        }
    }

    private fun loadMore() {
        val cursor = currentState.nextCursor ?: return
        if (currentState.isLoadingMore) return
        setState { copy(isLoadingMore = true) }
        viewModelScope.launch {
            getClips(cursor)
                .onSuccess { page ->
                    setState {
                        val known = clips.map { it.id }.toSet()
                        copy(
                            isLoadingMore = false,
                            clips = clips + page.items.filterNot { it.id in known },
                            nextCursor = page.nextCursor,
                        )
                    }
                }
                // Keep the cursor: the next swipe tries again.
                .onFailure { setState { copy(isLoadingMore = false) } }
        }
    }

    private fun refreshLink(clipId: String) {
        if (!refreshedClipIds.add(clipId)) return
        viewModelScope.launch {
            refreshClipUrl(clipId).onSuccess { url -> update({ it.id == clipId }) { it.copy(clipUrl = url) } }
        }
    }

    /**
     * Optimistic: flip the button straight away so it feels instant, then tell the server,
     * and flip it back if that fails. Every clip of the same episode changes together.
     */
    private fun toggleSaved(clip: ExploreClip) {
        val saved = !clip.isSaved
        val sameEpisode = { other: ExploreClip -> other.videoId == clip.videoId }
        update(sameEpisode) { it.copy(isSaved = saved) }
        viewModelScope.launch {
            setSaved(clip.videoId, saved).onFailure { update(sameEpisode) { it.copy(isSaved = !saved) } }
        }
    }

    private fun clip(id: String) = currentState.clips.firstOrNull { it.id == id }

    private fun update(which: (ExploreClip) -> Boolean, change: (ExploreClip) -> ExploreClip) = setState {
        copy(clips = clips.map { if (which(it)) change(it) else it })
    }

    private companion object {
        /** Start loading the next page when this many clips are left to swipe through. */
        const val LOAD_MORE_WHEN_LEFT = 3
    }
}
