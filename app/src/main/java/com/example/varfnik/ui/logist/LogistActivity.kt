package com.example.varfnik.ui.logist

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.data.DriverInfo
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
    private lateinit var progressBar: ProgressBar
    private lateinit var routesContainer: LinearLayout

    private var startPoint: Pair<Double, Double>? = null
    private var endPoint: Pair<Double, Double>? = null
    private var currentDistanceKm: Double = 0.0
    private var currentDurationMinutes: Int = 0
    private var currentCargoWeight: Double = 0.0
    private var currentRewardAmount: Double = 0.0
    private var currentStartAddress: String = ""
    private var currentEndAddress: String = ""
    private var routeCalculated = false
    private var routeSaved = false

    private var logistId: Int = 0
    private val userId by lazy { intent.getIntExtra("user_id", 0) }
    private val userName by lazy { intent.getStringExtra("user_name") ?: "Логист" }

    private var driversList = mutableListOf<DriverInfo>()

    private lateinit var startPlacesAdapter: PlacesAdapter
    private lateinit var endPlacesAdapter: PlacesAdapter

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
        val btnManageDrivers = findViewById<Button>(R.id.btnManageDrivers)
        val btnManageUsers = findViewById<Button>(R.id.btnManageUsers)

        btnManageDrivers.setOnClickListener {
            startActivity(Intent(this, DriversManageActivity::class.java))
        }

        btnManageUsers.setOnClickListener {
            startActivity(Intent(this, UsersManageActivity::class.java))
        }

        val btnManageInvoices = findViewById<Button>(R.id.btnManageInvoices)
        btnManageInvoices.setOnClickListener {
            startActivity(Intent(this, InvoicesManageActivity::class.java))
        }
        setupAutocomplete()

        lifecycleScope.launch {
            try {
                logistId = Database.getLogistIdByUserId(userId)
                if (logistId == 0) {
                    Toast.makeText(this@LogistActivity, "Ошибка: профиль логиста не найден", Toast.LENGTH_LONG).show()
                } else {
                    loadDrivers()
                    loadCreatedRoutes()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка загрузки: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        btnCalculateRoute.setOnClickListener { calculateRoute() }
        btnBuildRoute.setOnClickListener { buildRouteInMaps() }
        btnSaveRoute.setOnClickListener {
            if (!routeSaved && routeCalculated) {
                saveRouteToDatabase()
            } else if (!routeCalculated) {
                Toast.makeText(this, "Сначала рассчитайте маршрут!", Toast.LENGTH_SHORT).show()
            } else if (routeSaved) {
                Toast.makeText(this, "Маршрут уже сохранен!", Toast.LENGTH_SHORT).show()
            }
        }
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
        routesContainer = findViewById(R.id.routesContainer)
        progressBar = findViewById(R.id.progressBar)
    }

    private fun setupAutocomplete() {
        startPlacesAdapter = PlacesAdapter(this)
        endPlacesAdapter = PlacesAdapter(this)

        etStartPoint.setAdapter(startPlacesAdapter)
        etEndPoint.setAdapter(endPlacesAdapter)

        etStartPoint.threshold = 1
        etEndPoint.threshold = 1

        etStartPoint.setOnItemClickListener { _, _, position, _ ->
            val address = startPlacesAdapter.getItem(position)
            if (!address.isNullOrEmpty()) {
                val coords = startPlacesAdapter.getCoordinatesForAddress(address)
                if (coords != null) {
                    startPoint = coords
                    currentStartAddress = address
                    Toast.makeText(this, "Выбрано: $address", Toast.LENGTH_SHORT).show()
                    routeCalculated = false
                    routeSaved = false
                    llRouteInfo.visibility = View.GONE
                    btnSaveRoute.text = "Сохранить маршрут"
                    btnSaveRoute.isEnabled = true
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
                    routeCalculated = false
                    routeSaved = false
                    llRouteInfo.visibility = View.GONE
                    btnSaveRoute.text = "Сохранить маршрут"
                    btnSaveRoute.isEnabled = true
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

        if (startPoint == null) {
            Toast.makeText(this, "Выберите точку отправления из выпадающего списка", Toast.LENGTH_SHORT).show()
            return
        }
        if (endPoint == null) {
            Toast.makeText(this, "Выберите точку назначения из выпадающего списка", Toast.LENGTH_SHORT).show()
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
        val avgSpeed = 60.0
        currentDurationMinutes = ((currentDistanceKm / avgSpeed) * 60).toInt()

        updateRouteInfo()
        routeCalculated = true
        routeSaved = false
        btnSaveRoute.isEnabled = true
        btnSaveRoute.text = "Сохранить маршрут"

        Toast.makeText(this, "Маршрут рассчитан!\nРасстояние: ${String.format("%.1f", currentDistanceKm)} км\nВремя: ${formatTime(currentDurationMinutes)}", Toast.LENGTH_LONG).show()
    }

    private fun updateRouteInfo() {
        val expensePerKm = currentDistanceKm * 35.0
        val expensePerTon = currentCargoWeight * 600.0
        val totalExpense = expensePerKm + expensePerTon
        val profit = currentRewardAmount - totalExpense

        tvDistance.text = "Расстояние: ${String.format("%.2f", currentDistanceKm)} км"
        tvDuration.text = "Время: ${formatTime(currentDurationMinutes)}"
        tvCargo.text = "Тоннаж: ${currentCargoWeight} т"
        tvReward.text = "Сумма: ${String.format("%.0f", currentRewardAmount)} руб"
        tvExpense.text = "Расходы: ${String.format("%.0f", totalExpense)} руб"
        tvProfit.text = "Прибыль: ${String.format("%.0f", profit)} руб"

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
            "https://www.google.com/maps/dir/${start.first},${start.second}/${end.first},${end.second}"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.setPackage("com.google.android.apps.maps")

        try {
            startActivity(intent)
        } catch (e: Exception) {
            val webIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(webIntent)
        }
    }

    private fun saveRouteToDatabase() {
        if (!routeCalculated) {
            Toast.makeText(this, "Сначала рассчитайте маршрут!", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE
        btnSaveRoute.isEnabled = false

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
                    createdBy = logistId,
                    rewardAmount = currentRewardAmount,
                    assignedDriver = null
                )

                val success = Database.createRoute(route)
                if (success) {
                    routeSaved = true
                    btnSaveRoute.text = "Сохранено"
                    Toast.makeText(this@LogistActivity, "Маршрут сохранен!", Toast.LENGTH_SHORT).show()
                    loadCreatedRoutes()
                    clearFormAfterSave()
                } else {
                    Toast.makeText(this@LogistActivity, "Ошибка сохранения маршрута", Toast.LENGTH_SHORT).show()
                    btnSaveRoute.isEnabled = true
                }
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                btnSaveRoute.isEnabled = true
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun loadDrivers() {
        lifecycleScope.launch {
            try {
                driversList = Database.getAvailableDrivers().toMutableList()
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка загрузки водителей: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAssignDriverDialog(route: com.example.varfnik.data.Route) {
        if (driversList.isEmpty()) {
            Toast.makeText(this, "Нет доступных водителей для назначения", Toast.LENGTH_SHORT).show()
            return
        }

        // Создаем кастомный диалог
        val dialogView = LinearLayout(this)
        dialogView.orientation = LinearLayout.VERTICAL
        dialogView.setPadding(60, 40, 60, 20)

        // Текст с информацией о маршруте
        val tvRouteInfo = TextView(this).apply {
            text = "Маршрут: ${route.routeNumber}\n${route.startAddress} -> ${route.endAddress}\nВес: ${route.cargoWeight} т\nСумма: ${String.format("%.0f", route.rewardAmount)} руб"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 20)
        }
        dialogView.addView(tvRouteInfo)

        // Подпись для спиннера
        val tvSelectDriver = TextView(this).apply {
            text = "Выберите водителя:"
            textSize = 14f
            setTextColor(Color.parseColor("#666666"))
            setPadding(0, 0, 0, 8)
        }
        dialogView.addView(tvSelectDriver)

        // Выпадающий список водителей
        val driverNames = driversList.map {
            "${it.fullName} | ${it.vehicleModel} | ${it.vehicleCapacity} т"
        }

        val spinner = Spinner(this)
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, driverNames)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = spinnerAdapter
        dialogView.addView(spinner)

        // Контейнер для кнопок
        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }

        // Кнопка Назначить
        val btnAssign = Button(this).apply {
            text = "Назначить"
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply { marginEnd = 10 }
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val selectedPosition = spinner.selectedItemPosition
                if (selectedPosition >= 0 && selectedPosition < driversList.size) {
                    val selectedDriver = driversList[selectedPosition]
                    assignDriverToRoute(route.idRoute, selectedDriver.idDriver, selectedDriver.fullName)
                }
                (dialogView.parent as? androidx.appcompat.app.AlertDialog)?.dismiss()
            }
        }

        // Кнопка Отмена
        val btnCancel = Button(this).apply {
            text = "Отмена"
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            setBackgroundColor(Color.parseColor("#F44336"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                (dialogView.parent as? androidx.appcompat.app.AlertDialog)?.dismiss()
            }
        }

        buttonLayout.addView(btnAssign)
        buttonLayout.addView(btnCancel)
        dialogView.addView(buttonLayout)

        // Показываем диалог
        AlertDialog.Builder(this)
            .setTitle("Назначить водителя")
            .setView(dialogView)
            .show()
    }

    private fun assignDriverToRoute(routeId: Int, driverId: Int, driverName: String) {
        progressBar.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val success = Database.assignDriverToRoute(routeId, driverId)

                if (success) {
                    Toast.makeText(this@LogistActivity, "Водитель $driverName назначен на маршрут!", Toast.LENGTH_LONG).show()
                    loadCreatedRoutes()
                    loadDrivers()
                } else {
                    Toast.makeText(this@LogistActivity, "Ошибка назначения водителя", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun deleteRoute(routeId: Int, routeNumber: String) {
        AlertDialog.Builder(this)
            .setTitle("Удалить маршрут")
            .setMessage("Вы уверены, что хотите удалить маршрут ${routeNumber}?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    try {
                        val success = Database.deleteRoute(routeId)
                        if (success) {
                            Toast.makeText(this@LogistActivity, "Маршрут удален", Toast.LENGTH_SHORT).show()
                            loadCreatedRoutes()
                        } else {
                            Toast.makeText(this@LogistActivity, "Ошибка удаления маршрута", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@LogistActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun loadCreatedRoutes() {
        lifecycleScope.launch {
            try {
                val routes = Database.getRoutesByLogist(logistId)
                displayRoutes(routes)
            } catch (e: Exception) {
                Toast.makeText(this@LogistActivity, "Ошибка загрузки маршрутов: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun displayRoutes(routes: List<com.example.varfnik.data.Route>) {
        routesContainer.removeAllViews()

        if (routes.isEmpty()) {
            val tvNoRoutes = TextView(this).apply {
                text = "Нет созданных маршрутов"
                textSize = 16f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 40, 0, 40)
                gravity = android.view.Gravity.CENTER
            }
            routesContainer.addView(tvNoRoutes)
            return
        }

        routes.forEach { route ->
            val card = CardView(this).apply {
                radius = 12f
                elevation = 4f
                useCompatPadding = true
                setCardBackgroundColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 12 }
            }

            val innerLayout = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 16, 20, 16)
            }

            val expense = route.distanceKm * 35.0 + route.cargoWeight * 600.0
            val profit = route.rewardAmount - expense

            val statusText = when (route.status) {
                "pending" -> "Ожидает назначения"
                "assigned" -> "Назначен"
                "in_progress" -> "В пути"
                "completed" -> "Завершен"
                else -> route.status
            }

            val statusColor = when (route.status) {
                "pending" -> Color.parseColor("#FF9800")
                "assigned" -> Color.parseColor("#2196F3")
                "in_progress" -> Color.parseColor("#4CAF50")
                "completed" -> Color.parseColor("#9E9E9E")
                else -> Color.parseColor("#666666")
            }

            val tvNumber = TextView(this).apply {
                text = "Маршрут ${route.routeNumber}"
                textSize = 16f
                setTextColor(Color.parseColor("#333333"))
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 8)
            }

            val divider = View(this).apply {
                setBackgroundColor(Color.parseColor("#E0E0E0"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1
                )
                setPadding(0, 0, 0, 12)
            }

            val tvInfo = TextView(this).apply {
                text = "Откуда: ${route.startAddress}\n" +
                        "Куда: ${route.endAddress}\n" +
                        "Расстояние: ${String.format("%.1f", route.distanceKm)} км\n" +
                        "Время: ${formatTime(route.durationMinutes)}\n" +
                        "Груз: ${route.cargoWeight} т\n" +
                        "Сумма: ${String.format("%.0f", route.rewardAmount)} руб\n" +
                        "Прибыль: ${String.format("%.0f", profit)} руб"
                textSize = 13f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 0, 0, 12)
            }

            val statusLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 8)
            }

            val statusDot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(10, 10).apply {
                    marginEnd = 8
                }
                setBackgroundColor(statusColor)
            }

            val tvStatus = TextView(this).apply {
                text = "Статус: $statusText"
                textSize = 12f
                setTextColor(statusColor)
            }

            statusLayout.addView(statusDot)
            statusLayout.addView(tvStatus)

            val buttonLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 12 }
            }

            val btnAssign = Button(this).apply {
                text = if (route.status == "pending") "Назначить водителя" else "Сменить водителя"
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply { marginEnd = 8 }
                setBackgroundColor(Color.parseColor("#2196F3"))
                setTextColor(Color.WHITE)
                textSize = 13f
                setAllCaps(false)
                visibility = if (route.status == "pending" || route.status == "assigned") View.VISIBLE else View.GONE
                setOnClickListener {
                    showAssignDriverDialog(route)
                }
            }

            val btnDelete = Button(this).apply {
                text = "Удалить"
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
                setBackgroundColor(Color.parseColor("#F44336"))
                setTextColor(Color.WHITE)
                textSize = 13f
                setAllCaps(false)
                setOnClickListener {
                    deleteRoute(route.idRoute, route.routeNumber)
                }
            }

            buttonLayout.addView(btnAssign)
            buttonLayout.addView(btnDelete)

            innerLayout.addView(tvNumber)
            innerLayout.addView(divider)
            innerLayout.addView(tvInfo)
            innerLayout.addView(statusLayout)
            innerLayout.addView(buttonLayout)

            card.addView(innerLayout)
            routesContainer.addView(card)
        }
    }

    private fun clearFormAfterSave() {
        etStartPoint.text.clear()
        etEndPoint.text.clear()
        etCargoWeight.text.clear()
        etRewardAmount.text.clear()
        llRouteInfo.visibility = View.GONE
        currentDistanceKm = 0.0
        currentDurationMinutes = 0
        startPoint = null
        endPoint = null
        currentStartAddress = ""
        currentEndAddress = ""
        routeCalculated = false
        routeSaved = false
        btnSaveRoute.text = "Сохранить маршрут"
        btnSaveRoute.isEnabled = true
    }

    private fun formatTime(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
    }
}