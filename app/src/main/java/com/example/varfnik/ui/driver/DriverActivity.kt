package com.example.varfnik.ui.driver

import android.os.Bundle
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

    private val driverId by lazy { intent.getIntExtra("user_id", 0) }
    private val driverName by lazy { intent.getStringExtra("user_name") ?: "Водитель" }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Водитель: $driverName"

        initViews()
        loadMyRoutes()

        btnRefresh.setOnClickListener {
            loadMyRoutes()
        }
    }

    private fun initViews() {
        recyclerViewRoutes = findViewById(R.id.recyclerViewRoutes)
        btnRefresh = findViewById(R.id.btnRefresh)
        tvNoRoutes = findViewById(R.id.tvNoRoutes)

        recyclerViewRoutes.layoutManager = LinearLayoutManager(this)
    }

    private fun loadMyRoutes() {
        lifecycleScope.launch {
            try {
                val routes = Database.getDriverRoutes(driverId)

                if (routes.isEmpty()) {
                    recyclerViewRoutes.visibility = android.view.View.GONE
                    tvNoRoutes.visibility = android.view.View.VISIBLE
                } else {
                    recyclerViewRoutes.visibility = android.view.View.VISIBLE
                    tvNoRoutes.visibility = android.view.View.GONE
                    recyclerViewRoutes.adapter = DriverRouteAdapter(routes) { route ->
                        updateRouteStatus(route)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this@DriverActivity, "Ошибка загрузки маршрутов", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateRouteStatus(route: Route) {
        lifecycleScope.launch {
            try {
                val success = Database.updateRouteStatus(route.idRoute, "in_progress")
                if (success) {
                    Toast.makeText(this@DriverActivity, "Статус маршрута обновлен", Toast.LENGTH_SHORT).show()
                    loadMyRoutes()
                } else {
                    Toast.makeText(this@DriverActivity, "Ошибка обновления статуса", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}