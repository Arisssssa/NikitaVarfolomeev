package com.example.varfnik.ui.warehouse

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.data.InvoiceFullInfo
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class WarehouseActivity : AppCompatActivity() {

    private lateinit var tvGreeting: TextView
    private lateinit var tvStats: TextView
    private lateinit var spinnerStatusFilter: Spinner
    private lateinit var etSearch: EditText
    private lateinit var btnSearch: Button
    private lateinit var btnRefresh: Button
    private lateinit var btnReportChart: Button
    private lateinit var invoicesContainer: LinearLayout
    private lateinit var progressBar: ProgressBar

    private val userId by lazy { intent.getIntExtra("user_id", 0) }
    private val userName by lazy { intent.getStringExtra("user_name") ?: "Кладовщик" }
    private val userRole by lazy { intent.getStringExtra("user_role") ?: "WAREHOUSE_WORKER" }

    private var workerId: Int = 0
    private var allInvoices = listOf<InvoiceFullInfo>()
    private var filteredInvoices = listOf<InvoiceFullInfo>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_warehouse)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Кладовщик: $userName"

        initViews()
        setupStatusFilter()
        setupSearch()

        lifecycleScope.launch {
            try {
                workerId = Database.getWorkerIdByUserId(userId)
                loadInvoices()
            } catch (e: Exception) {
                Toast.makeText(this@WarehouseActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        btnRefresh.setOnClickListener {
            loadInvoices()
        }

        btnReportChart.setOnClickListener {
            startActivity(Intent(this, WarehouseReportActivity::class.java))
        }
    }

    private fun initViews() {
        tvGreeting = findViewById(R.id.tvGreeting)
        tvStats = findViewById(R.id.tvStats)
        spinnerStatusFilter = findViewById(R.id.spinnerStatusFilter)
        etSearch = findViewById(R.id.etSearch)
        btnSearch = findViewById(R.id.btnSearch)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnReportChart = findViewById(R.id.btnReportChart)
        invoicesContainer = findViewById(R.id.invoicesContainer)
        progressBar = findViewById(R.id.progressBar)

        tvGreeting.text = "Добро пожаловать, $userName!"
    }

    private fun setupStatusFilter() {
        val statuses = listOf("Все", "Ожидает загрузки", "Загружен", "В пути", "Завершен")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statuses)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerStatusFilter.adapter = adapter

        spinnerStatusFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                filterInvoices()
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupSearch() {
        btnSearch.setOnClickListener {
            filterInvoices()
        }
    }

    private fun filterInvoices() {
        val query = etSearch.text.toString().trim().lowercase()
        val statusPosition = spinnerStatusFilter.selectedItemPosition

        filteredInvoices = allInvoices.filter { invoice ->
            val matchSearch = if (query.isEmpty()) {
                true
            } else {
                invoice.invoiceNumber.lowercase().contains(query) ||
                        invoice.routeNumber.lowercase().contains(query) ||
                        invoice.startAddress.lowercase().contains(query) ||
                        invoice.endAddress.lowercase().contains(query)
            }

            val matchStatus = when (statusPosition) {
                0 -> true
                1 -> !invoice.cargoLoaded && invoice.status != "in_progress" && invoice.status != "completed"
                2 -> invoice.cargoLoaded && invoice.status != "in_progress" && invoice.status != "completed"
                3 -> invoice.status == "in_progress"
                4 -> invoice.status == "completed"
                else -> true
            }

            matchSearch && matchStatus
        }

        displayInvoices(filteredInvoices)
        updateStats()
    }

    private fun loadInvoices() {
        progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                allInvoices = Database.getAllInvoicesWithStatus()
                filterInvoices()
                updateStats()
            } catch (e: Exception) {
                Toast.makeText(this@WarehouseActivity, "Ошибка загрузки: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun updateStats() {
        val total = allInvoices.size
        val pending = allInvoices.count { !it.cargoLoaded && it.status != "completed" && it.status != "in_progress" }
        val loaded = allInvoices.count { it.cargoLoaded && it.status != "completed" && it.status != "in_progress" }
        val inProgress = allInvoices.count { it.status == "in_progress" }
        val completed = allInvoices.count { it.status == "completed" }

        tvStats.text = buildString {
            appendLine("СТАТИСТИКА")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Всего накладных: $total")
            appendLine("Ожидают загрузки: $pending")
            appendLine("Загружено: $loaded")
            appendLine("В пути: $inProgress")
            appendLine("Завершено: $completed")
        }
    }

    private fun showLoadCargoDialog(invoice: InvoiceFullInfo) {
        val dialogView = LinearLayout(this)
        dialogView.orientation = LinearLayout.VERTICAL
        dialogView.setPadding(60, 40, 60, 20)

        val tvInfo = TextView(this).apply {
            text = "Накладная: ${invoice.invoiceNumber}\n" +
                    "Маршрут: ${invoice.routeNumber}\n" +
                    "Откуда: ${invoice.startAddress}\n" +
                    "Куда: ${invoice.endAddress}\n" +
                    "Груз: ${invoice.cargoWeight} т\n" +
                    "Сумма: ${String.format("%.0f", invoice.rewardAmount)} руб"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 20)
        }

        val tvNotesLabel = TextView(this).apply {
            text = "Примечания:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 8)
        }

        val etNotes = EditText(this).apply {
            hint = "Введите примечания (опционально)"
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        dialogView.addView(tvInfo)
        dialogView.addView(tvNotesLabel)
        dialogView.addView(etNotes)

        val buttonLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
        }

        val btnConfirm = Button(this).apply {
            text = "Подтвердить загрузку"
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

        buttonLayout.addView(btnConfirm)
        buttonLayout.addView(btnCancel)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Загрузка товара")
            .setView(dialogView)
            .create()

        btnConfirm.setOnClickListener {
            val notes = etNotes.text.toString().trim()
            dialog.dismiss()

            progressBar.visibility = View.VISIBLE
            lifecycleScope.launch {
                try {
                    val success = Database.updateInvoiceCargoLoaded(invoice.idInvoice, workerId, notes)
                    if (success) {
                        Toast.makeText(this@WarehouseActivity, "Груз загружен!", Toast.LENGTH_LONG).show()
                        loadInvoices()
                    } else {
                        Toast.makeText(this@WarehouseActivity, "Ошибка загрузки", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@WarehouseActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    progressBar.visibility = View.GONE
                }
            }
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun showInvoiceDetails(invoice: InvoiceFullInfo) {
        val statusText = when {
            invoice.cargoLoaded && invoice.status == "pending" -> "Загружен, ожидает отправки"
            !invoice.cargoLoaded && invoice.status == "pending" -> "Ожидает загрузки"
            invoice.status == "in_progress" -> "В пути"
            invoice.status == "completed" -> "Завершен"
            else -> "Неизвестно"
        }

        val message = buildString {
            appendLine("ДЕТАЛИ НАКЛАДНОЙ")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Номер: ${invoice.invoiceNumber}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Маршрут: ${invoice.routeNumber}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Отправление:")
            appendLine("   ${invoice.startAddress}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Назначение:")
            appendLine("   ${invoice.endAddress}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Вес груза: ${invoice.cargoWeight} т")
            appendLine("Сумма: ${String.format("%.0f", invoice.rewardAmount)} руб")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Статус: $statusText")
            if (invoice.loadedByName != null) {
                appendLine("Загрузил: ${invoice.loadedByName}")
            }
            if (invoice.loadedAt != null) {
                appendLine("Время загрузки: ${invoice.loadedAt}")
            }
            if (invoice.notes != null && invoice.notes.isNotEmpty()) {
                appendLine("━━━━━━━━━━━━━━━━━━━━")
                appendLine("Примечания: ${invoice.notes}")
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Информация о накладной")
            .setMessage(message)
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun displayInvoices(invoices: List<InvoiceFullInfo>) {
        invoicesContainer.removeAllViews()

        if (invoices.isEmpty()) {
            val tvNoData = TextView(this).apply {
                text = "Нет накладных"
                textSize = 16f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 40, 0, 40)
                gravity = android.view.Gravity.CENTER
            }
            invoicesContainer.addView(tvNoData)
            return
        }

        invoices.forEach { invoice ->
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

            val statusColor = when {
                invoice.cargoLoaded && invoice.status != "in_progress" && invoice.status != "completed" -> Color.parseColor("#4CAF50")
                !invoice.cargoLoaded && invoice.status != "in_progress" && invoice.status != "completed" -> Color.parseColor("#FF9800")
                invoice.status == "in_progress" -> Color.parseColor("#2196F3")
                invoice.status == "completed" -> Color.parseColor("#9E9E9E")
                else -> Color.parseColor("#666666")
            }

            val statusText = when {
                invoice.cargoLoaded && invoice.status != "in_progress" && invoice.status != "completed" -> "Загружен"
                !invoice.cargoLoaded && invoice.status != "in_progress" && invoice.status != "completed" -> "Ожидает загрузки"
                invoice.status == "in_progress" -> "В пути"
                invoice.status == "completed" -> "Завершен"
                else -> "Неизвестно"
            }

            val tvInvoiceNumber = TextView(this).apply {
                text = "Накладная ${invoice.invoiceNumber}"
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

            val tvRouteInfo = TextView(this).apply {
                text = "Маршрут: ${invoice.routeNumber}\n" +
                        "Откуда: ${invoice.startAddress}\n" +
                        "Куда: ${invoice.endAddress}"
                textSize = 13f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 0, 0, 8)
            }

            val tvCargoInfo = TextView(this).apply {
                text = "Груз: ${invoice.cargoWeight} т | Сумма: ${String.format("%.0f", invoice.rewardAmount)} руб"
                textSize = 13f
                setTextColor(Color.parseColor("#666666"))
                setPadding(0, 0, 0, 12)
            }

            val statusLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 12)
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
                ).apply { topMargin = 8 }
            }

            val btnLoad = Button(this).apply {
                text = "Загрузить груз"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 8 }
                setBackgroundColor(Color.parseColor("#4CAF50"))
                setTextColor(Color.WHITE)
                textSize = 12f
                setAllCaps(false)
                visibility = if (!invoice.cargoLoaded && invoice.status != "in_progress" && invoice.status != "completed") View.VISIBLE else View.GONE
                setOnClickListener { showLoadCargoDialog(invoice) }
            }

            val btnDetails = Button(this).apply {
                text = "Детали"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setBackgroundColor(Color.parseColor("#2196F3"))
                setTextColor(Color.WHITE)
                textSize = 12f
                setAllCaps(false)
                setOnClickListener { showInvoiceDetails(invoice) }
            }

            buttonLayout.addView(btnLoad)
            buttonLayout.addView(btnDetails)

            innerLayout.addView(tvInvoiceNumber)
            innerLayout.addView(divider)
            innerLayout.addView(tvRouteInfo)
            innerLayout.addView(tvCargoInfo)
            innerLayout.addView(statusLayout)
            innerLayout.addView(buttonLayout)

            card.addView(innerLayout)
            invoicesContainer.addView(card)
        }
    }
}