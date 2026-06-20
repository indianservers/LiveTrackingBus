package com.indianservers.parentbustracker.core.network

import com.indianservers.parentbustracker.data.remote.BusTrackingApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {
    fun create(apiBaseUrl: String): BusTrackingApi {
        val normalizedBaseUrl = apiBaseUrl.trim().let { url ->
            if (url.endsWith("/")) url else "$url/"
        }

        val okHttpClient = OkHttpClient.Builder()
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BusTrackingApi::class.java)
    }
}
