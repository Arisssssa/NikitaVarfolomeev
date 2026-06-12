package com.example.varfnik.ui.logist

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import kotlinx.coroutines.launch

class DriversManageActivity : AppCompatActivity() {

    private lateinit var driversContainer: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var etSearch: EditText
    private lateinit var btnSearch: Button
    private lateinit var spinnerSort: Spinner
    private lateinit var btnAddDriver: Button

    private var allDrivers = listOf<com.example.varfnik.data.DriverFullInfo>()
    private var filteredDrivers = listOf<com.example.varfnik.data.DriverFullInfo>()
    private var currentSort = "name" // name, status, rating, trips

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_drivers_manage)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Управление водителями"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        driversContainer = findViewById(R.id.driversContainer)
        progressBar = findViewById(R.id.progressBar)
        etSearch = findViewById(R.id.etSearch)
        btnSearch = findViewById(R.id.btnSearch)
        spinnerSort = findViewById(R.id.spinnerSort)
        btnAddDriver = findViewById(R.id.btnAddDriver)

        setupSortSpinner()
        setupSearch()

        btnAddDriver.setOnClickListener {
            showAddDriverDialog()
        }

        btnSearch.setOnClickListener {
            filterDrivers()
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterDrivers()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadDrivers()
    }

    private fun setupSortSpinner() {
        val sortOptions = listOf("По ФИО", "По статусу", "По рейтингу", "По количеству поездок")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, sortOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSort.adapter = adapter

        spinnerSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                currentSort = when (position) {
                    0 -> "name"
                    1 -> "status"
                    2 -> "rating"
                    3 -> "trips"
                    else -> "name"
                }
                filterDrivers()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupSearch() {
        // Уже настроено через addTextChangedListener
    }

    private fun filterDrivers() {
        val query = etSearch.text.toString().trim().lowercase()

        filteredDrivers = if (query.isEmpty()) {
            allDrivers.toList()
        } else {
            allDrivers.filter { driver ->
                driver.lastName.lowercase().contains(query) ||
                        driver.firstName.lowercase().contains(query) ||
                        (driver.middleName?.lowercase()?.contains(query) == true) ||
                        driver.vehicleModel.lowercase().contains(query) ||
                        driver.vehicleNumber.lowercase().contains(query)
            }
        }

        sortDrivers()
        displayDrivers(filteredDrivers)
    }

    private fun sortDrivers() {
        filteredDrivers = when (currentSort) {
            "name" -> filteredDrivers.sortedBy { "${it.lastName} ${it.firstName}" }
            "status" -> filteredDrivers.sortedBy { it.currentStatus }
            "rating" -> filteredDrivers.sortedByDescending { it.rating }
            "trips" -> filteredDrivers.sortedByDescending { it.completedTrips }
            else -> filteredDrivers
        }
    }

    private fun loadDrivers() {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                allDrivers = Database.getAllDrivers()
                filterDrivers()
            } catch (e: Exception) {
                Toast.makeText(this@DriversManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun showAddDriverDialog() {
        val dialogView = LinearLayout(this)
        dialogView.orientation = LinearLayout.VERTICAL
        dialogView.setPadding(60, 40, 60, 20)

        // Выбор пользователя
        val tvUserLabel = TextView(this).apply {
            text = "Выберите пользователя:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 8)
        }

        val spinnerUsers = Spinner(this)
        var usersList = listOf<Pair<Int, String>>()

        // Загружаем пользователей без роли DRIVER
        lifecycleScope.launch {
            try {
                val availableUsers = Database.getAvailableUsersForDriver()
                usersList = availableUsers.map { Pair(it.idUser, "${it.lastName} ${it.firstName} (${it.login})") }
                val adapter = ArrayAdapter(this@DriversManageActivity, android.R.layout.simple_spinner_item, usersList.map { it.second })
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerUsers.adapter = adapter
            } catch (e: Exception) {
                Toast.makeText(this@DriversManageActivity, "Ошибка загрузки пользователей: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        // Данные автомобиля
        val tvCarLabel = TextView(this).apply {
            text = "Данные автомобиля:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 16, 0, 8)
        }

        val etVehicleModel = EditText(this).apply {
            hint = "Модель автомобиля"
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        val etVehicleNumber = EditText(this).apply {
            hint = "Госномер"
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        val etVehicleCapacity = EditText(this).apply {
            hint = "Грузоподъемность (т)"
            inputType = android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        // Статус
        val tvStatusLabel = TextView(this).apply {
            text = "Статус:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 16, 0, 8)
        }

        val statusSpinner = Spinner(this)
        val statusOptions = listOf("available", "offline", "busy", "on_way")
        val statusNames = listOf("Доступен", "Не в сети", "Занят", "В пути")
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusNames)
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        statusSpinner.adapter = statusAdapter

        dialogView.addView(tvUserLabel)
        dialogView.addView(spinnerUsers)
        dialogView.addView(tvCarLabel)
        dialogView.addView(etVehicleModel)
        dialogView.addView(etVehicleNumber)
        dialogView.addView(etVehicleCapacity)
        dialogView.addView(tvStatusLabel)
        dialogView.addView(statusSpinner)

        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }

        val btnSave = Button(this).apply {
            text = "Сохранить"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setTextColor(Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        val btnCancel = Button(this).apply {
            text = "Отмена"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setBackgroundColor(Color.parseColor("#F44336"))
            setTextColor(Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        buttonLayout.addView(btnSave)
        buttonLayout.addView(btnCancel)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Добавить водителя")
            .setView(dialogView)
            .create()

        btnSave.setOnClickListener {
            val selectedPosition = spinnerUsers.selectedItemPosition
            if (selectedPosition < 0 || selectedPosition >= usersList.size) {
                Toast.makeText(this, "Выберите пользователя", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedUserId = usersList[selectedPosition].first
            val vehicleModel = etVehicleModel.text.toString().trim()
            val vehicleNumber = etVehicleNumber.text.toString().trim()
            val vehicleCapacity = etVehicleCapacity.text.toString().toDoubleOrNull() ?: 0.0
            val selectedStatus = statusOptions[statusSpinner.selectedItemPosition]

            if (vehicleModel.isEmpty()) {
                Toast.makeText(this, "Введите модель автомобиля", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (vehicleNumber.isEmpty()) {
                Toast.makeText(this, "Введите госномер", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            dialog.dismiss()
            progressBar.visibility = View.VISIBLE

            lifecycleScope.launch {
                try {
                    val success = Database.addDriverToUser(selectedUserId, vehicleModel, vehicleNumber, vehicleCapacity, selectedStatus)
                    if (success) {
                        Toast.makeText(this@DriversManageActivity, "Водитель добавлен", Toast.LENGTH_SHORT).show()
                        loadDrivers()
                    } else {
                        Toast.makeText(this@DriversManageActivity, "Ошибка добавления", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@DriversManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    progressBar.visibility = View.GONE
                }
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showEditDriverDialog(driver: com.example.varfnik.data.DriverFullInfo) {
        val dialogView = LinearLayout(this)
        dialogView.orientation = LinearLayout.VERTICAL
        dialogView.setPadding(60, 40, 60, 20)

        // Информация о пользователе (только для чтения)
        val tvUserInfo = TextView(this).apply {
            text = "Пользователь: ${driver.lastName} ${driver.firstName} ${driver.middleName ?: ""}"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 16)
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        // Данные автомобиля
        val tvCarLabel = TextView(this).apply {
            text = "Данные автомобиля:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 8)
        }

        val etVehicleModel = EditText(this).apply {
            hint = "Модель автомобиля"
            setText(driver.vehicleModel)
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        val etVehicleNumber = EditText(this).apply {
            hint = "Госномер"
            setText(driver.vehicleNumber)
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        val etVehicleCapacity = EditText(this).apply {
            hint = "Грузоподъемность (т)"
            setText(driver.vehicleCapacity.toString())
            inputType = android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        // Статус
        val tvStatusLabel = TextView(this).apply {
            text = "Статус:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 16, 0, 8)
        }

        val statusSpinner = Spinner(this)
        val statusOptions = listOf("available", "offline", "busy", "on_way")
        val statusNames = listOf("Доступен", "Не в сети", "Занят", "В пути")
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusNames)
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        statusSpinner.adapter = statusAdapter

        val currentIndex = statusOptions.indexOf(driver.currentStatus)
        if (currentIndex >= 0) statusSpinner.setSelection(currentIndex)

        dialogView.addView(tvUserInfo)
        dialogView.addView(tvCarLabel)
        dialogView.addView(etVehicleModel)
        dialogView.addView(etVehicleNumber)
        dialogView.addView(etVehicleCapacity)
        dialogView.addView(tvStatusLabel)
        dialogView.addView(statusSpinner)

        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }

        val btnSave = Button(this).apply {
            text = "Сохранить"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setBackgroundColor(Color.parseColor("#4CAF50"))
            setTextColor(Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        val btnCancel = Button(this).apply {
            text = "Отмена"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setBackgroundColor(Color.parseColor("#F44336"))
            setTextColor(Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }

        buttonLayout.addView(btnSave)
        buttonLayout.addView(btnCancel)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Редактировать водителя")
            .setView(dialogView)
            .create()

        btnSave.setOnClickListener {
            val vehicleModel = etVehicleModel.text.toString().trim()
            val vehicleNumber = etVehicleNumber.text.toString().trim()
            val vehicleCapacity = etVehicleCapacity.text.toString().toDoubleOrNull() ?: 0.0
            val selectedStatus = statusOptions[statusSpinner.selectedItemPosition]

            if (vehicleModel.isEmpty()) {
                Toast.makeText(this, "Введите модель автомобиля", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (vehicleNumber.isEmpty()) {
                Toast.makeText(this, "Введите госномер", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            dialog.dismiss()
            progressBar.visibility = View.VISIBLE

            lifecycleScope.launch {
                try {
                    val success = Database.updateDriverInfo(driver.idDriver, vehicleModel, vehicleNumber, vehicleCapacity, selectedStatus)
                    if (success) {
                        Toast.makeText(this@DriversManageActivity, "Данные обновлены", Toast.LENGTH_SHORT).show()
                        loadDrivers()
                    } else {
                        Toast.makeText(this@DriversManageActivity, "Ошибка обновления", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@DriversManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    progressBar.visibility = View.GONE
                }
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun deleteDriver(driverId: Int, driverName: String) {
        AlertDialog.Builder(this)
            .setTitle("Удалить водителя")
            .setMessage("Вы уверены, что хотите удалить водителя $driverName?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    progressBar.visibility = View.VISIBLE
                    try {
                        val success = Database.deleteDriver(driverId)
                        if (success) {
                            Toast.makeText(this@DriversManageActivity, "Водитель удален", Toast.LENGTH_SHORT).show()
                            loadDrivers()
                        } else {
                            Toast.makeText(this@DriversManageActivity, "Ошибка удаления", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@DriversManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                    } finally {
                        progressBar.visibility = View.GONE
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun displayDrivers(drivers: List<com.example.varfnik.data.DriverFullInfo>) {
        driversContainer.removeAllViews()

        if (drivers.isEmpty()) {
            val tvNoData = TextView(this).apply {
                text = "Нет зарегистрированных водителей"
                textSize = 16f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 40, 0, 40)
                gravity = android.view.Gravity.CENTER
            }
            driversContainer.addView(tvNoData)
            return
        }

        drivers.forEach { driver ->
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

            val statusColor = when (driver.currentStatus) {
                "available" -> Color.parseColor("#4CAF50")
                "busy" -> Color.parseColor("#F44336")
                "offline" -> Color.parseColor("#9E9E9E")
                "on_way" -> Color.parseColor("#FF9800")
                else -> Color.parseColor("#666666")
            }

            val statusText = when (driver.currentStatus) {
                "available" -> "Доступен"
                "busy" -> "Занят"
                "offline" -> "Не в сети"
                "on_way" -> "В пути"
                else -> driver.currentStatus
            }

            val tvName = TextView(this).apply {
                text = "${driver.lastName} ${driver.firstName} ${driver.middleName ?: ""}"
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
                text = "Автомобиль: ${driver.vehicleModel}\n" +
                        "Номер: ${driver.vehicleNumber}\n" +
                        "Грузоподъемность: ${driver.vehicleCapacity} т\n" +
                        "Поездок: ${driver.totalTrips} | Выполнено: ${driver.completedTrips}\n" +
                        "Рейтинг: ${String.format("%.2f", driver.rating)}"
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

            val btnEdit = Button(this).apply {
                text = "Редактировать"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 8 }
                setBackgroundColor(Color.parseColor("#2196F3"))
                setTextColor(Color.WHITE)
                textSize = 12f
                setAllCaps(false)
                setOnClickListener { showEditDriverDialog(driver) }
            }

            val btnDelete = Button(this).apply {
                text = "Удалить"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setBackgroundColor(Color.parseColor("#F44336"))
                setTextColor(Color.WHITE)
                textSize = 12f
                setAllCaps(false)
                setOnClickListener { deleteDriver(driver.idDriver, "${driver.lastName} ${driver.firstName}") }
            }

            buttonLayout.addView(btnEdit)
            buttonLayout.addView(btnDelete)

            innerLayout.addView(tvName)
            innerLayout.addView(divider)
            innerLayout.addView(tvInfo)
            innerLayout.addView(statusLayout)
            innerLayout.addView(buttonLayout)

            card.addView(innerLayout)
            driversContainer.addView(card)
        }
    }

    // Вспомогательные методы для создания UI
    private fun createLabel(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 8)
        }
    }

    private fun createEditText(hint: String, prefill: String = ""): EditText {
        return EditText(this).apply {
            this.hint = hint
            setText(prefill)
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }
    }

    private fun createButton(text: String, colorHex: String): Button {
        return Button(this).apply {
            this.text = text
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setBackgroundColor(Color.parseColor(colorHex))
            setTextColor(Color.WHITE)
            textSize = 14f
            setAllCaps(false)
        }
    }

    private fun createButtonLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}