package com.aura.fx.di.module

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.aura.fx.auth.repository.AuthRepository
import com.aura.fx.auth.repository.AuthRepositoryImpl
import com.aura.fx.auth.viewmodel.AuthViewModel
import com.aura.fx.cloud.repository.CloudRepository
import com.aura.fx.cloud.repository.CloudRepositoryImpl
import com.aura.fx.cloud.viewmodel.CloudViewModel
import com.aura.fx.service.EffectsController
import com.aura.fx.settings.datastore.SettingsDataStore
import com.aura.fx.settings.repository.SettingsRepository
import com.aura.fx.settings.repository.SettingsRepositoryImpl
import com.aura.fx.settings.viewmodel.EffectsViewModel
import com.aura.fx.theme.datastore.ThemeDataStore
import com.aura.fx.theme.repository.ThemeRepository
import com.aura.fx.theme.repository.ThemeRepositoryImpl
import com.aura.fx.theme.viewmodel.ThemeViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

private val Context.effectsStore by preferencesDataStore(name = "effects")
private val Context.themeStore by preferencesDataStore(name = "theme")

val APP_SCOPE = named("appScope")

// Same split as Sessions: one module per layer.
val coreModule = module {
    single(APP_SCOPE) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
}

val dataStoreModule = module {
    single { SettingsDataStore(androidContext().effectsStore) }
    single { ThemeDataStore(androidContext().themeStore) }
}

val settingsModule = module {
    single<SettingsRepository> { SettingsRepositoryImpl(get(), get(APP_SCOPE)) }
    single { EffectsController(androidContext(), get(), get(APP_SCOPE)) }
}

val themeModule = module {
    single<ThemeRepository> { ThemeRepositoryImpl(get(), get(APP_SCOPE)) }
}

val authModule = module {
    single<AuthRepository> { AuthRepositoryImpl(androidContext()) }
}

val cloudModule = module {
    single<CloudRepository> { CloudRepositoryImpl(get()) }
}

val viewModelModule = module {
    viewModel { EffectsViewModel(get()) }
    viewModel { ThemeViewModel(get()) }
    viewModel { AuthViewModel(get()) }
    viewModel { CloudViewModel(get(), get(), get()) }
}
