package com.indianservers.parentbustracker.presentation.home

import com.indianservers.parentbustracker.core.map.MapConstants
import com.indianservers.parentbustracker.domain.alerts.AlertNotifier
import com.indianservers.parentbustracker.domain.model.BusLocation
import com.indianservers.parentbustracker.domain.model.BusRouteConfig
import com.indianservers.parentbustracker.domain.model.AppSettings
import com.indianservers.parentbustracker.domain.model.SafetyAlert
import com.indianservers.parentbustracker.domain.model.SchoolStop
import com.indianservers.parentbustracker.domain.network.NetworkStatusProvider
import com.indianservers.parentbustracker.domain.repository.BusLocationRepository
import com.indianservers.parentbustracker.domain.repository.BusRouteRepository
import com.indianservers.parentbustracker.domain.repository.SettingsRepository
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingClient
import com.indianservers.parentbustracker.domain.tracking.LiveTrackingEvent
import com.indianservers.parentbustracker.domain.tracking.TrackingTransportMode
import com.indianservers.parentbustracker.domain.usecase.BuildTripStatusUseCase
import com.indianservers.parentbustracker.domain.usecase.BuildSafetyAlertUseCase
import com.indianservers.parentbustracker.domain.usecase.BuildStopApproachInfoUseCase
import com.indianservers.parentbustracker.domain.usecase.GetAppSettingsUseCase
import com.indianservers.parentbustracker.domain.usecase.GetBusRouteConfigUseCase
import com.indianservers.parentbustracker.domain.usecase.GetLatestBusLocationUseCase
import com.indianservers.parentbustracker.domain.usecase.ObserveLiveBusLocationUseCase
import com.indianservers.parentbustracker.domain.usecase.ObserveNetworkStatusUseCase
import com.indianservers.parentbustracker.domain.usecase.ShouldNotifyAlertUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads selected bus ID and exposes map state`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
            ),
        )
        val locationRepository = FakeBusLocationRepository()
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(FakeLiveTrackingClient()),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("BUS-001", state.selectedBusId)
        assertEquals("https://indianservers.com/busapi", state.apiBaseUrl)
        assertTrue(state.isConfigured)
        assertEquals(MapConstants.DEFAULT_MAP_LATITUDE, state.mapLatitude, 0.0)
        assertEquals(MapConstants.DEFAULT_MAP_LONGITUDE, state.mapLongitude, 0.0)
        assertEquals(MapConstants.DEFAULT_MAP_ZOOM, state.mapZoom, 0.0)
        assertNull(state.errorMessage)
    }

    @Test
    fun `empty bus ID state does not crash and exposes settings message`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "",
            ),
        )
        val locationRepository = FakeBusLocationRepository()
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(FakeLiveTrackingClient()),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isConfigured)
        assertEquals("", state.selectedBusId)
        assertEquals("No bus selected. Please configure bus ID in settings.", state.errorMessage)
    }

    @Test
    fun `manual refresh updates map marker with latest bus location`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
            ),
        )
        val locationRepository = FakeBusLocationRepository(
            result = Result.success(
                BusLocation(
                    busId = "BUS-001",
                    latitude = 16.51,
                    longitude = 80.65,
                    speedKmph = 32.0,
                    heading = 90f,
                    lastUpdatedAt = "2026-06-20T17:30:00Z",
                    status = "Moving",
                ),
            ),
        )
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(FakeLiveTrackingClient()),
            buildTripStatusUseCase = BuildTripStatusUseCase(
                nowMillis = { 1_781_976_630_000L },
            ),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        viewModel.refreshLatestLocation()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(16.51, state.mapLatitude, 0.0)
        assertEquals(80.65, state.mapLongitude, 0.0)
        assertEquals("Latest location loaded.", state.trackingStatusText)
        assertEquals("Moving", state.markerStatusText)
        assertEquals("2026-06-20T17:30:00Z", state.lastUpdatedAt)
        assertEquals("Moving", state.tripStatus.movementState.label)
        assertEquals("Fresh", state.tripStatus.freshness.label)
        assertFalse(state.isRefreshingLocation)
        assertNull(state.errorMessage)
        assertEquals(1, locationRepository.requestCount)
    }

    @Test
    fun `manual refresh failure keeps default marker and shows error`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
            ),
        )
        val locationRepository = FakeBusLocationRepository(
            result = Result.failure(IllegalStateException("Latest bus location is not available.")),
        )
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(FakeLiveTrackingClient()),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        viewModel.refreshLatestLocation()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(MapConstants.DEFAULT_MAP_LATITUDE, state.mapLatitude, 0.0)
        assertEquals(MapConstants.DEFAULT_MAP_LONGITUDE, state.mapLongitude, 0.0)
        assertEquals("Latest bus location is not available.", state.errorMessage)
        assertFalse(state.isRefreshingLocation)
    }

    @Test
    fun `manual refresh without selected bus does not call API`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "",
            ),
        )
        val locationRepository = FakeBusLocationRepository()
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(FakeLiveTrackingClient()),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        viewModel.refreshLatestLocation()
        advanceUntilIdle()

        assertEquals(0, locationRepository.requestCount)
        assertEquals(
            "No bus selected. Please configure bus ID in settings.",
            viewModel.uiState.value.errorMessage,
        )
    }

    @Test
    fun `foreground tracking consumes live tracking stream events`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
            ),
        )
        val locationRepository = FakeBusLocationRepository()
        val liveTrackingClient = FakeLiveTrackingClient(
            events = listOf(
                LiveTrackingEvent.TransportChanged(TrackingTransportMode.SSE),
                LiveTrackingEvent.LocationUpdated(
                    location = BusLocation(
                        busId = "BUS-001",
                        latitude = 16.52,
                        longitude = 80.66,
                        speedKmph = null,
                        heading = null,
                        lastUpdatedAt = "2026-06-20T17:45:00Z",
                        status = "Moving",
                    ),
                    transportMode = TrackingTransportMode.SSE,
                ),
            ),
        )
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(liveTrackingClient),
            buildTripStatusUseCase = BuildTripStatusUseCase(
                nowMillis = { 1_781_977_530_000L },
            ),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        viewModel.startForegroundTracking()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isTrackingActive)
        assertEquals(TrackingTransportMode.SSE, state.activeTransportMode)
        assertEquals(16.52, state.mapLatitude, 0.0)
        assertEquals(80.66, state.mapLongitude, 0.0)
        assertEquals("Moving", state.markerStatusText)
        assertEquals("2026-06-20T17:45:00Z", state.lastUpdatedAt)
        assertEquals("Fresh", state.tripStatus.freshness.label)
        assertEquals(1, liveTrackingClient.observeCount)
        viewModel.stopForegroundTracking()
    }

    @Test
    fun `foreground tracking stops stream when requested`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
            ),
        )
        val locationRepository = FakeBusLocationRepository()
        val liveTrackingClient = FakeLiveTrackingClient()
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(liveTrackingClient),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        viewModel.startForegroundTracking()
        runCurrent()
        viewModel.stopForegroundTracking()
        runCurrent()

        assertFalse(viewModel.uiState.value.isTrackingActive)
        assertTrue(liveTrackingClient.closed)
    }

    @Test
    fun `foreground tracking without selected bus does not call API`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "",
            ),
        )
        val locationRepository = FakeBusLocationRepository()
        val routeRepository = FakeBusRouteRepository()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(FakeLiveTrackingClient()),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        viewModel.startForegroundTracking()
        runCurrent()

        assertFalse(viewModel.uiState.value.isTrackingActive)
        assertEquals(0, locationRepository.requestCount)
    }

    @Test
    fun `start requested before settings load begins tracking after configuration arrives`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
            ),
        )
        val liveTrackingClient = FakeLiveTrackingClient()

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(FakeBusLocationRepository()),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(liveTrackingClient),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(FakeBusRouteRepository()),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )

        viewModel.startForegroundTracking()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isTrackingActive)
        assertEquals(1, liveTrackingClient.observeCount)
    }

    @Test
    fun `loads route config for selected bus`() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository(
            AppSettings(
                apiBaseUrl = "https://indianservers.com/busapi",
                selectedBusId = "BUS-001",
                selectedStopId = "STOP-2",
            ),
        )
        val locationRepository = FakeBusLocationRepository()
        val routeRepository = FakeBusRouteRepository(
            result = Result.success(
                BusRouteConfig(
                    busId = "BUS-001",
                    routeName = "Morning Route",
                    vehicleNumber = "AP16AB1234",
                    selectedStopId = "STOP-2",
                    stops = listOf(
                        SchoolStop(
                            stopId = "STOP-1",
                            stopName = "Main Road",
                            latitude = 16.5,
                            longitude = 80.6,
                            sequence = 1,
                            scheduledTime = "08:00",
                        ),
                        SchoolStop(
                            stopId = "STOP-2",
                            stopName = "School Gate",
                            latitude = 16.51,
                            longitude = 80.61,
                            sequence = 2,
                            scheduledTime = "08:15",
                        ),
                    ),
                ),
            ),
        )

        val viewModel = HomeViewModel(
            getAppSettingsUseCase = GetAppSettingsUseCase(repository),
            getLatestBusLocationUseCase = GetLatestBusLocationUseCase(locationRepository),
            observeLiveBusLocationUseCase = ObserveLiveBusLocationUseCase(FakeLiveTrackingClient()),
            buildTripStatusUseCase = BuildTripStatusUseCase(),
            buildStopApproachInfoUseCase = BuildStopApproachInfoUseCase(),
            getBusRouteConfigUseCase = GetBusRouteConfigUseCase(routeRepository),
            buildSafetyAlertUseCase = BuildSafetyAlertUseCase(),
            shouldNotifyAlertUseCase = ShouldNotifyAlertUseCase(),
            observeNetworkStatusUseCase = ObserveNetworkStatusUseCase(FakeNetworkStatusProvider()),
            alertNotifier = FakeAlertNotifier(),
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Morning Route", state.routeConfig.routeName)
        assertEquals("AP16AB1234", state.routeConfig.vehicleNumber)
        assertEquals("School Gate", state.routeConfig.selectedStop?.stopName)
        assertEquals(1, routeRepository.requestCount)
    }

    private class FakeSettingsRepository(
        initialSettings: AppSettings,
    ) : SettingsRepository {
        private val settingsFlow = MutableStateFlow(initialSettings)

        override val appSettings: Flow<AppSettings> = settingsFlow

        override suspend fun saveSettings(
            apiBaseUrl: String,
            selectedBusId: String,
            selectedStopId: String,
            alertsEnabled: Boolean,
            notificationsEnabled: Boolean,
        ) {
            settingsFlow.value = AppSettings(
                apiBaseUrl = apiBaseUrl,
                selectedBusId = selectedBusId,
                selectedStopId = selectedStopId,
                alertsEnabled = alertsEnabled,
                notificationsEnabled = notificationsEnabled,
            )
        }

        override suspend fun resetSettings() {
            settingsFlow.value = AppSettings()
        }
    }

    private class FakeBusRouteRepository(
        private val result: Result<BusRouteConfig> = Result.failure(
            IllegalStateException("No fake route configured."),
        ),
    ) : BusRouteRepository {
        var requestCount = 0
            private set

        override suspend fun getBusRouteConfig(
            apiBaseUrl: String,
            busId: String,
            selectedStopId: String,
        ): Result<BusRouteConfig> {
            requestCount += 1
            return result
        }
    }

    private class FakeBusLocationRepository(
        private val result: Result<BusLocation> = Result.failure(
            IllegalStateException("No fake location configured."),
        ),
    ) : BusLocationRepository {
        var requestCount = 0
            private set

        override suspend fun getLatestBusLocation(
            apiBaseUrl: String,
            busId: String,
        ): Result<BusLocation> {
            requestCount += 1
            return result
        }
    }

    private class FakeLiveTrackingClient(
        private val events: List<LiveTrackingEvent> = emptyList(),
    ) : LiveTrackingClient {
        var observeCount = 0
            private set
        var closed = false
            private set

        override fun observeBusLocation(
            apiBaseUrl: String,
            busId: String,
            intervalSeconds: Long,
        ): Flow<LiveTrackingEvent> {
            observeCount += 1
            return kotlinx.coroutines.flow.flow {
                events.forEach { emit(it) }
            }
        }

        override fun close() {
            closed = true
        }
    }

    private class FakeNetworkStatusProvider(
        private val isOnline: Boolean = true,
    ) : NetworkStatusProvider {
        override fun observeIsOnline(): Flow<Boolean> = flowOf(isOnline)
    }

    private class FakeAlertNotifier : AlertNotifier {
        val shownAlerts = mutableListOf<SafetyAlert>()

        override fun createChannel() = Unit

        override fun showAlert(alert: SafetyAlert) {
            shownAlerts += alert
        }
    }
}
