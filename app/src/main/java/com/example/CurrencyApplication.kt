package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsPreferences
import com.example.data.remote.FrankfurterApiService
import com.example.data.remote.OpenErApiService
import com.example.data.repository.CurrencyRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class CurrencyApplication : Application() {

    lateinit var repository: CurrencyRepository
        private set

    lateinit var settingsPreferences: SettingsPreferences
        private set

    override fun onCreate() {
        super.onCreate()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
                    else HttpLoggingInterceptor.Level.NONE
                }
            )
            .build()

        val openErApi = Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenErApiService::class.java)

        val frankfurterApi = Retrofit.Builder()
            .baseUrl("https://api.frankfurter.dev/")
            .client(okHttp)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FrankfurterApiService::class.java)

        val db = AppDatabase.getInstance(this)
        settingsPreferences = SettingsPreferences(this)
        repository = CurrencyRepository(
            openErApi = openErApi,
            frankfurterApi = frankfurterApi,
            rateCacheDao = db.rateCacheDao(),
            favoriteDao = db.favoriteDao(),
            historyDao = db.conversionHistoryDao(),
            historicalCacheDao = db.historicalCacheDao(),
            moshi = moshi,
        )
    }
}
