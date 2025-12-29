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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mapbox.geojson.Point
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

class MainActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var searchEditText: EditText
    private lateinit var searchRecyclerView: RecyclerView
    private lateinit var searchProgressBar: ProgressBar
    private lateinit var searchAdapter: SearchAdapter

    private var isTrafficEnabled = false
    private var lastKnownLocation: Point? = null
    private var isFollowingUser = true
    private lateinit var searchEngine: SearchEngine
    private var searchJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        mapView = findViewById(R.id.mapView)
        searchEditText = findViewById(R.id.searchEditText)
        searchRecyclerView = findViewById(R.id.searchRecyclerView)
        searchProgressBar = findViewById(R.id.searchProgressBar)

        // Initialize Search Engine
        searchEngine = SearchEngine.createSearchEngineWithBuiltInDataProviders(
            SearchEngineSettings()
        )

        setupSearchRecyclerView()
        setupSearchListener()
        requestLocationPermission()
        setupButtons()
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

        val searchOptions = SearchOptions(
            proximity = lastKnownLocation,
            limit = 10
        )

        searchEngine.search(query, searchOptions, object : SearchSuggestionsCallback {
            override fun onSuggestions(
                suggestions: List<SearchSuggestion>,
                responseInfo: ResponseInfo
            ) {
                runOnUiThread {
                    searchProgressBar.visibility = View.GONE

                    if (suggestions.isNotEmpty()) {
                        Log.i("MapboxSearch", "Found ${suggestions.size} results")
                        searchAdapter.updateSuggestions(suggestions)
                        searchRecyclerView.visibility = View.VISIBLE
                    } else {
                        searchAdapter.updateSuggestions(emptyList())
                        searchRecyclerView.visibility = View.GONE
                    }
                }
            }

            override fun onError(e: Exception) {
                runOnUiThread {
                    Log.e("MapboxSearch", "Search error: $e")
                    searchAdapter.updateSuggestions(emptyList())
                    searchRecyclerView.visibility = View.GONE
                    searchProgressBar.visibility = View.GONE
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

                    // Move camera to selected location
                    val point = Point.fromLngLat(
                        result.coordinate.longitude(),
                        result.coordinate.latitude()
                    )
                    isFollowingUser = false
                    mapView.mapboxMap.setCamera(
                        CameraOptions.Builder()
                            .center(point)
                            .zoom(15.0)
                            .build()
                    )

                    // Add marker
                    addMarkerWithCustomImage(point, result.name)

                    // Hide search results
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
                // Handle multiple results (optional)
                if (results.isNotEmpty()) {
                    onResult(suggestion, results.first(), responseInfo)
                }
            }

            override fun onError(e: Exception) {
                runOnUiThread {
                    Log.e("MapboxSearch", "Selection error: $e")
                    searchProgressBar.visibility = View.GONE
                }
            }

            override fun onSuggestions(
                suggestions: List<SearchSuggestion>,
                responseInfo: ResponseInfo
            ) {
                // This shouldn't be called for select(), but handle it gracefully
                Log.w("MapboxSearch", "Unexpected onSuggestions in select()")
            }
        })
    }

    private fun addMarkerWithCustomImage(point: Point, title: String) {
        mapView.mapboxMap.getStyle { style ->
            try {
                // Create a simple red circle bitmap
                val markerBitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(markerBitmap)
                val paint = Paint().apply {
                    color = Color.RED
                    isAntiAlias = true
                }
                canvas.drawCircle(24f, 24f, 20f, paint)

                // Add the image to style
                style.addImage("custom-pin", markerBitmap)

                // Create annotation
                val annotationApi = mapView.annotations
                val pointAnnotationManager = annotationApi.createPointAnnotationManager()
                pointAnnotationManager.deleteAll()

                val pointAnnotationOptions = PointAnnotationOptions()
                    .withPoint(point)
                    .withIconImage("custom-pin")
                    .withIconSize(1.0)

                pointAnnotationManager.create(pointAnnotationOptions)

                Log.i("MapboxSearch", "Marker with custom image added")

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