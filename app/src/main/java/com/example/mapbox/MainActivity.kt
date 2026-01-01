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
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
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
import com.mapbox.maps.plugin.annotation.generated.PointAnnotation
import com.mapbox.search.QueryType
import com.mapbox.search.common.IsoCountryCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import okhttp3.*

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
    private var categoryMarkers: MutableList<PointAnnotation> = mutableListOf()

    private lateinit var adView: AdView
    private lateinit var adRequest: AdRequest
    private var interstitialAd: InterstitialAd? = null


    // Replace with your Mapbox Access Token
    private val MAPBOX_ACCESS_TOKEN =
        "pk.eyJ1IjoiYXNkZmdoamJodmdjZnhkc3RyeWd1a2hianZjZyIsImEiOiJjbWl6dTIxdzUwMWs5M2RzZnJ4d2QxczZ6In0.IRYHXvqbXFBkmQrEAOuvrg"

    private val httpClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        MobileAds.initialize(this)

        adView = findViewById(R.id.adView)
        adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)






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
       // setupCategoryButtons()
        loadInterstitialAd()

        val mybtn = findViewById<Button>(R.id.mybtn)
        mybtn.setOnClickListener {
            if (interstitialAd != null) {
                interstitialAd?.show(this)
                loadInterstitialAd()


            }

        }


        btnShowRoute.visibility = View.GONE
    }

    fun loadInterstitialAd() {

        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            this,
            "ca-app-pub-3940256099942544/1033173712", // TEST ID
            adRequest,
            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    Log.d("AdMob", "Interstitial Ad Loaded")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    interstitialAd = null
                    Log.e("AdMob", "Failed to load: ${loadAdError.message.toString()}")
                }
            }
        )
    }


//    private fun searchCategory(category: String) {
//        val origin = lastKnownLocation
//
//        if (origin == null) {
//            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show()
//            return
//        }
//
//        searchProgressBar.visibility = View.VISIBLE
//
//        // Better search queries
//        val searchQuery = when (category.lowercase()) {
//            "restaurant", "restaurants" -> "restaurant"
//            "hotel", "hotels" -> "hotel"
//            "pharmacy", "pharmacies" -> "pharmacy"
//            "atm", "atms" -> "atm"
//            "hospital", "hospitals" -> "hospital"
//            "gas station", "petrol pump" -> "petrol pump"
//            "bank", "banks" -> "bank"
//            "cafe", "cafes" -> "cafe"
//            else -> category
//        }
//
//        Log.d(
//            "CategorySearch",
//            "Searching for: $searchQuery near ${origin.latitude()}, ${origin.longitude()}"
//        )
//
//        // ✅ Add country restriction and origin
//        val searchOptions = SearchOptions.Builder()
//            .limit(20)
//            .proximity(origin)
//            .origin(origin)  // Add origin for better proximity
//            .countries(IsoCountryCode.PAKISTAN)  // Restrict to Pakistan
//            .build()
//
//        searchEngine.search(searchQuery, searchOptions, object : SearchSuggestionsCallback {
//            override fun onSuggestions(
//                suggestions: List<SearchSuggestion>,
//                responseInfo: ResponseInfo
//            ) {
//                runOnUiThread {
//                    searchProgressBar.visibility = View.GONE
//
//                    Log.d("CategorySearch", "Received ${suggestions.size} suggestions")
//
//                    if (suggestions.isEmpty()) {
//                        Toast.makeText(
//                            this@MainActivity,
//                            "No $category found nearby",
//                            Toast.LENGTH_SHORT
//                        ).show()
//                        return@runOnUiThread
//                    }
//
//                    // ✅ Filter by distance - only within 5km radius
//                    val nearbyResults = suggestions.filter { suggestion ->
//                        suggestion.coordinate?.let { coord ->
//                            val distance = calculateDistance(
//                                origin.latitude(),
//                                origin.longitude(),
//                                coord.latitude(),
//                                coord.longitude()
//                            )
//                            Log.d("CategorySearch", "${suggestion.name} - Distance: ${distance}km")
//                            distance <= 5.0  // 5km radius
//                        } ?: false
//                    }
//
//                    Log.d("CategorySearch", "Nearby results: ${nearbyResults.size}")
//
//                    if (nearbyResults.isEmpty()) {
//                        Toast.makeText(
//                            this@MainActivity,
//                            "No $category found within 5km",
//                            Toast.LENGTH_SHORT
//                        ).show()
//                        return@runOnUiThread
//                    }
//
//                    // Clear previous category markers
//                    clearCategoryMarkers()
//
//                    // Process each suggestion to get coordinates
//                    var processedCount = 0
//                    val coordinates = mutableListOf<Point>()
//
//                    nearbyResults.forEach { suggestion ->
//                        searchEngine.select(suggestion, object : SearchSelectionCallback {
//                            override fun onResult(
//                                suggestion: SearchSuggestion,
//                                result: SearchResult,
//                                responseInfo: ResponseInfo
//                            ) {
//                                result.coordinate?.let { coord ->
//                                    val point = Point.fromLngLat(
//                                        coord.longitude(),
//                                        coord.latitude()
//                                    )
//                                    coordinates.add(point)
//
//                                    // Add marker for this location
//                                    addCategoryMarker(point, result.name, category)
//                                }
//
//                                processedCount++
//
//                                // When all processed, adjust camera
//                                if (processedCount == nearbyResults.size && coordinates.isNotEmpty()) {
//                                    fitCameraToMarkers(coordinates)
//                                    Toast.makeText(
//                                        this@MainActivity,
//                                        "Found ${coordinates.size} $category nearby",
//                                        Toast.LENGTH_SHORT
//                                    ).show()
//                                }
//                            }
//
//                            override fun onResults(
//                                suggestion: SearchSuggestion,
//                                results: List<SearchResult>,
//                                responseInfo: ResponseInfo
//                            ) {
//                                if (results.isNotEmpty()) {
//                                    onResult(suggestion, results.first(), responseInfo)
//                                } else {
//                                    processedCount++
//                                }
//                            }
//
//                            override fun onError(e: Exception) {
//                                Log.e("CategorySearch", "Error selecting: ${e.message}")
//                                processedCount++
//                            }
//
//                            override fun onSuggestions(
//                                suggestions: List<SearchSuggestion>,
//                                responseInfo: ResponseInfo
//                            ) {
//                            }
//                        })
//                    }
//                }
//            }
//
//            override fun onError(e: Exception) {
//                runOnUiThread {
//                    searchProgressBar.visibility = View.GONE
//                    Log.e("CategorySearch", "Search error", e)
//                    Toast.makeText(
//                        this@MainActivity,
//                        "Error searching $category",
//                        Toast.LENGTH_SHORT
//                    ).show()
//                }
//            }
//        })
//    }
//
//    // ✅ Add distance calculation function
//    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
//        val earthRadius = 6371.0 // Earth radius in kilometers
//
//        val dLat = Math.toRadians(lat2 - lat1)
//        val dLon = Math.toRadians(lon2 - lon1)
//
//        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
//                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
//                Math.sin(dLon / 2) * Math.sin(dLon / 2)
//
//        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
//
//        return earthRadius * c
//    }
//
//    private fun addCategoryMarker(point: Point, name: String, category: String) {
//        mapView.mapboxMap.getStyle { style ->
//            try {
//                // Different colors for different categories
//                val markerColor = when (category.lowercase()) {
//                    "restaurant", "restaurants" -> Color.parseColor("#FF5722") // Orange
//                    "hotel", "hotels" -> Color.parseColor("#2196F3") // Blue
//                    "pharmacy", "pharmacies" -> Color.parseColor("#4CAF50") // Green
//                    "atm", "atms" -> Color.parseColor("#9C27B0") // Purple
//                    "hospital", "hospitals" -> Color.parseColor("#F44336") // Red
//                    "gas station", "petrol pump" -> Color.parseColor("#FF9800") // Dark Orange
//                    "bank", "banks" -> Color.parseColor("#3F51B5") // Indigo
//                    "cafe", "cafes" -> Color.parseColor("#795548") // Brown
//                    else -> Color.RED
//                }
//
//                // Create colored marker bitmap
//                val markerBitmap = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888)
//                val canvas = Canvas(markerBitmap)
//                val paint = Paint().apply {
//                    color = markerColor
//                    isAntiAlias = true
//                }
//                canvas.drawCircle(20f, 20f, 18f, paint)
//
//                // White border
//                paint.color = Color.WHITE
//                paint.style = Paint.Style.STROKE
//                paint.strokeWidth = 3f
//                canvas.drawCircle(20f, 20f, 18f, paint)
//
//                // Create unique image ID
//                val imageId = "marker-${category}-${System.currentTimeMillis()}"
//                style.addImage(imageId, markerBitmap)
//
//                // Create annotation manager if needed
//                if (pointAnnotationManager == null) {
//                    val annotationApi = mapView.annotations
//                    pointAnnotationManager = annotationApi.createPointAnnotationManager()
//                }
//
//                // Add marker
//                val pointAnnotationOptions = PointAnnotationOptions()
//                    .withPoint(point)
//                    .withIconImage(imageId)
//                    .withIconSize(1.0)
//                    .withTextField(name)
//                    .withTextSize(10.0)
//                    .withTextColor(Color.BLACK)
//                    .withTextOffset(listOf(0.0, 2.0))
//
//                val annotation = pointAnnotationManager?.create(pointAnnotationOptions)
//                annotation?.let { categoryMarkers.add(it) }
//
//                Log.i("CategorySearch", "Marker added: $name")
//
//            } catch (e: Exception) {
//                Log.e("CategorySearch", "Error creating marker", e)
//            }
//        }
//    }
//
//    private fun clearCategoryMarkers() {
//        // Clear all category markers but keep single search marker
//        categoryMarkers.forEach { marker ->
//            pointAnnotationManager?.delete(marker)
//        }
//        categoryMarkers.clear()
//    }
//
//    private fun fitCameraToMarkers(coordinates: List<Point>) {
//        if (coordinates.isEmpty()) return
//
//        // Calculate bounds
//        var minLng = coordinates[0].longitude()
//        var maxLng = coordinates[0].longitude()
//        var minLat = coordinates[0].latitude()
//        var maxLat = coordinates[0].latitude()
//
//        coordinates.forEach { point ->
//            minLng = minOf(minLng, point.longitude())
//            maxLng = maxOf(maxLng, point.longitude())
//            minLat = minOf(minLat, point.latitude())
//            maxLat = maxOf(maxLat, point.latitude())
//        }
//
//        val centerLng = (minLng + maxLng) / 2
//        val centerLat = (minLat + maxLat) / 2
//
//        // Calculate appropriate zoom level
//        val latDiff = maxLat - minLat
//        val lngDiff = maxLng - minLng
//        val maxDiff = maxOf(latDiff, lngDiff)
//
//        val zoom = when {
//            maxDiff > 0.5 -> 10.0
//            maxDiff > 0.1 -> 12.0
//            maxDiff > 0.05 -> 13.0
//            maxDiff > 0.01 -> 14.0
//            else -> 15.0
//        }
//
//        mapView.mapboxMap.setCamera(
//            CameraOptions.Builder()
//                .center(Point.fromLngLat(centerLng, centerLat))
//                .zoom(zoom)
//                .build()
//        )
//    }
//
//    // Add category buttons setup
//    private fun setupCategoryButtons() {
//        findViewById<Button>(R.id.btnRestaurants).setOnClickListener {
//            searchCategory("restaurant")
//        }
//
//        findViewById<Button>(R.id.btnHotels).setOnClickListener {
//            searchCategory("hotel")
//        }
//
//        findViewById<Button>(R.id.btnPharmacies).setOnClickListener {
//            searchCategory("pharmacy")
//        }
//
//        findViewById<Button>(R.id.btnATMs).setOnClickListener {
//            searchCategory("atm")
//        }
//
//        findViewById<Button>(R.id.btnHospitals).setOnClickListener {
//            searchCategory("hospital")
//        }
//
//        findViewById<Button>(R.id.btnPetrolPumps).setOnClickListener {
//            searchCategory("gas station")
//        }
//
//        findViewById<Button>(R.id.btnClearMarkers).setOnClickListener {
//            clearCategoryMarkers()
//            Toast.makeText(this, "Markers cleared", Toast.LENGTH_SHORT).show()
//        }
//    }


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
            if (style.styleLayerExists("route-layer")) {
                style.removeStyleLayer("route-layer")
            }
            if (style.styleSourceExists("route-source")) {
                style.removeStyleSource("route-source")
            }
        }

        // Clear only single search marker, not category markers
        pointAnnotationManager?.deleteAll()
        categoryMarkers.clear()

        isRouteVisible = false
        selectedDestination = null
        btnShowRoute.visibility = View.GONE
        btnShowRoute.text = "Show Route"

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