package com.example.loopit.ui.screens

import androidx.compose.ui.semantics.contentDescription

import androidx.compose.ui.semantics.clearAndSetSemantics

import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.loopit.domain.model.CollectionPointWithDistance
import com.example.loopit.ui.viewmodel.CollectionPointViewModel
import java.util.Locale
import androidx.compose.ui.tooling.preview.Preview
import com.example.loopit.ui.viewmodel.CollectionMapUiState
import com.example.loopit.domain.model.AcceptedDeviceModel
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapView
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import androidx.compose.material3.IconButton
import org.maplibre.android.camera.CameraUpdateFactory
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.example.loopit.domain.model.UserCoordinates
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.res.stringResource
import com.example.loopit.R

private val PrimaryColor = Color(0xFF6B3CE9)
private val MapBackground = Color(0xFFFAFAFC)
private val MapTextDark = Color(0xFF1A1A2E)
private val MapTextMuted = Color(0xFF7A7A8C)
private val MapPurpleLight = Color(0xFFF3EFFE)

@Composable
fun CollectionMapRoute(
    viewModel: CollectionPointViewModel,
    onPointClick: (Int) -> Unit,

    // Handle back navigation separately from Home
    onBackClick: () -> Unit,

    onHomeClick: () -> Unit,
    onRewardsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val uiState by viewModel.mapUiState.collectAsStateWithLifecycle()

    // Initialize the location provider
    val context = LocalContext.current

    val fusedLocationClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    // Request the current user location
    fun fetchUserLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return

        val priority = if (fineGranted) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        try {
            fusedLocationClient.getCurrentLocation(
                priority,
                CancellationTokenSource().token
            ).addOnSuccessListener { location ->
                if (location != null) {
                    viewModel.updateUserLocation(
                        UserCoordinates(
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                    )
                } else {
                    viewModel.updateUserLocation(null)
                }
            }.addOnFailureListener {
                viewModel.updateUserLocation(null)
            }
        } catch (e: SecurityException) {
            viewModel.updateUserLocation(null)
        }
    }

    // Handle the location permission result
    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val granted =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) {
                fetchUserLocation()
            } else {
                viewModel.updateUserLocation(null)
            }
        }

    // Request location when the screen opens
    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            fetchUserLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    CollectionMapScreen(
        uiState = uiState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onDeviceFilterChange = viewModel::updateDeviceFilter,
        onRetry = viewModel::loadCollectionPoints,
        onPointClick = onPointClick,

        // Pass the back navigation callback
        onBackClick = onBackClick,

        onHomeClick = onHomeClick,
        onRewardsClick = onRewardsClick,
        onProfileClick = onProfileClick
    )
}

@Composable
fun CollectionMapScreen(
    uiState: CollectionMapUiState,
    onSearchQueryChange: (String) -> Unit,
    onDeviceFilterChange: (String?) -> Unit = {},
    onRetry: () -> Unit,
    onPointClick: (Int) -> Unit,

    // Separate back navigation from Home navigation
    onBackClick: () -> Unit,

    onHomeClick: () -> Unit,
    onRewardsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Scaffold(
        containerColor = MapBackground,
        bottomBar = {
            CollectionMapBottomBar(
                onHomeClick = onHomeClick,
                onRewardsClick = onRewardsClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        // Return to the previous screen
                        .clickable(onClick = onBackClick),
                    contentAlignment = Alignment.Center
                ) {
                    val mapAccessibilityLabel = stringResource(R.string.qn_back)
                Text(
                        text = "←",
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = mapAccessibilityLabel
                    },
                        fontSize = 24.sp,
                        color = MapTextDark
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = stringResource(R.string.collection_map_title),                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MapTextDark
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.collection_map_search),                        color = MapTextMuted,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val radius = size.width * 0.30f

                        drawCircle(
                            color = MapTextMuted,
                            radius = radius,
                            center = Offset(
                                size.width * 0.40f,
                                size.height * 0.40f
                            ),
                            style = Stroke(width = 1.8.dp.toPx())
                        )

                        drawLine(
                            color = MapTextMuted,
                            start = Offset(
                                size.width * 0.62f,
                                size.height * 0.62f
                            ),
                            end = Offset(
                                size.width * 0.88f,
                                size.height * 0.88f
                            ),
                            strokeWidth = 1.8.dp.toPx()
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = PrimaryColor
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Display available device filters
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Show all collection points
                item {
                    FilterChip(
                        selected = uiState.selectedDevice == null,
                        onClick = {
                            onDeviceFilterChange(null)
                        },
                        label = {
                            Text(stringResource(R.string.collection_map_all_devices))                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryColor,
                            selectedLabelColor = Color.White
                        )
                    )
                }

                // Display device types from the database
                items(uiState.availableDevices) { device ->
                    FilterChip(
                        selected = uiState.selectedDevice == device,
                        onClick = {
                            onDeviceFilterChange(
                                if (uiState.selectedDevice == device) {
                                    null
                                } else {
                                    device
                                }
                            )
                        },
                        label = {
                            Text(device)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryColor,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Display the interactive map using filtered collection points
            InteractiveMap(
                points = uiState.filteredPoints,
                onPointClick = onPointClick,
                userLocation = uiState.userLocation
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(
                    R.string.collection_map_nearby,
                    uiState.filteredPoints.size
                ),                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MapTextDark
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryColor
                        )
                    }
                }

                uiState.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.errorMessage?.let { stringResource(it) }.orEmpty(),
                            color = MaterialTheme.colorScheme.error
                        )

                        TextButton(
                            onClick = onRetry
                        ) {
                            Text(stringResource(R.string.collection_map_retry))                        }
                    }
                }

                uiState.filteredPoints.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.collection_map_no_points))                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(
                            items = uiState.filteredPoints,
                            key = { it.id }
                        ) { point ->
                            CollectionPointCard(
                                point = point,
                                onClick = {
                                    onPointClick(point.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveMap(
    points: List<CollectionPointWithDistance>,
    onPointClick: (Int) -> Unit,
    focusOnSinglePoint: Boolean = false,
    userLocation: UserCoordinates? = null
) {
    // Keep the Android Studio preview working
    if (LocalInspectionMode.current) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(
                    MapPurpleLight,
                    RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                stringResource(R.string.collection_map_preview),
                color = PrimaryColor
            )        }
        return
    }

    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val currentPoints =
        androidx.compose.runtime.rememberUpdatedState(points)

    val currentOnPointClick =
        androidx.compose.runtime.rememberUpdatedState(onPointClick)

    val currentUserLocation =
        androidx.compose.runtime.rememberUpdatedState(userLocation)

    // Convert collection points into geographic features
    fun createFeatures(
        collectionPoints: List<CollectionPointWithDistance>
    ): FeatureCollection {
        val features = collectionPoints.map { point ->
            Feature.fromGeometry(
                Point.fromLngLat(
                    point.longitude,
                    point.latitude
                )
            ).apply {
                addNumberProperty("pointId", point.id)
                addStringProperty("name", point.name)
            }
        }

        return FeatureCollection.fromFeatures(features)
    }

    // Convert the user location into a geographic feature
    fun createUserLocationFeature(
        location: UserCoordinates?
    ): FeatureCollection {
        val features = if (location != null) {
            listOf(
                Feature.fromGeometry(
                    Point.fromLngLat(
                        location.longitude,
                        location.latitude
                    )
                )
            )
        } else {
            emptyList()
        }

        return FeatureCollection.fromFeatures(features)
    }

    // Initialize MapLibre
    val mapView = remember(context) {
        MapLibre.getInstance(context)

        MapView(context).apply {
            onCreate(null)
        }
    }

    // Manage the map lifecycle
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }

        lifecycle.addObserver(observer)

        onDispose {
            lifecycle.removeObserver(observer)

            if (lifecycle.currentState.isAtLeast(
                    Lifecycle.State.RESUMED
                )
            ) {
                mapView.onPause()
            }

            if (lifecycle.currentState.isAtLeast(
                    Lifecycle.State.STARTED
                )
            ) {
                mapView.onStop()
            }

            mapView.onDestroy()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
    ) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->

                        // Load the geographic map
                        map.setStyle(
                            "https://tiles.openfreemap.org/styles/liberty"
                        ) { style ->

                            val selectedPoint =
                                currentPoints.value.firstOrNull()

                            // Set the initial camera position
                            if (focusOnSinglePoint &&
                                selectedPoint != null
                            ) {
                                map.cameraPosition =
                                    CameraPosition.Builder()
                                        .target(
                                            LatLng(
                                                selectedPoint.latitude,
                                                selectedPoint.longitude
                                            )
                                        )
                                        .zoom(15.0)
                                        .build()
                            } else {
                                map.cameraPosition =
                                    CameraPosition.Builder()
                                        .target(
                                            LatLng(26.3200, 50.1200)
                                        )
                                        .zoom(9.5)
                                        .build()
                            }

                            // Collection points source
                            style.addSource(
                                GeoJsonSource(
                                    "collection-points-source",
                                    createFeatures(
                                        currentPoints.value
                                    )
                                )
                            )

                            // Display collection points as purple circles
                            style.addLayer(
                                CircleLayer(
                                    "collection-points-layer",
                                    "collection-points-source"
                                ).withProperties(
                                    circleRadius(9f),
                                    circleColor("#6B3CE9"),
                                    circleStrokeColor("#FFFFFF"),
                                    circleStrokeWidth(2.5f),
                                    circleOpacity(1f)
                                )
                            )

                            // User location source
                            style.addSource(
                                GeoJsonSource(
                                    "user-location-source",
                                    createUserLocationFeature(
                                        currentUserLocation.value
                                    )
                                )
                            )

                            // Decorative blue location halo
                            style.addLayer(
                                CircleLayer(
                                    "user-location-halo",
                                    "user-location-source"
                                ).withProperties(
                                    circleRadius(18f),
                                    circleColor("#4285F4"),
                                    circleOpacity(0.18f)
                                )
                            )

                            // Blue user location marker
                            style.addLayer(
                                CircleLayer(
                                    "user-location-layer",
                                    "user-location-source"
                                ).withProperties(
                                    circleRadius(7f),
                                    circleColor("#4285F4"),
                                    circleStrokeColor("#FFFFFF"),
                                    circleStrokeWidth(2.5f)
                                )
                            )

                            // Open collection point details when a marker is clicked
                            map.addOnMapClickListener { location ->

                                val screenPoint =
                                    map.projection.toScreenLocation(
                                        location
                                    )

                                val selectedFeatures =
                                    map.queryRenderedFeatures(
                                        screenPoint,
                                        "collection-points-layer"
                                    )

                                val pointId =
                                    selectedFeatures.firstOrNull()
                                        ?.getNumberProperty("pointId")
                                        ?.toInt()

                                if (pointId != null) {
                                    currentOnPointClick.value(pointId)
                                    true
                                } else {
                                    false
                                }
                            }
                        }
                    }
                }
            },

            update = { view ->

                // Read current state to observe location and search changes
                val updatedPoints = currentPoints.value
                val updatedLocation = currentUserLocation.value

                view.getMapAsync { map ->
                    map.getStyle { style ->

                        // Update collection point markers
                        style.getSourceAs<GeoJsonSource>(
                            "collection-points-source"
                        )?.setGeoJson(
                            createFeatures(updatedPoints)
                        )

                        // Update the user location marker
                        style.getSourceAs<GeoJsonSource>(
                            "user-location-source"
                        )?.setGeoJson(
                            createUserLocationFeature(updatedLocation)
                        )
                    }
                }
            },

            modifier = Modifier.fillMaxSize()
        )

        // Map controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            // My Location button
            if (!focusOnSinglePoint && userLocation != null) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 4.dp
                    )
                ) {
                    IconButton(
                        onClick = {
                            val location =
                                currentUserLocation.value

                            if (location != null) {
                                mapView.getMapAsync { map ->
                                    map.animateCamera(
                                        CameraUpdateFactory
                                            .newLatLngZoom(
                                                LatLng(
                                                    location.latitude,
                                                    location.longitude
                                                ),
                                                13.0
                                            )
                                    )
                                }
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        val locationAccessibilityLabel = stringResource(R.string.cd_map_my_location)
                    // Draw the location icon
                        Canvas(
                            modifier = Modifier.size(22.dp).clearAndSetSemantics { contentDescription = locationAccessibilityLabel }
                        ) {
                            val centerPoint = Offset(
                                size.width / 2,
                                size.height / 2
                            )

                            val radius = size.width * 0.30f
                            val lineWidth = 1.8.dp.toPx()

                            drawCircle(
                                color = PrimaryColor,
                                radius = radius,
                                center = centerPoint,
                                style = Stroke(width = lineWidth)
                            )

                            drawCircle(
                                color = PrimaryColor,
                                radius = size.width * 0.12f,
                                center = centerPoint
                            )

                            drawLine(
                                color = PrimaryColor,
                                start = Offset(
                                    centerPoint.x, 0f
                                ),
                                end = Offset(
                                    centerPoint.x,
                                    centerPoint.y - radius
                                ),
                                strokeWidth = lineWidth
                            )

                            drawLine(
                                color = PrimaryColor,
                                start = Offset(
                                    centerPoint.x,
                                    centerPoint.y + radius
                                ),
                                end = Offset(
                                    centerPoint.x, size.height
                                ),
                                strokeWidth = lineWidth
                            )

                            drawLine(
                                color = PrimaryColor,
                                start = Offset(
                                    0f, centerPoint.y
                                ),
                                end = Offset(
                                    centerPoint.x - radius,
                                    centerPoint.y
                                ),
                                strokeWidth = lineWidth
                            )

                            drawLine(
                                color = PrimaryColor,
                                start = Offset(
                                    centerPoint.x + radius,
                                    centerPoint.y
                                ),
                                end = Offset(
                                    size.width, centerPoint.y
                                ),
                                strokeWidth = lineWidth
                            )
                        }
                    }
                }
            }

            // Zoom controls
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 4.dp
                )
            ) {
                Column(
                    horizontalAlignment =
                        Alignment.CenterHorizontally
                ) {

                    // Zoom in
                    IconButton(
                        onClick = {
                            mapView.getMapAsync { map ->
                                map.animateCamera(
                                    CameraUpdateFactory.zoomIn()
                                )
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        val mapAccessibilityLabel = stringResource(R.string.cd_map_zoom_in)
                Text(
                            text = "+",
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = mapAccessibilityLabel
                    },
                            fontSize = 24.sp,
                            color = PrimaryColor
                        )
                    }

                    // Separator
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(1.dp)
                            .background(Color.LightGray)
                    )

                    // Zoom out
                    IconButton(
                        onClick = {
                            mapView.getMapAsync { map ->
                                map.animateCamera(
                                    CameraUpdateFactory.zoomOut()
                                )
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        val mapAccessibilityLabel = stringResource(R.string.cd_map_zoom_out)
                Text(
                            text = "−",
                    modifier = Modifier.clearAndSetSemantics {
                        contentDescription = mapAccessibilityLabel
                    },
                            fontSize = 24.sp,
                            color = PrimaryColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionPointCard(
    point: CollectionPointWithDistance,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = PrimaryColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "♻",
                    fontSize = 24.sp,
                    color = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = point.name,
                    fontSize = 16.sp,
                    color = MapTextDark,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = point.address,
                    fontSize = 12.sp,
                    color = MapTextMuted
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = point.distanceKm?.let {
                        String.format(
                            Locale.US,
                            stringResource(R.string.collection_distance),
                            it
                        )
                    } ?: stringResource(R.string.collection_distance_unavailable),
                    fontSize = 12.sp,
                    color = PrimaryColor
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = point.acceptedDevices.take(2)
                        .joinToString(", ") { it.name }
                        .ifEmpty {
                            stringResource(R.string.collection_devices_unavailable)
                        },
                    fontSize = 12.sp,
                    color = MapTextMuted
                )

                if (point.acceptedDevices.size > 2) {
                    Text(
                        text = stringResource(
                            R.string.collection_more_devices,
                            point.acceptedDevices.size - 2
                        ),                        fontSize = 12.sp,
                        color = MapTextMuted
                    )
                }
            }

            Text(
                text = "›",
                fontSize = 26.sp,
                color = PrimaryColor
            )
        }
    }
}

@Composable
private fun CollectionMapBottomBar(
    onHomeClick: () -> Unit,
    onRewardsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            selected = false,
            onClick = onHomeClick,
            icon = { MapNavIcon("Home", MapTextMuted) },
            label = { Text(stringResource(R.string.collection_map_home)) }        )

        NavigationBarItem(
            selected = true,
            onClick = {},
            icon = { MapNavIcon("Map", PrimaryColor) },
            label = { Text(stringResource(R.string.collection_map_tab)) },            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryColor,
                selectedTextColor = PrimaryColor,
                indicatorColor = MapPurpleLight
            )
        )

        NavigationBarItem(
            selected = false,
            onClick = onRewardsClick,
            icon = { MapNavIcon("Rewards", MapTextMuted) },
            label = { Text(stringResource(R.string.rewards_title)) }        )

        NavigationBarItem(
            selected = false,
            onClick = onProfileClick,
            icon = { MapNavIcon("Profile", MapTextMuted) },
            label = { Text(stringResource(R.string.collection_map_profile)) }        )
    }
}

@Composable
private fun MapNavIcon(
    name: String,
    color: Color
) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(width = 1.7f * u)

        fun line(vararg points: Pair<Int, Int>) {
            val path = Path().apply {
                moveTo(
                    points.first().first * u,
                    points.first().second * u
                )

                for (point in points.drop(1)) {
                    lineTo(
                        point.first * u,
                        point.second * u
                    )
                }
            }

            drawPath(
                path,
                color,
                style = stroke
            )
        }

        fun ring(
            x: Float,
            y: Float,
            radius: Float
        ) {
            drawCircle(
                color,
                radius * u,
                Offset(x * u, y * u),
                style = stroke
            )
        }

        when (name) {

            "Home" -> {
                line(
                    3 to 10,
                    12 to 3,
                    21 to 10
                )

                line(
                    5 to 9,
                    5 to 21,
                    10 to 21,
                    10 to 15,
                    14 to 15,
                    14 to 21,
                    19 to 21,
                    19 to 9
                )
            }

            "Map" -> {
                val path = Path().apply {
                    moveTo(12 * u, 22 * u)

                    cubicTo(
                        9 * u, 18 * u,
                        4 * u, 13 * u,
                        4 * u, 10 * u
                    )

                    cubicTo(
                        4 * u, 0f,
                        20 * u, 0f,
                        20 * u, 10 * u
                    )

                    cubicTo(
                        20 * u, 13 * u,
                        15 * u, 18 * u,
                        12 * u, 22 * u
                    )

                    close()
                }

                drawPath(
                    path,
                    color,
                    style = stroke
                )

                ring(12f, 9f, 3f)
            }

            "Rewards" -> {
                ring(12f, 8f, 5f)

                line(
                    8 to 12,
                    5 to 21,
                    10 to 19,
                    12 to 22,
                    14 to 13
                )

                line(
                    16 to 12,
                    19 to 21,
                    14 to 19
                )
            }

            "Profile" -> {
                ring(12f, 7f, 4f)

                val path = Path().apply {
                    moveTo(4 * u, 21 * u)

                    cubicTo(
                        4 * u, 11 * u,
                        20 * u, 11 * u,
                        20 * u, 21 * u
                    )
                }

                drawPath(
                    path,
                    color,
                    style = stroke
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun CollectionMapPreview() {
    MaterialTheme {
        CollectionMapScreen(
            uiState = CollectionMapUiState(
                isLoading = false,
                collectionPoints = listOf(
                    CollectionPointWithDistance(
                        id = 1,
                        name = "Dammam Recycling Center (Demo)",
                        address = "Dammam, Saudi Arabia",
                        latitude = 26.4207,
                        longitude = 50.0888,
                        distanceKm = null,
                        acceptedDevices = listOf(
                            AcceptedDeviceModel(1, "Smartphone", "smartphone"),
                            AcceptedDeviceModel(2, "Charger", "charger"),
                            AcceptedDeviceModel(3, "Tablet", "tablet"),
                            AcceptedDeviceModel(4, "Laptop", "laptop"),
                            AcceptedDeviceModel(5, "Accessories", "accessories")
                        )
                    ),
                    CollectionPointWithDistance(
                        id = 2,
                        name = "Khobar E-Waste Center (Demo)",
                        address = "Al Khobar, Saudi Arabia",
                        latitude = 26.2172,
                        longitude = 50.1971,
                        distanceKm = null,
                        acceptedDevices = emptyList()
                    ),
                    CollectionPointWithDistance(
                        id = 3,
                        name = "Dhahran Collection Point (Demo)",
                        address = "Dhahran, Saudi Arabia",
                        latitude = 26.2361,
                        longitude = 50.0393,
                        distanceKm = null,
                        acceptedDevices = emptyList()
                    )
                )
            ),
            onSearchQueryChange = {},
            onRetry = {},
            onPointClick = {},

            // Preview callback for back navigation
            onBackClick = {},

            onHomeClick = {},
            onRewardsClick = {},
            onProfileClick = {}
        )
    }
}