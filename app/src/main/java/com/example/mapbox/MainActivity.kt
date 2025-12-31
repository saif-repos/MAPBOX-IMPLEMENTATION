//package com.example.mapbox
//
//import android.Manifest
//import android.content.pm.PackageManager
//import android.graphics.Bitmap
//import android.graphics.Canvas
//import android.graphics.Color
//import android.graphics.Paint
//import android.os.Bundle
//import android.text.Editable
//import android.text.TextWatcher
//import android.util.Log
//import android.view.View
//import android.widget.Button
//import android.widget.EditText
//import android.widget.ProgressBar
//import android.widget.Toast
//import androidx.appcompat.app.AppCompatActivity
//import androidx.core.app.ActivityCompat
//import androidx.core.content.ContextCompat
//import androidx.lifecycle.lifecycleScope
//import androidx.recyclerview.widget.LinearLayoutManager
//import androidx.recyclerview.widget.RecyclerView
//import com.mapbox.geojson.Point
//import com.mapbox.geojson.LineString
//import com.mapbox.maps.CameraOptions
//import com.mapbox.maps.MapView
//import com.mapbox.maps.Style
//import com.mapbox.maps.extension.style.expressions.dsl.generated.*
//import com.mapbox.maps.extension.style.expressions.generated.*
//import com.mapbox.maps.extension.style.layers.addLayer
//import com.mapbox.maps.extension.style.layers.generated.*
//import com.mapbox.maps.extension.style.layers.properties.generated.*
//import com.mapbox.maps.extension.style.sources.addSource
//import com.mapbox.maps.extension.style.sources.generated.*
//import com.mapbox.maps.plugin.annotation.annotations
//import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions
//import com.mapbox.maps.plugin.annotation.generated.createPointAnnotationManager
//import com.mapbox.maps.plugin.locationcomponent.createDefault2DPuck
//import com.mapbox.maps.plugin.locationcomponent.location
//import com.mapbox.search.*
//import com.mapbox.search.result.SearchResult
//import com.mapbox.search.result.SearchSuggestion
//import kotlinx.coroutines.Job
//import kotlinx.coroutines.delay
//import kotlinx.coroutines.launch
//import com.mapbox.api.directions.v5.DirectionsCriteria
//import com.mapbox.api.directions.v5.MapboxDirections
//import com.mapbox.api.directions.v5.models.DirectionsResponse
//import com.mapbox.api.directions.v5.models.DirectionsRoute
//import retrofit2.Call
//import retrofit2.Callback
//import retrofit2.Response
//
//class MainActivity : AppCompatActivity() {
//
//    private lateinit var mapView: MapView
//    private lateinit var searchEditText: EditText
//    private lateinit var searchRecyclerView: RecyclerView
//    private lateinit var searchProgressBar: ProgressBar
//    private lateinit var searchAdapter: SearchAdapter
//    private lateinit var btnShowRoute: Button
//
//    private var isTrafficEnabled = false
//    private var lastKnownLocation: Point? = null
//    private var selectedDestination: Point? = null
//    private var isFollowingUser = true
//    private lateinit var searchEngine: SearchEngine
//    private var searchJob: Job? = null
//    private var currentRoute: DirectionsRoute? = null
//
//    // Mapbox Access Token - Replace with your token
//    private val MAPBOX_ACCESS_TOKEN =
//        "pk.eyJ1IjoiYXNkZmdoamJodmdjZnhkc3RyeWd1a2hianZjZyIsImEiOiJjbWl6dTIxdzUwMWs5M2RzZnJ4d2QxczZ6In0.IRYHXvqbXFBkmQrEAOuvrg"
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//        setContentView(R.layout.activity_main)
//
//        mapView = findViewById(R.id.mapView)
//        searchEditText = findViewById(R.id.searchEditText)
//        searchRecyclerView = findViewById(R.id.searchRecyclerView)
//        searchProgressBar = findViewById(R.id.searchProgressBar)
//        btnShowRoute = findViewById(R.id.btnShowRoute)
//
//        searchEngine = SearchEngine.createSearchEngineWithBuiltInDataProviders(
//            SearchEngineSettings()
//        )
//
//        setupSearchRecyclerView()
//        setupSearchListener()
//        requestLocationPermission()
//        setupButtons()
//
//        // Initially hide route button
//        btnShowRoute.visibility = View.GONE
//    }
//
//    private fun setupSearchRecyclerView() {
//        searchAdapter = SearchAdapter { suggestion ->
//            onSearchResultSelected(suggestion)
//        }
//        searchRecyclerView.apply {
//            layoutManager = LinearLayoutManager(this@MainActivity)
//            adapter = searchAdapter
//        }
//    }
//
//    private fun setupSearchListener() {
//        searchEditText.addTextChangedListener(object : TextWatcher {
//            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
//            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
//
//            override fun afterTextChanged(s: Editable?) {
//                val query = s?.toString()?.trim() ?: ""
//                searchJob?.cancel()
//
//                if (query.length >= 2) {
//                    searchJob = lifecycleScope.launch {
//                        delay(300)
//                        performSearch(query)
//                    }
//                } else {
//                    searchAdapter.updateSuggestions(emptyList())
//                    searchRecyclerView.visibility = View.GONE
//                }
//            }
//        })
//    }
//
//    private fun performSearch(query: String) {
//        searchProgressBar.visibility = View.VISIBLE
//        Log.d("MapboxSearch", "Searching for: $query")
//
//        val searchOptions = SearchOptions.Builder()
//            .limit(20)
//            .apply {
//                lastKnownLocation?.let { location ->
//                    proximity(location)
//                }
//            }
//            .build()
//
//        searchEngine.search(query, searchOptions, object : SearchSuggestionsCallback {
//            override fun onSuggestions(
//                suggestions: List<SearchSuggestion>,
//                responseInfo: ResponseInfo
//            ) {
//                runOnUiThread {
//                    searchProgressBar.visibility = View.GONE
//                    Log.d("MapboxSearch", "Received ${suggestions.size} suggestions")
//
//                    val filteredSuggestions = suggestions.sortedByDescending { suggestion ->
//                        val addressStr = suggestion.address?.toString() ?: ""
//                        val descriptionStr = suggestion.descriptionText ?: ""
//
//                        when {
//                            addressStr.contains("Pakistan", ignoreCase = true) -> 3
//                            descriptionStr.contains("Pakistan", ignoreCase = true) -> 2
//                            else -> 1
//                        }
//                    }
//
//                    if (filteredSuggestions.isNotEmpty()) {
//                        searchAdapter.updateSuggestions(filteredSuggestions)
//                        searchRecyclerView.visibility = View.VISIBLE
//                    } else {
//                        searchAdapter.updateSuggestions(emptyList())
//                        searchRecyclerView.visibility = View.GONE
//                        Toast.makeText(
//                            this@MainActivity,
//                            "No results found for \"$query\"",
//                            Toast.LENGTH_SHORT
//                        ).show()
//                    }
//                }
//            }
//
//            override fun onError(e: Exception) {
//                runOnUiThread {
//                    searchProgressBar.visibility = View.GONE
//                    Log.e("MapboxSearch", "Search error", e)
//                    Toast.makeText(
//                        this@MainActivity,
//                        "Search error: ${e.message}",
//                        Toast.LENGTH_SHORT
//                    ).show()
//                }
//            }
//        })
//    }
//
//    private fun onSearchResultSelected(suggestion: SearchSuggestion) {
//        searchProgressBar.visibility = View.VISIBLE
//
//        searchEngine.select(suggestion, object : SearchSelectionCallback {
//            override fun onResult(
//                suggestion: SearchSuggestion,
//                result: SearchResult,
//                responseInfo: ResponseInfo
//            ) {
//                runOnUiThread {
//                    searchProgressBar.visibility = View.GONE
//                    Log.i("MapboxSearch", "Selected: ${result.name}")
//
//                    result.coordinate?.let { coordinate ->
//                        val point = Point.fromLngLat(
//                            coordinate.longitude(),
//                            coordinate.latitude()
//                        )
//
//                        // Save destination
//                        selectedDestination = point
//
//                        isFollowingUser = false
//                        mapView.mapboxMap.setCamera(
//                            CameraOptions.Builder()
//                                .center(point)
//                                .zoom(16.0)
//                                .build()
//                        )
//
//                        addMarkerWithCustomImage(point, result.name)
//
//                        // Show route button if we have current location
//                        if (lastKnownLocation != null) {
//                            btnShowRoute.visibility = View.VISIBLE
//                        }
//                    }
//
//                    searchRecyclerView.visibility = View.GONE
//                    searchEditText.setText("")
//                    searchEditText.clearFocus()
//                }
//            }
//
//            override fun onResults(
//                suggestion: SearchSuggestion,
//                results: List<SearchResult>,
//                responseInfo: ResponseInfo
//            ) {
//                if (results.isNotEmpty()) {
//                    onResult(suggestion, results.first(), responseInfo)
//                }
//            }
//
//            override fun onError(e: Exception) {
//                runOnUiThread {
//                    Log.e("MapboxSearch", "Selection error: $e")
//                    searchProgressBar.visibility = View.GONE
//                    Toast.makeText(
//                        this@MainActivity,
//                        "Error selecting location",
//                        Toast.LENGTH_SHORT
//                    ).show()
//                }
//            }
//
//            override fun onSuggestions(
//                suggestions: List<SearchSuggestion>,
//                responseInfo: ResponseInfo
//            ) {
//                Log.w("MapboxSearch", "Unexpected onSuggestions in select()")
//            }
//        })
//    }
//
//    private fun fetchRoute() {
//        val origin = lastKnownLocation
//        val destination = selectedDestination
//
//        if (origin == null || destination == null) {
//            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show()
//            return
//        }
//
//        searchProgressBar.visibility = View.VISIBLE
//
//        val client = MapboxDirections.builder()
//            .accessToken(MAPBOX_ACCESS_TOKEN)
//            .origin(Point.fromLngLat(origin.longitude(), origin.latitude()))
//            .destination(Point.fromLngLat(destination.longitude(), destination.latitude()))
//            .overview(DirectionsCriteria.OVERVIEW_FULL)
//            .profile(DirectionsCriteria.PROFILE_DRIVING_TRAFFIC)
//            .build()
//
//        client.enqueueCall(object : Callback<DirectionsResponse> {
//            override fun onResponse(
//                call: Call<DirectionsResponse>,
//                response: Response<DirectionsResponse>
//            ) {
//                runOnUiThread {
//                    searchProgressBar.visibility = View.GONE
//
//                    if (response.body() == null) {
//                        Log.e("MapboxRoute", "No routes found")
//                        Toast.makeText(
//                            this@MainActivity,
//                            "No routes found",
//                            Toast.LENGTH_SHORT
//                        ).show()
//                        return@runOnUiThread
//                    }
//
//                    val routes = response.body()?.routes()
//                    if (routes.isNullOrEmpty()) {
//                        Log.e("MapboxRoute", "No routes found")
//                        Toast.makeText(
//                            this@MainActivity,
//                            "No routes found",
//                            Toast.LENGTH_SHORT
//                        ).show()
//                        return@runOnUiThread
//                    }
//
//                    currentRoute = routes[0]
//                    drawRoute(currentRoute!!)
//
//                    // Show distance and duration
//                    val distance = currentRoute!!.distance() / 1000 // Convert to km
//                    val duration = currentRoute!!.duration() / 60 // Convert to minutes
//
//                    Toast.makeText(
//                        this@MainActivity,
//                        String.format("Distance: %.1f km, Duration: %.0f min", distance, duration),
//                        Toast.LENGTH_LONG
//                    ).show()
//                }
//            }
//
//            override fun onFailure(call: Call<DirectionsResponse>, t: Throwable) {
//                runOnUiThread {
//                    searchProgressBar.visibility = View.GONE
//                    Log.e("MapboxRoute", "Error fetching route", t)
//                    Toast.makeText(
//                        this@MainActivity,
//                        "Error fetching route: ${t.message}",
//                        Toast.LENGTH_SHORT
//                    ).show()
//                }
//            }
//        })
//    }
//
//    private fun drawRoute(route: DirectionsRoute) {
//        mapView.mapboxMap.getStyle { style ->
//            // Remove existing route if any
//            if (style.styleLayerExists("route-layer")) {
//                style.removeStyleLayer("route-layer")
//            }
//            if (style.styleSourceExists("route-source")) {
//                style.removeStyleSource("route-source")
//            }
//
//            // Get route geometry
//            val geometry = route.geometry()
//            if (geometry != null) {
//                val lineString = LineString.fromPolyline(geometry, 6)
//
//                // Add source
//                style.addSource(
//                    geoJsonSource("route-source") {
//                        geometry(lineString)
//                    }
//                )
//
//                // Add layer
//                style.addLayer(
//                    lineLayer("route-layer", "route-source") {
//                        lineColor(Color.parseColor("#3887BE"))
//                        lineWidth(5.0)
//                        lineCap(LineCap.ROUND)
//                        lineJoin(LineJoin.ROUND)
//                    }
//                )
//
//                // Fit camera to show entire route
//                val coordinates = lineString.coordinates()
//                if (coordinates.size >= 2) {
//                    val bounds = coordinates.fold(
//                        Pair(
//                            Pair(coordinates[0].longitude(), coordinates[0].latitude()),
//                            Pair(coordinates[0].longitude(), coordinates[0].latitude())
//                        )
//                    ) { acc, point ->
//                        Pair(
//                            Pair(
//                                minOf(acc.first.first, point.longitude()),
//                                minOf(acc.first.second, point.latitude())
//                            ),
//                            Pair(
//                                maxOf(acc.second.first, point.longitude()),
//                                maxOf(acc.second.second, point.latitude())
//                            )
//                        )
//                    }
//
//                    val center = Point.fromLngLat(
//                        (bounds.first.first + bounds.second.first) / 2,
//                        (bounds.first.second + bounds.second.second) / 2
//                    )
//
//                    mapView.mapboxMap.setCamera(
//                        CameraOptions.Builder()
//                            .center(center)
//                            .zoom(12.0)
//                            .build()
//                    )
//                }
//
//                Log.i("MapboxRoute", "Route drawn successfully")
//            }
//        }
//    }
//
//    private fun clearRoute() {
//        mapView.mapboxMap.getStyle { style ->
//            if (style.styleLayerExists("route-layer")) {
//                style.removeStyleLayer("route-layer")
//            }
//            if (style.styleSourceExists("route-source")) {
//                style.removeStyleSource("route-source")
//            }
//        }
//        currentRoute = null
//        selectedDestination = null
//        btnShowRoute.visibility = View.GONE
//    }
//
//    private fun addMarkerWithCustomImage(point: Point, title: String) {
//        mapView.mapboxMap.getStyle { style ->
//            try {
//                val markerBitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
//                val canvas = Canvas(markerBitmap)
//                val paint = Paint().apply {
//                    color = Color.RED
//                    isAntiAlias = true
//                }
//                canvas.drawCircle(24f, 24f, 20f, paint)
//
//                style.addImage("custom-pin", markerBitmap)
//
//                val annotationApi = mapView.annotations
//                val pointAnnotationManager = annotationApi.createPointAnnotationManager()
//                pointAnnotationManager.deleteAll()
//
//                val pointAnnotationOptions = PointAnnotationOptions()
//                    .withPoint(point)
//                    .withIconImage("custom-pin")
//                    .withIconSize(1.0)
//
//                pointAnnotationManager.create(pointAnnotationOptions)
//
//                Log.i("MapboxSearch", "Marker added for: $title")
//
//            } catch (e: Exception) {
//                Log.e("MapboxSearch", "Error creating custom marker", e)
//            }
//        }
//    }
//
//    private fun setupButtons() {
//        findViewById<Button>(R.id.btnStreet).setOnClickListener {
//            mapView.mapboxMap.loadStyle(Style.MAPBOX_STREETS) {
//                enableLocation()
//            }
//        }
//
//        findViewById<Button>(R.id.btnSatellite).setOnClickListener {
//            mapView.mapboxMap.loadStyle(Style.SATELLITE_STREETS) {
//                enableLocation()
//            }
//        }
//
//        findViewById<Button>(R.id.btnTerrain).setOnClickListener {
//            mapView.mapboxMap.loadStyle(Style.OUTDOORS) {
//                enableLocation()
//            }
//        }
//
//        findViewById<Button>(R.id.btnTraffic).setOnClickListener {
//            isTrafficEnabled = !isTrafficEnabled
//            mapView.mapboxMap.loadStyle(Style.MAPBOX_STREETS) {
//                enableLocation()
//                if (isTrafficEnabled) addTrafficLayer()
//            }
//        }
//
//        findViewById<View>(R.id.btnMyLocation).setOnClickListener {
//            lastKnownLocation?.let { point ->
//                isFollowingUser = true
//                mapView.mapboxMap.setCamera(
//                    CameraOptions.Builder()
//                        .center(point)
//                        .zoom(16.0)
//                        .bearing(0.0)
//                        .build()
//                )
//            } ?: run {
//                Toast.makeText(
//                    this,
//                    "Location not available yet",
//                    Toast.LENGTH_SHORT
//                ).show()
//            }
//        }
//
//        // Route button
//        btnShowRoute.setOnClickListener {
//            if (currentRoute == null) {
//                fetchRoute()
//            } else {
//                clearRoute()
//                btnShowRoute.text = "Show Route"
//            }
//        }
//    }
//
//    private fun requestLocationPermission() {
//        if (ContextCompat.checkSelfPermission(
//                this,
//                Manifest.permission.ACCESS_FINE_LOCATION
//            ) == PackageManager.PERMISSION_GRANTED
//        ) {
//            setupMap()
//        } else {
//            ActivityCompat.requestPermissions(
//                this,
//                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
//                1001
//            )
//        }
//    }
//
//    private fun setupMap() {
//        mapView.mapboxMap.loadStyle(Style.MAPBOX_STREETS) {
//            enableLocation()
//        }
//    }
//
//    private fun enableLocation() {
//        mapView.location.apply {
//            enabled = true
//            locationPuck = createDefault2DPuck(withBearing = true)
//        }
//
//        mapView.location.addOnIndicatorPositionChangedListener { point ->
//            lastKnownLocation = point
//
//            if (isFollowingUser) {
//                mapView.mapboxMap.setCamera(
//                    CameraOptions.Builder()
//                        .center(point)
//                        .zoom(15.0)
//                        .build()
//                )
//            }
//        }
//
//        mapView.mapboxMap.addOnCameraChangeListener {
//            isFollowingUser = false
//        }
//    }
//
//    private fun addTrafficLayer() {
//        mapView.mapboxMap.getStyle { style ->
//            if (!style.styleSourceExists("mapbox-traffic")) {
//                style.addSource(
//                    vectorSource("mapbox-traffic") {
//                        url("mapbox://mapbox.mapbox-traffic-v1")
//                    }
//                )
//
//                style.addLayer(
//                    lineLayer("traffic-layer", "mapbox-traffic") {
//                        sourceLayer("traffic")
//                        lineWidth(4.0)
//                        lineColor(
//                            match {
//                                get { literal("congestion") }
//                                stop { literal("low"); color(Color.parseColor("#28a745")) }
//                                stop { literal("moderate"); color(Color.parseColor("#ffc107")) }
//                                stop { literal("heavy"); color(Color.parseColor("#fd7e14")) }
//                                stop { literal("severe"); color(Color.parseColor("#dc3545")) }
//                                color(Color.parseColor("#888888"))
//                            }
//                        )
//                        visibility(Visibility.VISIBLE)
//                    }
//                )
//            }
//        }
//    }
//
//    override fun onRequestPermissionsResult(
//        requestCode: Int,
//        permissions: Array<out String>,
//        grantResults: IntArray
//    ) {
//        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
//        if (requestCode == 1001 &&
//            grantResults.isNotEmpty() &&
//            grantResults[0] == PackageManager.PERMISSION_GRANTED
//        ) {
//            setupMap()
//        }
//    }
//}


package com.example.mapbox

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mapbox.geojson.Point
import com.mapbox.geojson.LineString
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.extension.style.expressions.dsl.generated.*
import com.mapbox.maps.extension.style.expressions.generated.*
import com.mapbox.maps.extension.style.layers.addLayer
import com.mapbox.maps.extension.style.layers.generated.*
import com.mapbox.maps.extension.style.layers.properties.generated.*
import com.mapbox.maps.extension.style.sources.addSource
import com.mapbox.maps.extension.style.sources.generated.*
import com.mapbox.maps.plugin.annotation.annotations
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationManager
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions
import com.mapbox.maps.plugin.annotation.generated.createPointAnnotationManager
import com.mapbox.maps.plugin.locationcomponent.createDefault2DPuck
import com.mapbox.maps.plugin.locationcomponent.location
import com.mapbox.search.*
import com.mapbox.search.result.SearchResult
import com.mapbox.search.result.SearchSuggestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var searchEditText: EditText
    private lateinit var searchRecyclerView: RecyclerView
    private lateinit var searchProgressBar: ProgressBar
    private lateinit var searchAdapter: SearchAdapter
    private lateinit var btnShowRoute: Button
    private var pointAnnotationManager: PointAnnotationManager? = null
    private var isTrafficEnabled = false
    private var lastKnownLocation: Point? = null
    private var selectedDestination: Point? = null
    private var isFollowingUser = true
    private lateinit var searchEngine: SearchEngine
    private var searchJob: Job? = null
    private var isRouteVisible = false

    // Replace with your Mapbox Access Token
    private val MAPBOX_ACCESS_TOKEN =
        "pk.eyJ1IjoiYXNkZmdoamJodmdjZnhkc3RyeWd1a2hianZjZyIsImEiOiJjbWl6dTIxdzUwMWs5M2RzZnJ4d2QxczZ6In0.IRYHXvqbXFBkmQrEAOuvrg"

    private val httpClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        mapView = findViewById(R.id.mapView)
        searchEditText = findViewById(R.id.searchEditText)
        searchRecyclerView = findViewById(R.id.searchRecyclerView)
        searchProgressBar = findViewById(R.id.searchProgressBar)
        btnShowRoute = findViewById(R.id.btnShowRoute)

        searchEngine = SearchEngine.createSearchEngineWithBuiltInDataProviders(
            SearchEngineSettings()
        )

        setupSearchRecyclerView()
        setupSearchListener()
        requestLocationPermission()
        setupButtons()

        btnShowRoute.visibility = View.GONE
    }

    private fun setupSearchRecyclerView() {
        searchAdapter = SearchAdapter { suggestion ->
            onSearchResultSelected(suggestion)
        }
        searchRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = searchAdapter
        }
    }

    private fun setupSearchListener() {
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                searchJob?.cancel()

                if (query.length >= 2) {
                    searchJob = lifecycleScope.launch {
                        delay(300)
                        performSearch(query)
                    }
                } else {
                    searchAdapter.updateSuggestions(emptyList())
                    searchRecyclerView.visibility = View.GONE
                }
            }
        })
    }

    private fun performSearch(query: String) {
        searchProgressBar.visibility = View.VISIBLE
        Log.d("MapboxSearch", "Searching for: $query")

        val searchOptions = SearchOptions.Builder()
            .limit(20)
            .apply {
                lastKnownLocation?.let { location ->
                    proximity(location)
                }
            }
            .build()

        searchEngine.search(query, searchOptions, object : SearchSuggestionsCallback {
            override fun onSuggestions(
                suggestions: List<SearchSuggestion>,
                responseInfo: ResponseInfo
            ) {
                runOnUiThread {
                    searchProgressBar.visibility = View.GONE
                    Log.d("MapboxSearch", "Received ${suggestions.size} suggestions")

                    val filteredSuggestions = suggestions.sortedByDescending { suggestion ->
                        val addressStr = suggestion.address?.toString() ?: ""
                        val descriptionStr = suggestion.descriptionText ?: ""

                        when {
                            addressStr.contains("Pakistan", ignoreCase = true) -> 3
                            descriptionStr.contains("Pakistan", ignoreCase = true) -> 2
                            else -> 1
                        }
                    }

                    if (filteredSuggestions.isNotEmpty()) {
                        searchAdapter.updateSuggestions(filteredSuggestions)
                        searchRecyclerView.visibility = View.VISIBLE
                    } else {
                        searchAdapter.updateSuggestions(emptyList())
                        searchRecyclerView.visibility = View.GONE
                        Toast.makeText(
                            this@MainActivity,
                            "No results found for \"$query\"",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            override fun onError(e: Exception) {
                runOnUiThread {
                    searchProgressBar.visibility = View.GONE
                    Log.e("MapboxSearch", "Search error", e)
                    Toast.makeText(
                        this@MainActivity,
                        "Search error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })
    }

    private fun onSearchResultSelected(suggestion: SearchSuggestion) {
        searchProgressBar.visibility = View.VISIBLE

        searchEngine.select(suggestion, object : SearchSelectionCallback {
            override fun onResult(
                suggestion: SearchSuggestion,
                result: SearchResult,
                responseInfo: ResponseInfo
            ) {
                runOnUiThread {
                    searchProgressBar.visibility = View.GONE
                    Log.i("MapboxSearch", "Selected: ${result.name}")

                    result.coordinate?.let { coordinate ->
                        val point = Point.fromLngLat(
                            coordinate.longitude(),
                            coordinate.latitude()
                        )

                        selectedDestination = point

                        isFollowingUser = false
                        mapView.mapboxMap.setCamera(
                            CameraOptions.Builder()
                                .center(point)
                                .zoom(16.0)
                                .build()
                        )

                        addMarkerWithCustomImage(point, result.name)

                        if (lastKnownLocation != null) {
                            btnShowRoute.visibility = View.VISIBLE
                            btnShowRoute.text = "Show Route"
                        }
                    }

                    searchRecyclerView.visibility = View.GONE
                    searchEditText.setText("")
                    searchEditText.clearFocus()
                }
            }

            override fun onResults(
                suggestion: SearchSuggestion,
                results: List<SearchResult>,
                responseInfo: ResponseInfo
            ) {
                if (results.isNotEmpty()) {
                    onResult(suggestion, results.first(), responseInfo)
                }
            }

            override fun onError(e: Exception) {
                runOnUiThread {
                    Log.e("MapboxSearch", "Selection error: $e")
                    searchProgressBar.visibility = View.GONE
                    Toast.makeText(
                        this@MainActivity,
                        "Error selecting location",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onSuggestions(
                suggestions: List<SearchSuggestion>,
                responseInfo: ResponseInfo
            ) {
                Log.w("MapboxSearch", "Unexpected onSuggestions in select()")
            }
        })
    }

    private fun fetchRoute() {
        val origin = lastKnownLocation
        val destination = selectedDestination

        if (origin == null || destination == null) {
            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show()
            return
        }

        searchProgressBar.visibility = View.VISIBLE

        // Mapbox Directions API URL
        val url = "https://api.mapbox.com/directions/v5/mapbox/driving-traffic/" +
                "${origin.longitude()},${origin.latitude()};" +
                "${destination.longitude()},${destination.latitude()}" +
                "?geometries=polyline6&overview=full&access_token=$MAPBOX_ACCESS_TOKEN"

        val request = Request.Builder()
            .url(url)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    searchProgressBar.visibility = View.GONE
                    Log.e("MapboxRoute", "Error fetching route", e)
                    Toast.makeText(
                        this@MainActivity,
                        "Error fetching route: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.body?.string()?.let { responseBody ->
                    try {
                        val json = JSONObject(responseBody)
                        val routes = json.getJSONArray("routes")

                        if (routes.length() > 0) {
                            val route = routes.getJSONObject(0)
                            val geometry = route.getString("geometry")
                            val distance = route.getDouble("distance") / 1000 // km
                            val duration = route.getDouble("duration") / 60 // minutes

                            runOnUiThread {
                                searchProgressBar.visibility = View.GONE
                                drawRoute(geometry)
                                isRouteVisible = true
                                btnShowRoute.text = "Clear Route"

                                Toast.makeText(
                                    this@MainActivity,
                                    String.format(
                                        "Distance: %.1f km\nDuration: %.0f min",
                                        distance,
                                        duration
                                    ),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        } else {
                            runOnUiThread {
                                searchProgressBar.visibility = View.GONE
                                Toast.makeText(
                                    this@MainActivity,
                                    "No route found",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            searchProgressBar.visibility = View.GONE
                            Log.e("MapboxRoute", "Error parsing route", e)
                            Toast.makeText(
                                this@MainActivity,
                                "Error parsing route",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        })
    }

    private fun drawRoute(encodedPolyline: String) {
        mapView.mapboxMap.getStyle { style ->
            // Remove existing route
            if (style.styleLayerExists("route-layer")) {
                style.removeStyleLayer("route-layer")
            }
            if (style.styleSourceExists("route-source")) {
                style.removeStyleSource("route-source")
            }

            // Decode polyline
            val lineString = LineString.fromPolyline(encodedPolyline, 6)

            // Add source
            style.addSource(
                geoJsonSource("route-source") {
                    geometry(lineString)
                }
            )

            // Add layer
            style.addLayer(
                lineLayer("route-layer", "route-source") {
                    lineColor(Color.parseColor("#3887BE"))
                    lineWidth(5.0)
                    lineCap(LineCap.ROUND)
                    lineJoin(LineJoin.ROUND)
                }
            )

            // Fit camera to route
            val coordinates = lineString.coordinates()
            if (coordinates.size >= 2) {
                val bounds = coordinates.fold(
                    Pair(
                        Pair(coordinates[0].longitude(), coordinates[0].latitude()),
                        Pair(coordinates[0].longitude(), coordinates[0].latitude())
                    )
                ) { acc, point ->
                    Pair(
                        Pair(
                            minOf(acc.first.first, point.longitude()),
                            minOf(acc.first.second, point.latitude())
                        ),
                        Pair(
                            maxOf(acc.second.first, point.longitude()),
                            maxOf(acc.second.second, point.latitude())
                        )
                    )
                }

                val center = Point.fromLngLat(
                    (bounds.first.first + bounds.second.first) / 2,
                    (bounds.first.second + bounds.second.second) / 2
                )

                mapView.mapboxMap.setCamera(
                    CameraOptions.Builder()
                        .center(center)
                        .zoom(12.0)
                        .build()
                )
            }

            Log.i("MapboxRoute", "Route drawn successfully")
        }
    }

    private fun clearRoute() {
        mapView.mapboxMap.getStyle { style ->
            // Remove route layer and source
            if (style.styleLayerExists("route-layer")) {
                style.removeStyleLayer("route-layer")
            }
            if (style.styleSourceExists("route-source")) {
                style.removeStyleSource("route-source")
            }
        }

        // ✅ Clear markers using the same manager
        pointAnnotationManager?.deleteAll()

        // Reset state
        isRouteVisible = false
        selectedDestination = null
        btnShowRoute.visibility = View.GONE
        btnShowRoute.text = "Show Route"

        // Optional: Return to current location
        lastKnownLocation?.let { point ->
            isFollowingUser = true
            mapView.mapboxMap.setCamera(
                CameraOptions.Builder()
                    .center(point)
                    .zoom(15.0)
                    .build()
            )
        }
    }

    private fun addMarkerWithCustomImage(point: Point, title: String) {
        mapView.mapboxMap.getStyle { style ->
            try {
                // Create bitmap
                val markerBitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(markerBitmap)
                val paint = Paint().apply {
                    color = Color.RED
                    isAntiAlias = true
                }
                canvas.drawCircle(24f, 24f, 20f, paint)

                // Add image to style
                style.addImage("custom-pin", markerBitmap)

                // ✅ Use or create manager
                if (pointAnnotationManager == null) {
                    val annotationApi = mapView.annotations
                    pointAnnotationManager = annotationApi.createPointAnnotationManager()
                }

                // Clear previous markers
                pointAnnotationManager?.deleteAll()

                // Add new marker
                val pointAnnotationOptions = PointAnnotationOptions()
                    .withPoint(point)
                    .withIconImage("custom-pin")
                    .withIconSize(1.0)

                pointAnnotationManager?.create(pointAnnotationOptions)

                Log.i("MapboxSearch", "Marker added for: $title")

            } catch (e: Exception) {
                Log.e("MapboxSearch", "Error creating custom marker", e)
            }
        }
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnStreet).setOnClickListener {
            mapView.mapboxMap.loadStyle(Style.MAPBOX_STREETS) {
                enableLocation()
            }
        }

        findViewById<Button>(R.id.btnSatellite).setOnClickListener {
            mapView.mapboxMap.loadStyle(Style.SATELLITE_STREETS) {
                enableLocation()
            }
        }

        findViewById<Button>(R.id.btnTerrain).setOnClickListener {
            mapView.mapboxMap.loadStyle(Style.OUTDOORS) {
                enableLocation()
            }
        }

        findViewById<Button>(R.id.btnTraffic).setOnClickListener {
            isTrafficEnabled = !isTrafficEnabled
            mapView.mapboxMap.loadStyle(Style.MAPBOX_STREETS) {
                enableLocation()
                if (isTrafficEnabled) addTrafficLayer()
            }
        }

        findViewById<View>(R.id.btnMyLocation).setOnClickListener {
            lastKnownLocation?.let { point ->
                isFollowingUser = true
                mapView.mapboxMap.setCamera(
                    CameraOptions.Builder()
                        .center(point)
                        .zoom(16.0)
                        .bearing(0.0)
                        .build()
                )
            } ?: run {
                Toast.makeText(
                    this,
                    "Location not available yet",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        btnShowRoute.setOnClickListener {
            if (isRouteVisible) {
                clearRoute()
            } else {
                fetchRoute()
            }
        }
    }

    private fun requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            setupMap()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                1001
            )
        }
    }

    private fun setupMap() {
        mapView.mapboxMap.loadStyle(Style.MAPBOX_STREETS) {
            enableLocation()
        }
    }

    private fun enableLocation() {
        mapView.location.apply {
            enabled = true
            locationPuck = createDefault2DPuck(withBearing = true)
        }

        mapView.location.addOnIndicatorPositionChangedListener { point ->
            lastKnownLocation = point

            if (isFollowingUser) {
                mapView.mapboxMap.setCamera(
                    CameraOptions.Builder()
                        .center(point)
                        .zoom(15.0)
                        .build()
                )
            }
        }

        mapView.mapboxMap.addOnCameraChangeListener {
            isFollowingUser = false
        }
    }

    private fun addTrafficLayer() {
        mapView.mapboxMap.getStyle { style ->
            if (!style.styleSourceExists("mapbox-traffic")) {
                style.addSource(
                    vectorSource("mapbox-traffic") {
                        url("mapbox://mapbox.mapbox-traffic-v1")
                    }
                )

                style.addLayer(
                    lineLayer("traffic-layer", "mapbox-traffic") {
                        sourceLayer("traffic")
                        lineWidth(4.0)
                        lineColor(
                            match {
                                get { literal("congestion") }
                                stop { literal("low"); color(Color.parseColor("#28a745")) }
                                stop { literal("moderate"); color(Color.parseColor("#ffc107")) }
                                stop { literal("heavy"); color(Color.parseColor("#fd7e14")) }
                                stop { literal("severe"); color(Color.parseColor("#dc3545")) }
                                color(Color.parseColor("#888888"))
                            }
                        )
                        visibility(Visibility.VISIBLE)
                    }
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            setupMap()
        }
    }
}