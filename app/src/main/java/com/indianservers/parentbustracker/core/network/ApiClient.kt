package com.indianservers.parentbustracker.core.network

import com.indianservers.parentbustracker.data.remote.BusTrackingApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object ApiClient {
    private val apiCache = ConcurrentHashMap<String, BusTrackingApi>()
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    fun create(apiBaseUrl: String): BusTrackingApi {
        val normalizedBaseUrl = apiBaseUrl.trim().let { url ->
            if (url.endsWith("/")) url else "$url/"
        }

        return apiCache.getOrPut(normalizedBaseUrl) {
            Retrofit.Builder()
                .baseUrl(normalizedBaseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(BusTrackingApi::class.java)
        }
    }
}
