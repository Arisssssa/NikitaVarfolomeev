package com.example.varfnik.ui.logist

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.data.Route
import com.example.varfnik.data.RouteCreate
import com.yandex.mapkit.MapKitFactory
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.MapObjectCollection
import com.yandex.mapkit.mapview.MapView
import kotlinx.coroutines.launch
import kotlin.random.Random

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

    private lateinit var mapObjects: MapObjectCollection

    private var startPoint: Point? = null
    private var endPoint: Point? = null
    private var currentDistanceKm: Double = 0.0
    private var currentDurationMinutes: Int = 0

    private val userId by lazy { intent.getIntExtra("user_id", 0) }
    private val userName by lazy { intent.getStringExtra("user_name") ?: "Логист" }

    private var driversList = mutableListOf<DriverInfo>()
    private var selectedDriverId: Int? = null

    data class DriverInfo(
        val idDriver: Int,
        val fullName: String,
        val vehicleModel: String,
        val vehicleNumber: String,
        val vehicleCapacity: Double
    )

    companion object {
        init {
            MapKitFactory.setApiKey("feeb1000-bf5c-46b1-95b1-abbadc30fcb5")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        MapKitFactory.initialize(this)

        setContentView(R.layout.activity_logist)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Логист: $userName"

        initViews()
        setupMap()
        loadDrivers()
        loadCreatedRoutes()

        btnCalculateRoute.setOnClickListener {
            calculateRoute()
        }

        btnAssignDriver.setOnClickListener {
            assignDriverToRoute()
        }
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
        recyclerViewRoutes.layoutManager = LinearLayoutManager(this)
    }

    private fun setupMap() {
        mapObjects = mapView.map.mapObjects.addCollection()
        // Центрируем карту на Москву
        mapView.map.move(CameraPosition(Point(55.751244, 37.618423), 11.0f, 0.0f, 0.0f))

        // Добавляем маркеры для примера
        addTestMarkers()
    }

    private fun addTestMarkers() {
        // Можно добавить тестовые маркеры на карту
        val startMarker = Point(55.751244, 37.618423) // Тверская
        val endMarker = Point(55.733440, 37.588290)   // Арбат

        mapObjects.addPlacemark(startMarker)
        mapObjects.addPlacemark(endMarker)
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
        if (cargoWeight == null || cargoWeight <= 0) {
            Toast.makeText(this, "Введите корректный тоннаж", Toast.LENGTH_SHORT).show()
            return
        }
        if (rewardAmount == null || rewardAmount <= 0) {
            Toast.makeText(this, "Введите сумму вознаграждения", Toast.LENGTH_SHORT).show()
            return
        }

        // Устанавливаем координаты (в реальном приложении здесь должен быть геокодинг)
        startPoint = Point(55.751244, 37.618423) // Москва, Тверская
        endPoint = Point(55.733440, 37.588290)   // Москва, Арбат

        // РАСЧЕТ МАРШРУТА (имитация, так как routing не работает)
        // В реальном приложении здесь был бы запрос к API Яндекс Маршрутизации
        calculateMockRoute(startAddress, endAddress, cargoWeight, rewardAmount)
    }

    private fun calculateMockRoute(
        startAddress: String,
        endAddress: String,
        cargoWeight: Double,
        rewardAmount: Double
    ) {
        // Имитируем расчет расстояния на основе названий городов
        currentDistanceKm = when {
            startAddress.contains("Москва") && endAddress.contains("Москва") ->
                Random.nextDouble(5.0, 30.0)
            startAddress.contains("Москва") && endAddress.contains("СПб") ->
                Random.nextDouble(650.0, 720.0)
            startAddress.contains("СПб") && endAddress.contains("Москва") ->
                Random.nextDouble(650.0, 720.0)
            else -> Random.nextDouble(50.0, 500.0)
        }

        // Средняя скорость 60 км/ч
        currentDurationMinutes = (currentDistanceKm / 60 * 60).toInt()

        // Расчет расходов (30 руб/км + 500 руб/тонна)
        val expensePerKm = currentDistanceKm * 30
        val expensePerTon = cargoWeight * 500
        val totalExpense = expensePerKm + expensePerTon
        val profit = rewardAmount - totalExpense

        tvDistance.text = "📏 Расстояние: ${String.format("%.2f", currentDistanceKm)} км"
        tvDuration.text = "⏱ Время: ${formatTime(currentDurationMinutes)}"
        tvCargo.text = "⚖️ Тоннаж: $cargoWeight т"
        tvReward.text = "💰 Сумма: ${String.format("%.0f", rewardAmount)} ₽"
        tvExpense.text = "💸 Расходы: ${String.format("%.0f", totalExpense)} ₽"
        tvProfit.text = "📈 Прибыль: ${String.format("%.0f", profit)} ₽"

        if (profit < 0) {
            tvProfit.setTextColor(Color.RED)
        } else {
            tvProfit.setTextColor(Color.parseColor("#2E7D32"))
        }

        // Отображаем линию маршрута на карте
        mapObjects.clear()
        addTestMarkers()

        // Рисуем прямую линию между точками (вместо реального маршрута)
        drawStraightLine()

        llRouteInfo.visibility = View.VISIBLE

        Toast.makeText(
            this,
            "Маршрут рассчитан! Расстояние: ${String.format("%.1f", currentDistanceKm)} км",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun drawStraightLine() {
        if (startPoint != null && endPoint != null) {
            // Создаем полилинию (прямую линию) между двумя точками
            val polyline = mapObjects.addPolyline(
                com.yandex.mapkit.geometry.Polyline(listOf(startPoint!!, endPoint!!))
            )
            polyline.strokeWidth = 8f

            // Приближаем камеру к маршруту
            val centerLat = (startPoint!!.latitude + endPoint!!.latitude) / 2
            val centerLon = (startPoint!!.longitude + endPoint!!.longitude) / 2
            mapView.map.move(CameraPosition(Point(centerLat, centerLon), 12.0f, 0.0f, 0.0f))
        }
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
                    "${it.fullName} (${it.vehicleModel} | ${it.vehicleNumber}) | ${it.vehicleCapacity} т"
                }

                if (driverNames.isEmpty()) {
                    val adapter = ArrayAdapter(
                        this@LogistActivity,
                        android.R.layout.simple_spinner_item,
                        listOf("Нет доступных водителей")
                    )
                    spinnerDrivers.adapter = adapter
                    btnAssignDriver.isEnabled = false
                } else {
                    val adapter = ArrayAdapter(
                        this@LogistActivity,
                        android.R.layout.simple_spinner_item,
                        driverNames
                    )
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
                e.printStackTrace()
                Toast.makeText(this@LogistActivity, "Ошибка загрузки водителей: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun assignDriverToRoute() {
        if (currentDistanceKm == 0.0) {
            Toast.makeText(this, "Сначала рассчитайте маршрут", Toast.LENGTH_SHORT).show()
            return
        }

        val startAddress = etStartPoint.text.toString().trim()
        val endAddress = etEndPoint.text.toString().trim()
        val cargoWeight = etCargoWeight.text.toString().toDoubleOrNull() ?: 0.0
        val rewardAmount = etRewardAmount.text.toString().toDoubleOrNull() ?: 0.0
        val cargoDescription = "Груз: $cargoWeight т, Маршрут: $startAddress → $endAddress"

        if (selectedDriverId == null) {
            Toast.makeText(this, "Выберите водителя", Toast.LENGTH_SHORT).show()
            return
        }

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
                    cargoDescription = cargoDescription,
                    createdBy = userId,
                    rewardAmount = rewardAmount,
                    assignedDriver = selectedDriverId
                )

                val success = Database.createRouteWithDriver(route)
                if (success) {
                    Toast.makeText(
                        this@LogistActivity,
                        "Маршрут создан и водитель назначен!",
                        Toast.LENGTH_LONG
                    ).show()
                    clearForm()
                    loadCreatedRoutes()
                } else {
                    Toast.makeText(this@LogistActivity, "Ошибка создания маршрута", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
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
                e.printStackTrace()
                Toast.makeText(this@LogistActivity, "Ошибка загрузки маршрутов: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun clearForm() {
        etStartPoint.text.clear()
        etEndPoint.text.clear()
        etCargoWeight.text.clear()
        etRewardAmount.text.clear()
        llRouteInfo.visibility = View.GONE
        mapObjects.clear()
        addTestMarkers()
        currentDistanceKm = 0.0
        currentDurationMinutes = 0
        startPoint = null
        endPoint = null
    }

    private fun formatTime(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
    }

    override fun onStop() {
        mapView.onStop()
        MapKitFactory.getInstance().onStop()
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        MapKitFactory.getInstance().onStart()
        mapView.onStart()
    }
}