package com.driveview.ar.core.network

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.driveview.ar.BuildConfig
import com.driveview.ar.feature.auth.data.AuthApi
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {
    @Binds
    abstract fun tokenStore(store: EncryptedTokenStore): TokenStore

    @Binds
    abstract fun textCipher(cipher: KeystoreCipher): TextCipher

    companion object {
        @Provides
        @Singleton
        fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("session") }

        // Signing in and refreshing use a client of their own: a refresh must never wait for another refresh.
        @Provides
        @Singleton
        fun authApi(): AuthApi = apiRetrofit(BuildConfig.API_BASE_URL, OkHttpClient()).create()

        /** For every API except [AuthApi]. */
        @Provides
        @Singleton
        fun retrofit(interceptor: TokenInterceptor, refresher: TokenRefresher): Retrofit = apiRetrofit(
            BuildConfig.API_BASE_URL,
            OkHttpClient.Builder().addInterceptor(interceptor).authenticator(refresher).build()
        )
    }
}

internal fun apiRetrofit(baseUrl: String, client: OkHttpClient): Retrofit {
    val json = Json { ignoreUnknownKeys = true }
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
}
