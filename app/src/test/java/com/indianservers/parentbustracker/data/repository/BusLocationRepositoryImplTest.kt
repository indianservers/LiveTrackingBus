package com.indianservers.parentbustracker.data.repository

import com.indianservers.parentbustracker.data.remote.BusTrackingApi
import com.indianservers.parentbustracker.data.remote.dto.ApiResponseDto
import com.indianservers.parentbustracker.data.remote.dto.BusConfigDto
import com.indianservers.parentbustracker.data.remote.dto.BusLocationDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusLocationRepositoryImplTest {
    @Test
    fun `latest bus location success maps DTO to domain model`() = runTest {
        val repository = BusLocationRepositoryImpl(
            apiFactory = {
                FakeBusTrackingApi(
                    locationResponse = ApiResponseDto(
                        success = true,
                        message = null,
                        data = BusLocationDto(
                            busId = "BUS-001",
                            latitude = 16.51,
                            longitude = 80.65,
                            speedKmph = 30.0,
                            heading = 100f,
                            lastUpdatedAt = "2026-06-20T17:30:00Z",
                            status = "Moving",
                        ),
                    ),
                )
            },
        )

        val result = repository.getLatestBusLocation(
            apiBaseUrl = "https://indianservers.com/busapi",
            busId = "BUS-001",
        )

        assertTrue(result.isSuccess)
        val location = result.getOrThrow()
        assertEquals("BUS-001", location.busId)
        assertEquals(16.51, location.latitude, 0.0)
        assertEquals(80.65, location.longitude, 0.0)
        assertEquals("Moving", location.status)
    }

    @Test
    fun `backend failure returns failure result`() = runTest {
        val repository = BusLocationRepositoryImpl(
            apiFactory = {
                FakeBusTrackingApi(
                    locationResponse = ApiResponseDto(
                        success = false,
                        message = "Bus not found.",
                        data = null,
                    ),
                )
            },
        )

        val result = repository.getLatestBusLocation(
            apiBaseUrl = "https://indianservers.com/busapi",
            busId = "BUS-404",
        )

        assertTrue(result.isFailure)
        assertEquals("Bus not found.", result.exceptionOrNull()?.message)
    }

    @Test
    fun `missing configuration fails before creating API`() = runTest {
        var factoryCalled = false
        val repository = BusLocationRepositoryImpl(
            apiFactory = {
                factoryCalled = true
                FakeBusTrackingApi()
            },
        )

        val result = repository.getLatestBusLocation(
            apiBaseUrl = "",
            busId = "BUS-001",
        )

        assertTrue(result.isFailure)
        assertEquals(false, factoryCalled)
    }

    private class FakeBusTrackingApi(
        private val locationResponse: ApiResponseDto<BusLocationDto> = ApiResponseDto(
            success = false,
            message = "No fake response configured.",
            data = null,
        ),
    ) : BusTrackingApi {
        override suspend fun getLatestBusLocation(busId: String): ApiResponseDto<BusLocationDto> {
            return locationResponse
        }

        override suspend fun getBusConfig(busId: String): ApiResponseDto<BusConfigDto> {
            return ApiResponseDto(
                success = false,
                message = "Not used in this test.",
                data = null,
            )
        }
    }
}
