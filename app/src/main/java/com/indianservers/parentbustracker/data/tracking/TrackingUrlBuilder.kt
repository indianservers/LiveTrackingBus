package com.indianservers.parentbustracker.data.tracking

internal object TrackingUrlBuilder {
    fun httpUrl(apiBaseUrl: String, pathPattern: String, busId: String): String {
        val baseUrl = apiBaseUrl.trim().trimEnd('/')
        return "$baseUrl/${pathPattern.format(busId.trim())}"
    }

    fun websocketUrl(apiBaseUrl: String, pathPattern: String, busId: String): String {
        val httpUrl = httpUrl(apiBaseUrl, pathPattern, busId)
        return when {
            httpUrl.startsWith("https://") -> httpUrl.replaceFirst("https://", "wss://")
            httpUrl.startsWith("http://") -> httpUrl.replaceFirst("http://", "ws://")
            else -> httpUrl
        }
    }
}
