package com.cf.vidya.shared.di

import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.core.session.PendingProgressSaves
import com.cf.vidya.shared.core.session.SessionEvents
import com.cf.vidya.shared.data.fake.FakeLibraryRepository
import com.cf.vidya.shared.data.fake.FakeSubscriptionRepository
import com.cf.vidya.shared.data.local.TokenStore
import com.cf.vidya.shared.data.remote.auth.AuthApi
import com.cf.vidya.shared.data.remote.auth.installBearerAuth
import com.cf.vidya.shared.data.remote.explore.ExploreApi
import com.cf.vidya.shared.data.remote.home.HomeApi
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.data.remote.series.SeriesApi
import com.cf.vidya.shared.data.remote.video.VideoApi
import com.cf.vidya.shared.data.repository.RemoteAuthRepository
import com.cf.vidya.shared.data.repository.RemoteBookmarkRepository
import com.cf.vidya.shared.data.repository.RemoteExploreRepository
import com.cf.vidya.shared.data.repository.RemoteProfileRepository
import com.cf.vidya.shared.data.repository.RemoteSeriesDetailRepository
import com.cf.vidya.shared.data.repository.RemoteSeriesRepository
import com.cf.vidya.shared.data.repository.RemoteVideoRepository
import com.cf.vidya.shared.domain.repository.AuthRepository
import com.cf.vidya.shared.domain.repository.BookmarkRepository
import com.cf.vidya.shared.domain.repository.ExploreRepository
import com.cf.vidya.shared.domain.repository.LibraryRepository
import com.cf.vidya.shared.domain.repository.ProfileRepository
import com.cf.vidya.shared.domain.repository.SeriesDetailRepository
import com.cf.vidya.shared.domain.repository.SeriesRepository
import com.cf.vidya.shared.domain.repository.SubscriptionRepository
import com.cf.vidya.shared.domain.repository.VideoRepository
import com.cf.vidya.shared.domain.usecase.GetExploreClipsUseCase
import com.cf.vidya.shared.domain.usecase.GetHomeFeedUseCase
import com.cf.vidya.shared.domain.usecase.GetPlaybackUseCase
import com.cf.vidya.shared.domain.usecase.GetProfileOverviewUseCase
import com.cf.vidya.shared.domain.usecase.GetSavedSeriesUseCase
import com.cf.vidya.shared.domain.usecase.GetSeriesEpisodesUseCase
import com.cf.vidya.shared.domain.usecase.GetSeriesUseCase
import com.cf.vidya.shared.domain.usecase.GetTrialOfferUseCase
import com.cf.vidya.shared.domain.usecase.IsLoggedInUseCase
import com.cf.vidya.shared.domain.usecase.LogoutUseCase
import com.cf.vidya.shared.domain.usecase.OpenVideoUseCase
import com.cf.vidya.shared.domain.usecase.SaveWatchProgressUseCase
import com.cf.vidya.shared.domain.usecase.SendOtpUseCase
import com.cf.vidya.shared.domain.usecase.RefreshClipUrlUseCase
import com.cf.vidya.shared.domain.usecase.SetVideoSavedUseCase
import com.cf.vidya.shared.domain.usecase.StartTrialUseCase
import com.cf.vidya.shared.domain.usecase.VerifyOtpUseCase
import com.cf.vidya.shared.presentation.explore.ExploreViewModel
import com.cf.vidya.shared.presentation.home.HomeViewModel
import com.cf.vidya.shared.presentation.library.LibraryViewModel
import com.cf.vidya.shared.presentation.login.LoginViewModel
import com.cf.vidya.shared.presentation.otp.OtpViewModel
import com.cf.vidya.shared.presentation.player.PlayerViewModel
import com.cf.vidya.shared.presentation.premium.PremiumViewModel
import com.cf.vidya.shared.presentation.profile.ProfileViewModel
import com.cf.vidya.shared.presentation.series.SeriesViewModel
import com.cf.vidya.shared.presentation.settings.SettingsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Name of the Koin property that switches HTTP logging on (the app sets it for debug builds). */
const val HTTP_LOGGING_PROPERTY = "httpLogging"

/** A coroutine scope that lives as long as the app, for work that must finish after a screen closes. */
val APP_SCOPE = named("appScope")

val appModule = module {
    single(APP_SCOPE) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { PendingProgressSaves() }
}

val networkModule = module {
    single { SessionEvents() }
    single {
        val tokenStore = get<TokenStore>()
        val sessionEvents = get<SessionEvents>()
        createHttpClient(
            enableLogging = getProperty(HTTP_LOGGING_PROPERTY, false),
            auth = { installBearerAuth(tokenStore, sessionEvents) },
        )
    }
    single { AuthApi(get()) }
    single { HomeApi(get()) }
    single { MeApi(get()) }
    single { VideoApi(get()) }
    single { SeriesApi(get()) }
    single { ExploreApi(get()) }
}

// Fake repositories are swapped for real ones as each API is integrated — nothing else changes.
val dataModule = module {
    single<SeriesRepository> { RemoteSeriesRepository(get(), get()) }
    single<AuthRepository> { RemoteAuthRepository(get(), get(), get()) }
    single<LibraryRepository> { FakeLibraryRepository() }
    single<ProfileRepository> { RemoteProfileRepository(get()) }
    single<ExploreRepository> { RemoteExploreRepository(get()) }
    single<BookmarkRepository> { RemoteBookmarkRepository(get()) }
    single<SubscriptionRepository> { FakeSubscriptionRepository() }
    single<VideoRepository> { RemoteVideoRepository(get()) }
    single<SeriesDetailRepository> { RemoteSeriesDetailRepository(get()) }
}

val domainModule = module {
    factoryOf(::GetHomeFeedUseCase)
    factoryOf(::IsLoggedInUseCase)
    factoryOf(::SendOtpUseCase)
    factoryOf(::VerifyOtpUseCase)
    factoryOf(::GetSavedSeriesUseCase)
    factoryOf(::GetProfileOverviewUseCase)
    factoryOf(::GetExploreClipsUseCase)
    factoryOf(::RefreshClipUrlUseCase)
    factoryOf(::SetVideoSavedUseCase)
    factoryOf(::GetTrialOfferUseCase)
    factoryOf(::StartTrialUseCase)
    factoryOf(::LogoutUseCase)
    factoryOf(::OpenVideoUseCase)
    factoryOf(::GetPlaybackUseCase)
    factoryOf(::GetSeriesEpisodesUseCase)
    factoryOf(::SaveWatchProgressUseCase)
    factoryOf(::GetSeriesUseCase)
}

val presentationModule = module {
    viewModelOf(::HomeViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::LibraryViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::ExploreViewModel)
    viewModelOf(::PremiumViewModel)
    viewModelOf(::SettingsViewModel)
    // The mobile number comes from the screen: koinViewModel { parametersOf(mobile) }
    viewModel { params -> OtpViewModel(mobile = params.get(), sendOtp = get(), verifyOtp = get()) }
    // The series id comes from the screen: koinViewModel { parametersOf(seriesId) }
    viewModel { params ->
        SeriesViewModel(seriesId = params.get(), getSeries = get(), getEpisodes = get(), pendingSaves = get())
    }
    // From the screen: koinViewModel { parametersOf(videoId, seriesId) }; seriesId may be null.
    viewModel { params ->
        PlayerViewModel(
            videoId = params[0],
            seriesId = params[1],
            getEpisodes = get(),
            openVideo = get(),
            getPlayback = get(),
            saveProgress = get(),
            backgroundScope = get(APP_SCOPE),
        )
    }
}

val sharedModules = listOf(appModule, networkModule, dataModule, domainModule, presentationModule)
