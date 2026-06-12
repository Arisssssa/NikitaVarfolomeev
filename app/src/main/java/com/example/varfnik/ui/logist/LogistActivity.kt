package com.example.varfnik.ui.logist

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.data.RouteCreate
import kotlinx.coroutines.launch
import kotlin.math.*

class LogistActivity : AppCompatActivity() {

    private lateinit var etStartPoint: AutoCompleteTextView
    private lateinit var etEndPoint: AutoCompleteTextView
    private lateinit var etCargoWeight: EditText
    private lateinit var etRewardAmount: EditText
    private lateinit var btnCalculateRoute: Button
    private lateinit var btnBuildRoute: Button
    private lateinit var btnSaveRoute: Button
    private lateinit var llRouteInfo: View
    private lateinit var tvDistance: TextView
    private lateinit var tvDuration: TextView
    private lateinit var tvCargo: TextView
    private lateinit var tvReward: TextView
    private lateinit var tvExpense: TextView
    private lateinit var tvProfit: TextView
    private lateinit var spinnerDrivers: Spinner
    private lateinit var btnAssignDriver: Button
    private lateinit var recyclerViewRoutes: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var routesContainer: LinearLayout
    private lateinit var scrollView: ScrollView

    private var startPoint: Pair<Double, Double>? = null
    private var endPoint: Pair<Double, Double>? = null
    private var currentDistanceKm: Double = 0.0
    private var currentDurationMinutes: Int = 0
    private var currentCargoWeight: Double = 0.0
    private var currentRewardAmount: Double = 0.0
    private var currentStartAddress: String = ""
    private var currentEndAddress: String = ""
    private var routeSaved = false

    private val userId by lazy { intent.getIntExtra("user_id", 0) }
    private val userName by lazy { intent.getStringExtra("user_name") ?: "Логист" }

    private var driversList = mutableListOf<DriverInfo>()
    private var selectedDriverId: Int? = null

    private lateinit var startPlacesAdapter: PlacesAdapter
    private lateinit var endPlacesAdapter: PlacesAdapter

    data class DriverInfo(
        val idDriver: Int,
        val fullName: String,
        val vehicleModel: String,
        val vehicleNumber: String,
        val vehicleCapacity: Double
    )

    data class RouteData(
        val id: Int,
        val name: String,
        val startLat: Double,
        val startLng: Double,
        val endLat: Double,
        val endLng: Double,
        val startAddress: String,
        val endAddress: String,
        val distanceKm: Double,
        val cargoWeight: Double,
        val rewardAmount: Double,
        val createdBy: String,
        val createdAt: String?
    )

    companion object {
        private const val TAG = "LogistActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_logist)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Логист: $userName"

        initViews()
        setupAutocomplete()
        loadDrivers()
        loadCreatedRoutes()

        btnCalculateRoute.setOnClickListener { calculateRoute() }
        btnBuildRoute.setOnClickListener { buildRouteInMaps() }
        btnSaveRoute.setOnClickListener {
            if (!routeSaved && startPoint != null && endPoint != null) {
                showSaveDialog()
            } else {
                Toast.makeText(this, "Сначала рассчитайте маршрут", Toast.LENGTH_SHORT).show()
            }
        }
        btnAssignDriver.setOnClickListener { assignDriverToRoute() }
    }

    private fun initViews() {
        etStartPoint = findViewById(R.id.etStartPoint)
        etEndPoint = findViewById(R.id.etEndPoint)
        etCargoWeight = findViewById(R.id.etCargoWeight)
        etRewardAmount = findViewById(R.id.etRewardAmount)
        btnCalculateRoute = findViewById(R.id.btnCalculateRoute)
        btnBuildRoute = findViewById(R.id.btnBuildRoute)
        btnSaveRoute = findViewById(R.id.btnSaveRoute)
        llRouteInfo = findViewById(R.id.llRouteInfo)
        tvDistance = findViewById(R.id.tvDistance)
        tvDuration = findViewById(R.id.tvDuration)
        tvCargo = findViewById(R.id.tvCargo)
        tvReward = findViewById(R.id.tvReward)
        tvExpense = findViewById(R.id.tvExpense)
        tvProfit = findViewById(R.id.tvProfit)
        spinnerDrivers = findViewById(R.id.spinnerDrivers)
        btnAssignDriver = findViewById(R.id.btnAssignDriver)

        // Используем routesContainer вместо recyclerViewRoutes
        routesContainer = findViewById(R.id.routesContainer)
        scrollView = findViewById(R.id.scrollView)
        progressBar = findViewById(R.id.progressBar)

        // recyclerViewRoutes не используется, убираем его инициализацию
        // Если нужно использовать RecyclerView, добавьте его в XML

        btnBuildRoute.visibility = View.VISIBLE
        btnSaveRoute.visibility = View.VISIBLE
    }

    private fun setupAutocomplete() {
        startPlacesAdapter = PlacesAdapter(this)
        endPlacesAdapter = PlacesAdapter(this)

        etStartPoint.setAdapter(startPlacesAdapter)
        etEndPoint.setAdapter(endPlacesAdapter)

        etStartPoint.threshold = 1
        etEndPoint.threshold = 1

        etStartPoint.dropDownHeight = 400
        etEndPoint.dropDownHeight = 400
        etStartPoint.dropDownWidth = ViewGroup.LayoutParams.MATCH_PARENT
        etEndPoint.dropDownWidth = ViewGroup.LayoutParams.MATCH_PARENT

        etStartPoint.setOnItemClickListener { _, _, position, _ ->
            val address = startPlacesAdapter.getItem(position)
            if (!address.isNullOrEmpty()) {
                val coords = startPlacesAdapter.getCoordinatesForAddress(address)
                if (coords != null) {
                    startPoint = coords
                    currentStartAddress = address
                    Toast.makeText(this, "Выбрано: $address", Toast.LENGTH_SHORT).show()
                    Log.d(TAG, "Выбрана точка старта: $address, координаты: ${coords.first}, ${coords.second}")
                }
            }
        }

        etEndPoint.setOnItemClickListener { _, _, position, _ ->
            val address = endPlacesAdapter.getItem(position)
            if (!address.isNullOrEmpty()) {
                val coords = endPlacesAdapter.getCoordinatesForAddress(address)
                if (coords != null) {
                    endPoint = coords
                    currentEndAddress = address
                    Toast.makeText(this, "Выбрано: $address", Toast.LENGTH_SHORT).show()
                    Log.d(TAG, "Выбрана точка конца: $address, координаты: ${coords.first}, ${coords.second}")
                }
            }
        }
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

        if (startPoint == null || endPoint == null) {
            Toast.makeText(this, "Выберите адреса из выпадающего списка", Toast.LENGTH_SHORT).show()
            return
        }

        currentCargoWeight = cargoWeight
        currentRewardAmount = rewardAmount
        currentStartAddress = startAddress
        currentEndAddress = endAddress

        calculateDistanceAndShow()
    }

    private fun calculateDistanceAndShow() {
        if (startPoint == null || endPoint == null) return

        val start = startPoint!!
        val end = endPoint!!

        val lat1 = Math.toRadians(start.first)
        val lon1 = Math.toRadians(start.second)
        val lat2 = Math.toRadians(end.first)
        val lon2 = Math.toRadians(end.second)

        val dlon = lon2 - lon1
        val dlat = lat2 - lat1
        val a = sin(dlat / 2).pow(2.0) + cos(lat1) * cos(lat2) * sin(dlon / 2).pow(2.0)
        val c = 2 * asin(sqrt(a))

        currentDistanceKm = 6371.0 * c
        val avgSpeed = 50.0
        currentDurationMinutes = ((currentDistanceKm / avgSpeed) * 60 * 1.15).toInt()

        updateRouteInfo()
        routeSaved = false
        btnSaveRoute.isEnabled = true
        btnSaveRoute.text = "💾 Сохранить маршрут"

        Toast.makeText(this, "Расстояние: ${String.format("%.1f", currentDistanceKm)} км\nВремя: ${formatTime(currentDurationMinutes)}", Toast.LENGTH_LONG).show()
    }

    private fun updateRouteInfo() {
        val expensePerKm = currentDistanceKm * 30.0
        val expensePerTon = currentCargoWeight * 500.0
        val totalExpense = expensePerKm + expensePerTon
        val profit = currentRewardAmount - totalExpense

        tvDistance.text = "Расстояние: ${String.format("%.2f", currentDistanceKm)} км"
        tvDuration.text = "Время: ${formatTime(currentDurationMinutes)}"
        tvCargo.text = "Тоннаж: ${currentCargoWeight} т"
        tvReward.text = "Сумма: ${String.format("%.0f", currentRewardAmount)} ₽"
        tvExpense.text = "Расходы: ${String.format("%.0f", totalExpense)} ₽"
        tvProfit.text = "Прибыль: ${String.format("%.0f", profit)} ₽"

        tvProfit.setTextColor(if (profit < 0) Color.RED else Color.parseColor("#2E7D32"))
        llRouteInfo.visibility = View.VISIBLE
    }

    private fun buildRouteInMaps() {
        if (startPoint == null || endPoint == null) {
            Toast.makeText(this, "Сначала выберите точки маршрута", Toast.LENGTH_SHORT).show()
            return
        }

        val start = startPoint!!
        val end = endPoint!!

        val uri = Uri.parse(
            "http://maps.google.com/maps?saddr=${start.first},${start.second}&daddr=${end.first},${end.second}"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.setPackage("com.google.android.apps.maps")

        try {
            startActivity(intent)
            Toast.makeText(this, "🗺️ Открываю маршрут в Google Maps", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            val webIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(webIntent)
            Toast.makeText(this, "🌐 Открываю в браузере", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showSaveDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("💾 Сохранить маршрут")

        val inputName = EditText(this).apply {
            hint = "Название маршрута"
            setText("$currentStartAddress → $currentEndAddress")
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 20, 50, 20)
            addView(inputName)
        }

        builder.setView(container)

        builder.setPositiveButton("Сохранить") { dialog, _ ->
            val routeName = inputName.text.toString().ifEmpty { "Маршрут ${System.currentTimeMillis()}" }
            saveRouteToDatabase(routeName)
            dialog.dismiss()
        }

        builder.setNegativeButton("Отмена", null)
        builder.show()
    }

    private fun saveRouteToDatabase(routeName: String) {
        progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val route = RouteCreate(
                    startLat = startPoint?.first ?: 0.0,
                    startLng = startPoint?.second ?: 0.0,
                    startAddress = currentStartAddress,
                    endLat = endPoint?.first ?: 0.0,
                    endLng = endPoint?.second ?: 0.0,
                    endAddress = currentEndAddress,
                    distanceKm = currentDistanceKm,
                    durationMinutes = currentDurationMinutes,
                    cargoWeight = currentCargoWeight,
                    cargoDescription = "Груз: $currentCargoWeight т",
                    createdBy = userId,
                    rewardAmount = currentRewardAmount,
                    assignedDriver = null
                )

                val success = Database.createRoute(route)
                if (success) {
                    routeSaved = true
                    btnSaveRoute.text = "✅ Сохранено"
                    btnSaveRoute.isEnabled = false
                    Toast.makeText(this@LogistActivity, "✅ Маршрут сохранён!", Toast.LENGTH_SHORT).show()
                    loadCreatedRoutes()
                } else {
                    Toast.makeText(this@LogistActivity, "❌ Ошибка сохранения маршрута", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "❌ Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e(TAG, "Ошибка сохранения: ${e.message}")
            } finally {
                progressBar.visibility = View.GONE
            }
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
                Toast.makeText(this@LogistActivity, "Ошибка загрузки водителей: ${e.message}", Toast.LENGTH_SHORT).show()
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

        progressBar.visibility = View.VISIBLE
        btnAssignDriver.isEnabled = false

        lifecycleScope.launch {
            try {
                val route = RouteCreate(
                    startLat = startPoint?.first ?: 0.0,
                    startLng = startPoint?.second ?: 0.0,
                    startAddress = currentStartAddress,
                    endLat = endPoint?.first ?: 0.0,
                    endLng = endPoint?.second ?: 0.0,
                    endAddress = currentEndAddress,
                    distanceKm = currentDistanceKm,
                    durationMinutes = currentDurationMinutes,
                    cargoWeight = currentCargoWeight,
                    cargoDescription = "Груз: $currentCargoWeight т",
                    createdBy = userId,
                    rewardAmount = currentRewardAmount,
                    assignedDriver = selectedDriverId!!
                )

                val success = Database.createRouteWithDriver(route)
                if (success) {
                    Toast.makeText(this@LogistActivity, "Маршрут назначен водителю!", Toast.LENGTH_LONG).show()
                    clearForm()
                    loadCreatedRoutes()
                    loadDrivers()
                } else {
                    Toast.makeText(this@LogistActivity, "Ошибка назначения маршрута", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
                btnAssignDriver.isEnabled = true
            }
        }
    }

    private fun loadCreatedRoutes() {
        lifecycleScope.launch {
            try {
                val routes = Database.getRoutesByLogist(userId)
                displayRoutes(routes)
            } catch (e: Exception) {
                Log.e(TAG, "Ошибка загрузки маршрутов: ${e.message}")
            }
        }
    }

    private fun displayRoutes(routes: List<com.example.varfnik.data.Route>) {
        routesContainer.removeAllViews()

        if (routes.isEmpty()) {
            val tvNoRoutes = TextView(this).apply {
                text = "📭 Нет сохранённых маршрутов"
                textSize = 16f
                setPadding(0, 40, 0, 40)
                gravity = android.view.Gravity.CENTER
            }
            routesContainer.addView(tvNoRoutes)
            return
        }

        val tvTitle = TextView(this).apply {
            text = "📋 Мои маршруты (${routes.size})"
            textSize = 18f
            setPadding(0, 20, 0, 10)
            setTextColor(Color.BLACK)
        }
        routesContainer.addView(tvTitle)

        routes.forEach { route ->
            val routeCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(android.R.drawable.dialog_frame)
                setPadding(30, 20, 30, 20)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 10 }
            }

            val expense = route.distanceKm * 30.0 + route.cargoWeight * 500.0
            val profit = route.rewardAmount - expense

            val tvRouteName = TextView(this).apply {
                text = "🛤️ ${route.startAddress} → ${route.endAddress}"
                textSize = 16f
                setTextColor(Color.BLACK)
            }

            val tvRouteInfo = TextView(this).apply {
                text = "📍 Расстояние: ${String.format("%.1f", route.distanceKm)} км\n" +
                        "💰 Прибыль: ${String.format("%.0f", profit)} ₽\n" +
                        "📦 Груз: ${route.cargoWeight} т\n" +
                        "💵 Награда: ${String.format("%.0f", route.rewardAmount)} ₽\n" +
                        "📊 Статус: ${getStatusText(route.status)}"
                textSize = 12f
                setTextColor(Color.DKGRAY)
            }

            val btnOpenRoute = Button(this).apply {
                text = "🗺️ Открыть маршрут"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 10 }
                setOnClickListener {
                    openRouteInMaps(route)
                }
            }

            routeCard.addView(tvRouteName)
            routeCard.addView(tvRouteInfo)
            routeCard.addView(btnOpenRoute)

            routesContainer.addView(routeCard)
        }
    }

    private fun getStatusText(status: String): String {
        return when (status) {
            "assigned" -> "✅ Назначен"
            "pending" -> "⏳ Ожидает"
            "in_progress" -> "🚚 В пути"
            "completed" -> "🏁 Завершен"
            else -> "📋 $status"
        }
    }

    private fun openRouteInMaps(route: com.example.varfnik.data.Route) {
        val uri = Uri.parse(
            "http://maps.google.com/maps?saddr=${route.startLat},${route.startLng}&daddr=${route.endLat},${route.endLng}"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.setPackage("com.google.android.apps.maps")

        try {
            startActivity(intent)
            Toast.makeText(this, "🗺️ Открываю маршрут", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            val webIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(webIntent)
            Toast.makeText(this, "🌐 Открываю в браузере", Toast.LENGTH_SHORT).show()
        }
    }

    private fun clearForm() {
        etStartPoint.text.clear()
        etEndPoint.text.clear()
        etCargoWeight.text.clear()
        etRewardAmount.text.clear()
        llRouteInfo.visibility = View.GONE
        currentDistanceKm = 0.0
        currentDurationMinutes = 0
        startPoint = null
        endPoint = null
        routeSaved = false
        btnSaveRoute.text = "💾 Сохранить маршрут"
        btnSaveRoute.isEnabled = true
    }

    private fun formatTime(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
    }
}