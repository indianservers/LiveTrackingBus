package com.indianservers.parentbustracker.presentation.splash

data class SplashUiState(
    val isLoading: Boolean = true,
    val targetRoute: String? = null,
    val message: String = "Preparing Parents Bus Tracker",
)
