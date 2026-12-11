package com.example.loopit.ui.viewmodel

import com.example.loopit.domain.model.CollectionPointWithDistance
import com.example.loopit.domain.model.UserCoordinates

data class CollectionMapUiState(
    val isLoading: Boolean = true,
    val collectionPoints: List<CollectionPointWithDistance> = emptyList(),
    val searchQuery: String = "",
    val userLocation: UserCoordinates? = null,
    @androidx.annotation.StringRes val errorMessage: Int? = null,
    val selectedDevice: String? = null
) {
    // Get available device types from collection points
    val availableDevices: List<String>
        get() = collectionPoints
            .flatMap { it.acceptedDevices }
            .map { it.name }
            .distinct()
            .sorted()

    // Filter collection points by location and device type
    val filteredPoints: List<CollectionPointWithDistance>
        get() = collectionPoints.filter { point ->

            val matchesSearch =
                point.name.contains(
                    searchQuery,
                    ignoreCase = true
                ) ||
                        point.address.contains(
                            searchQuery,
                            ignoreCase = true
                        )

            val matchesDevice =
                selectedDevice == null ||
                        point.acceptedDevices.any { device ->
                            device.name.equals(
                                selectedDevice,
                                ignoreCase = true
                            )
                        }

            matchesSearch && matchesDevice
        }
}

data class CollectionPointDetailsUiState(
    val isLoading: Boolean = true,
    val collectionPoint: CollectionPointWithDistance? = null,
    @androidx.annotation.StringRes val errorMessage: Int? = null
)