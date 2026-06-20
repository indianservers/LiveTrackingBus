package com.indianservers.parentbustracker.presentation.home

import com.indianservers.parentbustracker.core.map.MapConstants
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeUiStateTest {
    @Test
    fun `default map coordinates point to Vijayawada`() {
        val state = HomeUiState()

        assertEquals(MapConstants.DEFAULT_MAP_LATITUDE, state.mapLatitude, 0.0)
        assertEquals(MapConstants.DEFAULT_MAP_LONGITUDE, state.mapLongitude, 0.0)
        assertEquals(MapConstants.DEFAULT_MAP_ZOOM, state.mapZoom, 0.0)
    }
}
