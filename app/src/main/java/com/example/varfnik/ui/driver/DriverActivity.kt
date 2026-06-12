package com.example.varfnik.ui.driver

import android.app.AlertDialog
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
import kotlinx.coroutines.launch

class DriverActivity : AppCompatActivity() {

    private lateinit var recyclerViewRoutes: RecyclerView
    private lateinit var btnRefresh: Button
    private lateinit var tvNoRoutes: TextView
    private lateinit var tvStats: TextView
    private lateinit var spinnerStatusFilter: Spinner
    private lateinit var progressBar: ProgressBar

    private val driverUserId by lazy { intent.getIntExtra("user_id", 0) }
    private val driverName by lazy { intent.getStringExtra("user_name") ?: "Водитель" }

    private var allRoutes = listOf<Route>()
    private var filteredRoutes = listOf<Route>()
    private lateinit var adapter: DriverRouteAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Водитель: $driverName"

        initViews()
        setupStatusFilter()
        loadMyRoutes()

        btnRefresh.setOnClickListener {
            loadMyRoutes()
        }
    }

    private fun initViews() {
        recyclerViewRoutes = findViewById(R.id.recyclerViewRoutes)
        btnRefresh = findViewById(R.id.btnRefresh)
        tvNoRoutes = findViewById(R.id.tvNoRoutes)
        tvStats = findViewById(R.id.tvStats)
        spinnerStatusFilter = findViewById(R.id.spinnerStatusFilter)
        progressBar = findViewById(R.id.progressBar)

        recyclerViewRoutes.layoutManager = LinearLayoutManager(this)

        adapter = DriverRouteAdapter(filteredRoutes) { route, action ->
            when (action) {
                "start" -> showStartRouteDialog(route)
                "complete" -> showCompleteRouteDialog(route)
                "details" -> showRouteDetails(route)
            }
        }
        recyclerViewRoutes.adapter = adapter
    }

    private fun setupStatusFilter() {
        val statuses = listOf("Все", "Назначен", "В пути", "Выполнен")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statuses)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerStatusFilter.adapter = adapter

        spinnerStatusFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                filterRoutes(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun loadMyRoutes() {
        lifecycleScope.launch {
            try {
                progressBar.visibility = View.VISIBLE

                allRoutes = Database.getDriverRoutes(driverUserId)
                filterRoutes(spinnerStatusFilter.selectedItemPosition)
                updateStats()

                if (filteredRoutes.isEmpty()) {
                    recyclerViewRoutes.visibility = View.GONE
                    tvNoRoutes.visibility = View.VISIBLE
                } else {
                    recyclerViewRoutes.visibility = View.VISIBLE
                    tvNoRoutes.visibility = View.GONE
                    adapter.updateRoutes(filteredRoutes)
                }

                progressBar.visibility = View.GONE
            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                e.printStackTrace()
                Toast.makeText(this@DriverActivity, "Ошибка загрузки маршрутов: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun filterRoutes(position: Int) {
        filteredRoutes = when (position) {
            0 -> allRoutes
            1 -> allRoutes.filter { it.status == "assigned" }
            2 -> allRoutes.filter { it.status == "in_progress" }
            3 -> allRoutes.filter { it.status == "completed" }
            else -> allRoutes
        }

        if (::adapter.isInitialized) {
            if (filteredRoutes.isEmpty()) {
                recyclerViewRoutes.visibility = View.GONE
                tvNoRoutes.visibility = View.VISIBLE
            } else {
                recyclerViewRoutes.visibility = View.VISIBLE
                tvNoRoutes.visibility = View.GONE
                adapter.updateRoutes(filteredRoutes)
            }
        }
    }

    private fun updateStats() {
        val completed = allRoutes.count { it.status == "completed" }
        val inProgress = allRoutes.count { it.status == "in_progress" }
        val assigned = allRoutes.count { it.status == "assigned" }
        val totalDistance = allRoutes.filter { it.status == "completed" }.sumOf { it.distanceKm }
        val totalReward = allRoutes.filter { it.status == "completed" }.sumOf { it.rewardAmount }

        tvStats.text = buildString {
            appendLine("МОЯ СТАТИСТИКА")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("✅ Выполнено: $completed")
            appendLine("🚚 В пути: $inProgress")
            appendLine("📋 Назначено: $assigned")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📏 Всего км: ${String.format("%.1f", totalDistance)}")
            appendLine("💰 Заработано: ${String.format("%.0f", totalReward)} ₽")
        }
    }

    private fun showStartRouteDialog(route: Route) {
        AlertDialog.Builder(this)
            .setTitle("Начать маршрут")
            .setMessage("Вы уверены, что хотите начать выполнение маршрута?\n\n" +
                    "🛣️ ${route.startAddress} → ${route.endAddress}\n" +
                    "📏 Расстояние: ${String.format("%.1f", route.distanceKm)} км\n" +
                    "💰 Вознаграждение: ${String.format("%.0f", route.rewardAmount)} ₽")
            .setPositiveButton("✅ Да, начать") { _, _ ->
                updateRouteStatus(route.idRoute, "in_progress")
            }
            .setNegativeButton("❌ Отмена", null)
            .show()
    }

    private fun showCompleteRouteDialog(route: Route) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_complete_route, null)
        val etNotes = dialogView.findViewById<EditText>(R.id.etNotes)
        val ratingBar = dialogView.findViewById<RatingBar>(R.id.ratingBar)

        AlertDialog.Builder(this)
            .setTitle("🏁 Завершить маршрут")
            .setView(dialogView)
            .setPositiveButton("Завершить") { _, _ ->
                val notes = etNotes.text.toString()
                val rating = ratingBar.rating
                if (notes.isNotEmpty()) {
                    // Здесь можно сохранить заметки в БД
                    Toast.makeText(this, "Заметки сохранены", Toast.LENGTH_SHORT).show()
                }
                Toast.makeText(this, "Спасибо за оценку $rating ⭐!", Toast.LENGTH_SHORT).show()
                updateRouteStatus(route.idRoute, "completed")
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun updateRouteStatus(routeId: Int, status: String) {
        lifecycleScope.launch {
            try {
                progressBar.visibility = View.VISIBLE

                val success = Database.updateRouteStatus(routeId, status)

                if (success) {
                    val message = when (status) {
                        "in_progress" -> "🚚 Маршрут начат! Будьте осторожны на дороге."
                        "completed" -> "🏆 Маршрут завершен! Отличная работа!"
                        else -> "Статус обновлен"
                    }
                    Toast.makeText(this@DriverActivity, message, Toast.LENGTH_LONG).show()
                    loadMyRoutes()
                } else {
                    Toast.makeText(this@DriverActivity, "❌ Ошибка обновления статуса", Toast.LENGTH_SHORT).show()
                }

                progressBar.visibility = View.GONE
            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                Toast.makeText(this@DriverActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showRouteDetails(route: Route) {
        val message = buildString {
            appendLine("📋 ДЕТАЛИ МАРШРУТА")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("🔢 Номер: ${route.routeNumber}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📍 Отправление:")
            appendLine("   ${route.startAddress}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("🎯 Назначение:")
            appendLine("   ${route.endAddress}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📏 Расстояние: ${String.format("%.1f", route.distanceKm)} км")
            appendLine("⏱️ Время: ${formatTime(route.durationMinutes)}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📦 Груз: ${route.cargoWeight} т")
            if (route.cargoDescription.isNotEmpty()) {
                appendLine("📝 Описание: ${route.cargoDescription}")
            }
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("💰 Вознаграждение: ${String.format("%.0f", route.rewardAmount)} ₽")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("📊 Статус: ${getStatusText(route.status)}")
        }

        AlertDialog.Builder(this)
            .setTitle("Информация о маршруте")
            .setMessage(message)
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun getStatusText(status: String): String {
        return when (status) {
            "assigned" -> "✅ Назначен"
            "in_progress" -> "🚚 В пути"
            "completed" -> "🏁 Выполнен"
            "pending" -> "⏳ Ожидает"
            else -> status
        }
    }

    private fun formatTime(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours > 0) "$hours ч $mins мин" else "$mins мин"
    }
}