package com.example.varfnik.ui.logist

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.data.RouteCreate
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.mapview.MapView
import com.yandex.runtime.image.ImageProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import org.json.JSONObject
import kotlin.math.*

class LogistActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var etStartPoint: EditText
    private lateinit var etEndPoint: EditText
    private lateinit var etCargoWeight: EditText
    private lateinit var etRewardAmount: EditText
    private lateinit var btnCalculateRoute: Button
    private lateinit var llRouteInfo: LinearLayout
    private lateinit var tvDistance: TextView
    private lateinit var tvDuration: TextView
    private lateinit var tvCargo: TextView
    private lateinit var tvReward: TextView
    private lateinit var tvExpense: TextView
    private lateinit var tvProfit: TextView
    private lateinit var spinnerDrivers: Spinner
    private lateinit var btnAssignDriver: Button
    private lateinit var recyclerViewRoutes: RecyclerView
    private lateinit var btnFullscreen: ImageButton
    private lateinit var scrollView: ScrollView

    private var startPoint: Point? = null
    private var endPoint: Point? = null
    private var currentDistanceKm: Double = 0.0
    private var currentDurationMinutes: Int = 0
    private var currentCargoWeight: Double = 0.0
    private var currentRewardAmount: Double = 0.0
    private var mapObjects: MapObjectCollection? = null

    private val userId by lazy { intent.getIntExtra("user_id", 0) }
    private val userName by lazy { intent.getStringExtra("user_name") ?: "Логист" }

    private var driversList = mutableListOf<DriverInfo>()
    private var selectedDriverId: Int? = null
    private var isFullscreen = false
    private var originalMapLayoutParams: ViewGroup.LayoutParams? = null
    private var originalMapParent: ViewGroup? = null

    data class DriverInfo(
        val idDriver: Int,
        val fullName: String,
        val vehicleModel: String,
        val vehicleNumber: String,
        val vehicleCapacity: Double
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Инициализация MapKit
        MapKitFactory.setApiKey("e1802cd6-331f-4e1b-b434-41da6052a742")
        MapKitFactory.initialize(this)

        setContentView(R.layout.activity_logist)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Логист: $userName"

        initViews()
        setupMap()
        loadDrivers()
        loadCreatedRoutes()

        btnCalculateRoute.setOnClickListener { calculateRoute() }
        btnAssignDriver.setOnClickListener { assignDriverToRoute() }
        btnFullscreen.setOnClickListener { toggleFullscreen() }
    }

    private fun initViews() {
        mapView = findViewById(R.id.mapView)
        etStartPoint = findViewById(R.id.etStartPoint)
        etEndPoint = findViewById(R.id.etEndPoint)
        etCargoWeight = findViewById(R.id.etCargoWeight)
        etRewardAmount = findViewById(R.id.etRewardAmount)
        btnCalculateRoute = findViewById(R.id.btnCalculateRoute)
        llRouteInfo = findViewById(R.id.llRouteInfo)
        tvDistance = findViewById(R.id.tvDistance)
        tvDuration = findViewById(R.id.tvDuration)
        tvCargo = findViewById(R.id.tvCargo)
        tvReward = findViewById(R.id.tvReward)
        tvExpense = findViewById(R.id.tvExpense)
        tvProfit = findViewById(R.id.tvProfit)
        spinnerDrivers = findViewById(R.id.spinnerDrivers)
        btnAssignDriver = findViewById(R.id.btnAssignDriver)
        recyclerViewRoutes = findViewById(R.id.recyclerViewRoutes)
        btnFullscreen = findViewById(R.id.btnFullscreen)
        scrollView = findViewById(R.id.scrollView)

        recyclerViewRoutes.layoutManager = LinearLayoutManager(this)
    }

    private fun setupMap() {
        mapView.map.move(
            CameraPosition(
                Point(55.751244, 37.618423),
                11.0f,
                0.0f,
                0.0f
            )
        )
        mapObjects = mapView.map.mapObjects.addCollection()
    }

    private fun calculateRoute() {
        val startAddress = etStartPoint.text.toString().trim()
        val endAddress = etEndPoint.text.toString().trim()
        val cargoWeight = etCargoWeight.text.toString().toDoubleOrNull()
        val rewardAmount = etRewardAmount.text.toString().toDoubleOrNull()

        if (startAddress.isEmpty()) {
            Toast.makeText(this, "Введите точку отправления", Toast.LENGTH_SHORT).show()
            return
        }
        if (endAddress.isEmpty()) {
            Toast.makeText(this, "Введите точку назначения", Toast.LENGTH_SHORT).show()
            return
        }
        if (cargoWeight == null || cargoWeight <= 0.0) {
            Toast.makeText(this, "Введите корректный тоннаж", Toast.LENGTH_SHORT).show()
            return
        }
        if (rewardAmount == null || rewardAmount <= 0.0) {
            Toast.makeText(this, "Введите сумму вознаграждения", Toast.LENGTH_SHORT).show()
            return
        }

        currentCargoWeight = cargoWeight
        currentRewardAmount = rewardAmount
        mapObjects?.clear()

        // Геокодирование через HTTP API
        geocodeAddress(startAddress, true)
        geocodeAddress(endAddress, false)
    }

    private fun geocodeAddress(address: String, isStart: Boolean) {
        lifecycleScope.launch {
            try {
                val encodedAddress = java.net.URLEncoder.encode(address, "UTF-8")
                val url = "https://geocode-maps.yandex.ru/1.x/?apikey=e1802cd6-331f-4e1b-b434-41da6052a742&geocode=$encodedAddress&format=json&results=1"

                val result = withContext(Dispatchers.IO) {
                    URL(url).readText()
                }

                val json = JSONObject(result)
                val geoObject = json.getJSONObject("response")
                    .getJSONObject("GeoObjectCollection")
                    .getJSONArray("featureMember")
                    .getJSONObject(0)
                    .getJSONObject("GeoObject")

                val posString = geoObject.getJSONObject("Point")
                    .getString("pos")
                    .split(" ")

                val lon = posString[0].toDouble()
                val lat = posString[1].toDouble()
                val point = Point(lat, lon)

                withContext(Dispatchers.Main) {
                    if (isStart) {
                        startPoint = point
                        addMarker(point, true)
                        Toast.makeText(this@LogistActivity, "Отправление найдено: $address", Toast.LENGTH_SHORT).show()
                    } else {
                        endPoint = point
                        addMarker(point, false)
                        Toast.makeText(this@LogistActivity, "Назначение найдено: $address", Toast.LENGTH_SHORT).show()
                    }

                    if (startPoint != null && endPoint != null) {
                        calculateDistanceAndShow()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@LogistActivity, "Не найдено: $address", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun addMarker(point: Point, isStart: Boolean) {
        val iconRes = if (isStart) {
            android.R.drawable.ic_menu_mylocation
        } else {
            android.R.drawable.ic_menu_compass
        }
        mapObjects?.addPlacemark(point, ImageProvider.fromResource(this, iconRes))
    }

    private fun calculateDistanceAndShow() {
        val start = startPoint!!
        val end = endPoint!!

        val lat1 = Math.toRadians(start.latitude)
        val lon1 = Math.toRadians(start.longitude)
        val lat2 = Math.toRadians(end.latitude)
        val lon2 = Math.toRadians(end.longitude)

        val dlon = lon2 - lon1
        val dlat = lat2 - lat1
        val a = sin(dlat / 2).pow(2.0) + cos(lat1) * cos(lat2) * sin(dlon / 2).pow(2.0)
        val c = 2 * asin(sqrt(a))

        currentDistanceKm = 6371.0 * c
        currentDurationMinutes = (currentDistanceKm / 40.0 * 60.0).toInt()

        updateRouteInfo()

        val centerLat = (start.latitude + end.latitude) / 2
        val centerLon = (start.longitude + end.longitude) / 2
        mapView.map.move(CameraPosition(Point(centerLat, centerLon), 10.0f, 0.0f, 0.0f))

        Toast.makeText(this, "Расстояние: ${String.format("%.1f", currentDistanceKm)} км", Toast.LENGTH_LONG).show()
    }

    private fun updateRouteInfo() {
        val expensePerKm = currentDistanceKm * 30.0
        val expensePerTon = currentCargoWeight * 500.0
        val totalExpense = expensePerKm + expensePerTon
        val profit = currentRewardAmount - totalExpense

        tvDistance.text = "📏 Расстояние: ${String.format("%.2f", currentDistanceKm)} км"
        tvDuration.text = "⏱ Время: ${formatTime(currentDurationMinutes)}"
        tvCargo.text = "⚖️ Тоннаж: ${currentCargoWeight} т"
        tvReward.text = "💰 Сумма: ${String.format("%.0f", currentRewardAmount)} ₽"
        tvExpense.text = "💸 Расходы: ${String.format("%.0f", totalExpense)} ₽"
        tvProfit.text = "📈 Прибыль: ${String.format("%.0f", profit)} ₽"

        tvProfit.setTextColor(if (profit < 0) Color.RED else Color.parseColor("#2E7D32"))
        llRouteInfo.visibility = View.VISIBLE
    }

    private fun loadDrivers() {
        lifecycleScope.launch {
            try {
                val drivers = Database.getAvailableDrivers()
                driversList.clear()
                driversList.addAll(drivers.map { driver ->
                    DriverInfo(
                        idDriver = driver.idDriver,
                        fullName = driver.fullName,
                        vehicleModel = driver.vehicleModel,
                        vehicleNumber = driver.vehicleNumber,
                        vehicleCapacity = driver.vehicleCapacity
                    )
                })

                val driverNames = driversList.map {
                    "${it.fullName} | ${it.vehicleModel} | ${it.vehicleCapacity} т"
                }

                if (driverNames.isEmpty()) {
                    val adapter = ArrayAdapter(this@LogistActivity, android.R.layout.simple_spinner_item, listOf("Нет водителей"))
                    spinnerDrivers.adapter = adapter
                    btnAssignDriver.isEnabled = false
                } else {
                    val adapter = ArrayAdapter(this@LogistActivity, android.R.layout.simple_spinner_item, driverNames)
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinnerDrivers.adapter = adapter

                    spinnerDrivers.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                        override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                            if (position < driversList.size) {
                                selectedDriverId = driversList[position].idDriver
                            }
                        }
                        override fun onNothingSelected(parent: AdapterView<*>) {}
                    }
                    btnAssignDriver.isEnabled = true
                }
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка загрузки водителей", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun assignDriverToRoute() {
        if (currentDistanceKm == 0.0) {
            Toast.makeText(this, "Сначала рассчитайте маршрут", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedDriverId == null) {
            Toast.makeText(this, "Выберите водителя", Toast.LENGTH_SHORT).show()
            return
        }

        val startAddress = etStartPoint.text.toString().trim()
        val endAddress = etEndPoint.text.toString().trim()
        val cargoWeight = etCargoWeight.text.toString().toDoubleOrNull() ?: 0.0
        val rewardAmount = etRewardAmount.text.toString().toDoubleOrNull() ?: 0.0

        lifecycleScope.launch {
            try {
                val route = RouteCreate(
                    startLat = startPoint?.latitude ?: 0.0,
                    startLng = startPoint?.longitude ?: 0.0,
                    startAddress = startAddress,
                    endLat = endPoint?.latitude ?: 0.0,
                    endLng = endPoint?.longitude ?: 0.0,
                    endAddress = endAddress,
                    distanceKm = currentDistanceKm,
                    durationMinutes = currentDurationMinutes,
                    cargoWeight = cargoWeight,
                    cargoDescription = "Груз: $cargoWeight т",
                    createdBy = userId,
                    rewardAmount = rewardAmount,
                    assignedDriver = selectedDriverId!!
                )

                val success = Database.createRouteWithDriver(route)
                if (success) {
                    Toast.makeText(this@LogistActivity, "Маршрут назначен!", Toast.LENGTH_LONG).show()
                    clearForm()
                    loadCreatedRoutes()
                } else {
                    Toast.makeText(this@LogistActivity, "Ошибка", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadCreatedRoutes() {
        lifecycleScope.launch {
            try {
                val routes = Database.getRoutesByLogist(userId)
                recyclerViewRoutes.adapter = RouteAdapter(routes, isLogistView = true)
            } catch (e: Exception) {
                // Игнор
            }
        }
    }

    private fun clearForm() {
        etStartPoint.text.clear()
        etEndPoint.text.clear()
        etCargoWeight.text.clear()
        etRewardAmount.text.clear()
        llRouteInfo.visibility = View.GONE
        mapObjects?.clear()
        currentDistanceKm = 0.0
        startPoint = null
        endPoint = null
    }

    private fun formatTime(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
    }

    private fun toggleFullscreen() {
        val container = mapView.parent as? ViewGroup ?: return

        if (isFullscreen) {
            (mapView.parent as? ViewGroup)?.removeView(mapView)
            originalMapParent?.addView(mapView, originalMapLayoutParams)
            supportActionBar?.show()
            scrollView.visibility = View.VISIBLE
            btnFullscreen.setImageResource(android.R.drawable.ic_menu_crop)
        } else {
            originalMapParent = container
            originalMapLayoutParams = mapView.layoutParams
            (mapView.parent as? ViewGroup)?.removeView(mapView)
            val rootView = window.decorView.findViewById<ViewGroup>(android.R.id.content)
            rootView.addView(mapView, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ))
            supportActionBar?.hide()
            scrollView.visibility = View.GONE
            btnFullscreen.setImageResource(android.R.drawable.ic_menu_revert)
        }
        isFullscreen = !isFullscreen
    }

    override fun onStart() {
        super.onStart()
        MapKitFactory.getInstance().onStart()
        mapView.onStart()
    }

    override fun onStop() {
        mapView.onStop()
        MapKitFactory.getInstance().onStop()
        super.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}