package com.blockid.app.di

import android.content.Context
import com.blockid.app.core.network.NetworkConnectivityManager
import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.core.security.AndroidKeystoreHelper
import com.blockid.app.core.security.BiometricHelper
import com.blockid.app.feature.auth.data.AuthRepository
import com.blockid.app.feature.auth.data.SupabaseAuthConfig
import com.blockid.app.feature.auth.data.SupabaseAuthService
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Singleton

/**
 * Core application dependency injection module.
 * Provides application-wide singleton dependencies.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient {
        return HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        prettyPrint = false
                        isLenient = true
                    }
                )
            }
        }
    }
}
