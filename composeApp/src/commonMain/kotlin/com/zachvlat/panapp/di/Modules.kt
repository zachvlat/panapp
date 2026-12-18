package com.zachvlat.panapp.di

import com.russhwolf.settings.Settings
import com.zachvlat.panapp.core.cache.JsonCache
import com.zachvlat.panapp.core.network.ApiConfig
import com.zachvlat.panapp.core.network.createHttpClient
import com.zachvlat.panapp.data.FixturesRepository
import com.zachvlat.panapp.data.NewsRepository
import com.zachvlat.panapp.data.RosterRepository
import com.zachvlat.panapp.data.StandingsRepository
import com.zachvlat.panapp.ui.fixtures.FixturesViewModel
import com.zachvlat.panapp.ui.language.LanguageStore
import com.zachvlat.panapp.ui.news.NewsViewModel
import com.zachvlat.panapp.ui.roster.RosterViewModel
import com.zachvlat.panapp.ui.standings.StandingsViewModel
import com.zachvlat.panapp.ui.theme.ThemeStore
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.time.Clock

private val appModule = module {
    single<Settings> { Settings() }
    single<Clock> { Clock.System }
    single { ThemeStore(get()) }
    single { LanguageStore(get()) }
    single { createHttpClient() }
    single { JsonCache(get(), get()) }
    single { NewsRepository(get(), get(), get()) }
    single { RosterRepository(get(), get(), get()) }
    single { FixturesRepository(get(), get(), get()) }
    single { StandingsRepository(get(), get()) }
    viewModel { NewsViewModel(get(), get()) }
    viewModel { RosterViewModel(get(), get()) }
    viewModel { FixturesViewModel(get(), get()) }
    viewModel { StandingsViewModel(get(), get()) }
}

/** Called once per process, before the first composition. */
fun initKoin(api: ApiConfig) {
    startKoin { modules(appModule, module { single { api } }) }
}
