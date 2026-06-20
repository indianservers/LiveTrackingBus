package com.indianservers.parentbustracker.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.indianservers.parentbustracker.data.local.AppPreferences
import com.indianservers.parentbustracker.data.network.NetworkMonitor
import com.indianservers.parentbustracker.data.notifications.LocalAlertNotifier
import com.indianservers.parentbustracker.data.repository.BusLocationRepositoryImpl
import com.indianservers.parentbustracker.data.repository.BusRouteRepositoryImpl
import com.indianservers.parentbustracker.data.repository.SettingsRepositoryImpl
import com.indianservers.parentbustracker.data.tracking.PollingLiveTrackingClient
import com.indianservers.parentbustracker.data.tracking.ServerFriendlyLiveTrackingClient
import com.indianservers.parentbustracker.data.tracking.SseLiveTrackingClient
import com.indianservers.parentbustracker.data.tracking.WebSocketLiveTrackingClient
import com.indianservers.parentbustracker.domain.usecase.BuildTripStatusUseCase
import com.indianservers.parentbustracker.domain.usecase.BuildStopApproachInfoUseCase
import com.indianservers.parentbustracker.domain.usecase.BuildSafetyAlertUseCase
import com.indianservers.parentbustracker.domain.usecase.GetAppSettingsUseCase
import com.indianservers.parentbustracker.domain.usecase.GetBusRouteConfigUseCase
import com.indianservers.parentbustracker.domain.usecase.GetLatestBusLocationUseCase
import com.indianservers.parentbustracker.domain.usecase.ObserveLiveBusLocationUseCase
import com.indianservers.parentbustracker.domain.usecase.ObserveNetworkStatusUseCase
import com.indianservers.parentbustracker.domain.usecase.SaveAppSettingsUseCase
import com.indianservers.parentbustracker.domain.usecase.ShouldNotifyAlertUseCase
import com.indianservers.parentbustracker.domain.usecase.ValidateSettingsUseCase
import com.indianservers.parentbustracker.presentation.home.HomeScreen
import com.indianservers.parentbustracker.presentation.home.HomeViewModel
import com.indianservers.parentbustracker.presentation.settings.SettingsScreen
import com.indianservers.parentbustracker.presentation.settings.SettingsViewModel
import com.indianservers.parentbustracker.presentation.splash.SplashScreen
import com.indianservers.parentbustracker.presentation.splash.SplashViewModel

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val context = LocalContext.current.applicationContext
    val appPreferences = remember { AppPreferences(context) }
    val networkMonitor = remember { NetworkMonitor(context) }
    val localAlertNotifier = remember { LocalAlertNotifier(context) }
    val settingsRepository = remember { SettingsRepositoryImpl(appPreferences) }
    val busLocationRepository = remember { BusLocationRepositoryImpl() }
    val busRouteRepository = remember { BusRouteRepositoryImpl() }
    val liveTrackingClient = remember {
        ServerFriendlyLiveTrackingClient(
            sseClient = SseLiveTrackingClient(),
            webSocketClient = WebSocketLiveTrackingClient(),
            pollingClient = PollingLiveTrackingClient(busLocationRepository),
        )
    }
    val getSettingsUseCase = remember { GetAppSettingsUseCase(settingsRepository) }
    val getLatestBusLocationUseCase = remember { GetLatestBusLocationUseCase(busLocationRepository) }
    val getBusRouteConfigUseCase = remember { GetBusRouteConfigUseCase(busRouteRepository) }
    val observeLiveBusLocationUseCase = remember { ObserveLiveBusLocationUseCase(liveTrackingClient) }
    val buildTripStatusUseCase = remember { BuildTripStatusUseCase() }
    val buildStopApproachInfoUseCase = remember { BuildStopApproachInfoUseCase() }
    val buildSafetyAlertUseCase = remember { BuildSafetyAlertUseCase() }
    val shouldNotifyAlertUseCase = remember { ShouldNotifyAlertUseCase() }
    val observeNetworkStatusUseCase = remember { ObserveNetworkStatusUseCase(networkMonitor) }
    val saveSettingsUseCase = remember { SaveAppSettingsUseCase(settingsRepository) }
    val validateSettingsUseCase = remember { ValidateSettingsUseCase() }

    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
    ) {
        composable(Routes.SPLASH) {
            val splashViewModel: SplashViewModel = viewModel(
                factory = viewModelFactory {
                    SplashViewModel(getSettingsUseCase)
                },
            )
            SplashScreen(
                viewModel = splashViewModel,
                onRouteReady = { route ->
                    navController.navigate(route) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(Routes.HOME) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = viewModelFactory {
                    HomeViewModel(
                        getAppSettingsUseCase = getSettingsUseCase,
                        getLatestBusLocationUseCase = getLatestBusLocationUseCase,
                        observeLiveBusLocationUseCase = observeLiveBusLocationUseCase,
                        buildTripStatusUseCase = buildTripStatusUseCase,
                        buildStopApproachInfoUseCase = buildStopApproachInfoUseCase,
                        getBusRouteConfigUseCase = getBusRouteConfigUseCase,
                        buildSafetyAlertUseCase = buildSafetyAlertUseCase,
                        shouldNotifyAlertUseCase = shouldNotifyAlertUseCase,
                        observeNetworkStatusUseCase = observeNetworkStatusUseCase,
                        alertNotifier = localAlertNotifier,
                    )
                },
            )
            HomeScreen(
                viewModel = homeViewModel,
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.SETTINGS) {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = viewModelFactory {
                    SettingsViewModel(
                        getAppSettingsUseCase = getSettingsUseCase,
                        saveAppSettingsUseCase = saveSettingsUseCase,
                        validateSettingsUseCase = validateSettingsUseCase,
                        settingsRepository = settingsRepository,
                    )
                },
            )
            SettingsScreen(
                viewModel = settingsViewModel,
                onSaved = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.SETTINGS) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}

private inline fun <reified T : ViewModel> viewModelFactory(
    crossinline create: () -> T,
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
        if (modelClass.isAssignableFrom(T::class.java)) {
            return create() as VM
        }
        error("Unknown ViewModel class: ${modelClass.name}")
    }
}
