package com.example.varfnik.ui.logist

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
import kotlinx.coroutines.launch

class InvoicesManageActivity : AppCompatActivity() {

    private lateinit var invoicesContainer: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var btnAddInvoice: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_invoices_manage)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Управление накладными"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        invoicesContainer = findViewById(R.id.invoicesContainer)
        progressBar = findViewById(R.id.progressBar)
        btnAddInvoice = findViewById(R.id.btnAddInvoice)

        btnAddInvoice.setOnClickListener {
            showAddInvoiceDialog()
        }

        loadInvoices()
    }

    private fun loadInvoices() {
        progressBar.visibility = android.view.View.VISIBLE
        lifecycleScope.launch {
            try {
                val invoices = Database.getAllInvoices()
                displayInvoices(invoices)
            } catch (e: Exception) {
                Toast.makeText(this@InvoicesManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = android.view.View.GONE
            }
        }
    }

    private fun showAddInvoiceDialog() {
        val dialogView = LinearLayout(this)
        dialogView.orientation = LinearLayout.VERTICAL
        dialogView.setPadding(60, 40, 60, 20)

        // Поле для номера накладной
        val tvNumberLabel = TextView(this).apply {
            text = "Номер накладной:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 0, 0, 8)
        }
        val etInvoiceNumber = EditText(this).apply {
            hint = "INV-YYYYMMDD-XXX"
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        // Выбор маршрута
        val tvRouteLabel = TextView(this).apply {
            text = "Выберите маршрут:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 16, 0, 8)
        }

        val routes = mutableListOf<Pair<Int, String>>()
        val spinner = Spinner(this)

        lifecycleScope.launch {
            try {
                val allRoutes = Database.getRoutesByLogist(1) // Для логиста с id=1
                routes.clear()
                routes.addAll(allRoutes.map { Pair(it.idRoute, "${it.routeNumber} - ${it.startAddress} -> ${it.endAddress}") })
                val adapter = ArrayAdapter(this@InvoicesManageActivity, android.R.layout.simple_spinner_item, routes.map { it.second })
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinner.adapter = adapter
            } catch (e: Exception) {
                Toast.makeText(this@InvoicesManageActivity, "Ошибка загрузки маршрутов", Toast.LENGTH_SHORT).show()
            }
        }

        // Статус загрузки
        val tvStatusLabel = TextView(this).apply {
            text = "Статус загрузки:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 16, 0, 8)
        }

        val statusSpinner = Spinner(this)
        val statusOptions = listOf("Загружен", "Не загружен")
        val statusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusOptions)
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        statusSpinner.adapter = statusAdapter

        // Примечания
        val tvNotesLabel = TextView(this).apply {
            text = "Примечания:"
            textSize = 14f
            setTextColor(Color.parseColor("#333333"))
            setPadding(0, 16, 0, 8)
        }
        val etNotes = EditText(this).apply {
            hint = "Дополнительная информация"
            setPadding(20, 12, 20, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#CCCCCC"))
                cornerRadius = 8f
            }
        }

        dialogView.addView(tvNumberLabel)
        dialogView.addView(etInvoiceNumber)
        dialogView.addView(tvRouteLabel)
        dialogView.addView(spinner)
        dialogView.addView(tvStatusLabel)
        dialogView.addView(statusSpinner)
        dialogView.addView(tvNotesLabel)
        dialogView.addView(etNotes)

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
        }

        val btnCancel = Button(this).apply {
            text = "Отмена"
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setBackgroundColor(Color.parseColor("#F44336"))
            setTextColor(Color.WHITE)
        }

        buttonLayout.addView(btnSave)
        buttonLayout.addView(btnCancel)
        dialogView.addView(buttonLayout)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Добавить накладную")
            .setView(dialogView)
            .create()

        btnSave.setOnClickListener {
            val invoiceNumber = etInvoiceNumber.text.toString().trim()
            val selectedPosition = spinner.selectedItemPosition
            val selectedStatus = statusSpinner.selectedItemPosition
            val notes = etNotes.text.toString().trim()

            if (invoiceNumber.isEmpty()) {
                Toast.makeText(this, "Введите номер накладной", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedPosition < 0 || selectedPosition >= routes.size) {
                Toast.makeText(this, "Выберите маршрут", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedRouteId = routes[selectedPosition].first
            val cargoLoaded = selectedStatus == 0

            dialog.dismiss()

            lifecycleScope.launch {
                progressBar.visibility = android.view.View.VISIBLE
                try {
                    val success = Database.createInvoice(invoiceNumber, selectedRouteId, cargoLoaded, notes)
                    if (success) {
                        Toast.makeText(this@InvoicesManageActivity, "Накладная добавлена", Toast.LENGTH_SHORT).show()
                        loadInvoices()
                    } else {
                        Toast.makeText(this@InvoicesManageActivity, "Ошибка добавления", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@InvoicesManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                } finally {
                    progressBar.visibility = android.view.View.GONE
                }
            }
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun deleteInvoice(invoiceId: Int, invoiceNumber: String) {
        AlertDialog.Builder(this)
            .setTitle("Удалить накладную")
            .setMessage("Вы уверены, что хотите удалить накладную $invoiceNumber?")
            .setPositiveButton("Удалить") { _, _ ->
                lifecycleScope.launch {
                    progressBar.visibility = android.view.View.VISIBLE
                    try {
                        val success = Database.deleteInvoice(invoiceId)
                        if (success) {
                            Toast.makeText(this@InvoicesManageActivity, "Накладная удалена", Toast.LENGTH_SHORT).show()
                            loadInvoices()
                        } else {
                            Toast.makeText(this@InvoicesManageActivity, "Ошибка удаления", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this@InvoicesManageActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                    } finally {
                        progressBar.visibility = android.view.View.GONE
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun displayInvoices(invoices: List<com.example.varfnik.data.InvoiceFullInfo>) {
        invoicesContainer.removeAllViews()

        if (invoices.isEmpty()) {
            val tvNoData = TextView(this).apply {
                text = "Нет созданных накладных"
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

            val cargoLoadedColor = if (invoice.cargoLoaded) Color.parseColor("#4CAF50") else Color.parseColor("#F44336")
            val cargoLoadedText = if (invoice.cargoLoaded) "Загружен" else "Не загружен"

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
                setPadding(0, 0, 0, 12)
            }

            val statusDot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(10, 10).apply {
                    marginEnd = 8
                }
                setBackgroundColor(cargoLoadedColor)
            }

            val tvStatus = TextView(this).apply {
                text = "Статус загрузки: $cargoLoadedText"
                textSize = 12f
                setTextColor(cargoLoadedColor)
            }

            statusLayout.addView(statusDot)
            statusLayout.addView(tvStatus)

            if (invoice.loadedByName != null) {
                val tvLoadedBy = TextView(this).apply {
                    text = "Загрузил: ${invoice.loadedByName}"
                    textSize = 12f
                    setTextColor(Color.parseColor("#666666"))
                    setPadding(0, 0, 0, 8)
                }
                innerLayout.addView(tvLoadedBy)
            }

            if (invoice.notes != null && invoice.notes.isNotEmpty()) {
                val tvNotes = TextView(this).apply {
                    text = "Примечания: ${invoice.notes}"
                    textSize = 12f
                    setTextColor(Color.parseColor("#888888"))
                    setPadding(0, 0, 0, 8)
                }
                innerLayout.addView(tvNotes)
            }

            val btnDelete = Button(this).apply {
                text = "Удалить"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setBackgroundColor(Color.parseColor("#F44336"))
                setTextColor(Color.WHITE)
                textSize = 13f
                setAllCaps(false)
                setOnClickListener {
                    deleteInvoice(invoice.idInvoice, invoice.invoiceNumber)
                }
            }

            innerLayout.addView(tvInvoiceNumber)
            innerLayout.addView(divider)
            innerLayout.addView(tvRouteInfo)
            innerLayout.addView(tvCargoInfo)
            innerLayout.addView(statusLayout)
            innerLayout.addView(btnDelete)

            card.addView(innerLayout)
            invoicesContainer.addView(card)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}