package com.cf.vidya.shared.di

import com.cf.vidya.shared.core.network.createHttpClient
import com.cf.vidya.shared.core.session.SessionEvents
import com.cf.vidya.shared.data.fake.FakeExploreRepository
import com.cf.vidya.shared.data.fake.FakeLibraryRepository
import com.cf.vidya.shared.data.fake.FakeSubscriptionRepository
import com.cf.vidya.shared.data.local.TokenStore
import com.cf.vidya.shared.data.remote.auth.AuthApi
import com.cf.vidya.shared.data.remote.auth.installBearerAuth
import com.cf.vidya.shared.data.remote.home.HomeApi
import com.cf.vidya.shared.data.remote.me.MeApi
import com.cf.vidya.shared.data.repository.RemoteAuthRepository
import com.cf.vidya.shared.data.repository.RemoteProfileRepository
import com.cf.vidya.shared.data.repository.RemoteSeriesRepository
import com.cf.vidya.shared.domain.repository.AuthRepository
import com.cf.vidya.shared.domain.repository.ExploreRepository
import com.cf.vidya.shared.domain.repository.LibraryRepository
import com.cf.vidya.shared.domain.repository.ProfileRepository
import com.cf.vidya.shared.domain.repository.SeriesRepository
import com.cf.vidya.shared.domain.repository.SubscriptionRepository
import com.cf.vidya.shared.domain.usecase.GetExploreFeedUseCase
import com.cf.vidya.shared.domain.usecase.GetHomeFeedUseCase
import com.cf.vidya.shared.domain.usecase.GetProfileOverviewUseCase
import com.cf.vidya.shared.domain.usecase.GetSavedSeriesUseCase
import com.cf.vidya.shared.domain.usecase.GetTrialOfferUseCase
import com.cf.vidya.shared.domain.usecase.IsLoggedInUseCase
import com.cf.vidya.shared.domain.usecase.LogoutUseCase
import com.cf.vidya.shared.domain.usecase.SendOtpUseCase
import com.cf.vidya.shared.domain.usecase.SetSeriesSavedUseCase
import com.cf.vidya.shared.domain.usecase.SetVideoLikedUseCase
import com.cf.vidya.shared.domain.usecase.StartTrialUseCase
import com.cf.vidya.shared.domain.usecase.VerifyOtpUseCase
import com.cf.vidya.shared.presentation.explore.ExploreViewModel
import com.cf.vidya.shared.presentation.home.HomeViewModel
import com.cf.vidya.shared.presentation.library.LibraryViewModel
import com.cf.vidya.shared.presentation.login.LoginViewModel
import com.cf.vidya.shared.presentation.otp.OtpViewModel
import com.cf.vidya.shared.presentation.premium.PremiumViewModel
import com.cf.vidya.shared.presentation.profile.ProfileViewModel
import com.cf.vidya.shared.presentation.settings.SettingsViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Name of the Koin property that switches HTTP logging on (the app sets it for debug builds). */
const val HTTP_LOGGING_PROPERTY = "httpLogging"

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
}

// Fake repositories are swapped for real ones as each API is integrated — nothing else changes.
val dataModule = module {
    single<SeriesRepository> { RemoteSeriesRepository(get(), get()) }
    single<AuthRepository> { RemoteAuthRepository(get(), get(), get()) }
    single<LibraryRepository> { FakeLibraryRepository() }
    single<ProfileRepository> { RemoteProfileRepository(get()) }
    single<ExploreRepository> { FakeExploreRepository() }
    single<SubscriptionRepository> { FakeSubscriptionRepository() }
}

val domainModule = module {
    factoryOf(::GetHomeFeedUseCase)
    factoryOf(::IsLoggedInUseCase)
    factoryOf(::SendOtpUseCase)
    factoryOf(::VerifyOtpUseCase)
    factoryOf(::GetSavedSeriesUseCase)
    factoryOf(::GetProfileOverviewUseCase)
    factoryOf(::GetExploreFeedUseCase)
    factoryOf(::SetVideoLikedUseCase)
    factoryOf(::SetSeriesSavedUseCase)
    factoryOf(::GetTrialOfferUseCase)
    factoryOf(::StartTrialUseCase)
    factoryOf(::LogoutUseCase)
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
}

val sharedModules = listOf(networkModule, dataModule, domainModule, presentationModule)
