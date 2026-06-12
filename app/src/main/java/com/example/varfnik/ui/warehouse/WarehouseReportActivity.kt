package com.example.varfnik.ui.warehouse

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.varfnik.R
import com.example.varfnik.data.Database
import com.example.varfnik.data.ReportData
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import kotlinx.coroutines.launch

class WarehouseReportActivity : AppCompatActivity() {

    private lateinit var spinnerPeriod: Spinner
    private lateinit var btnLoadReport: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var scrollView: ScrollView
    private lateinit var tvTotalWeight: TextView
    private lateinit var tvTotalInvoices: TextView
    private lateinit var tvAvgLoadTime: TextView
    private lateinit var tvPeriod: TextView
    private lateinit var pieChart: PieChart
    private lateinit var barChart: BarChart

    private var currentPeriod = "month"
    private val periodNames = mapOf(
        "week" to "за неделю",
        "month" to "за месяц",
        "quarter" to "за квартал",
        "year" to "за год",
        "all" to "за все время"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_warehouse_report)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Отчетная статистика"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        initViews()
        setupPeriodSpinner()
        setupCharts()

        btnLoadReport.setOnClickListener {
            loadReportData()
        }

        loadReportData()
    }

    private fun initViews() {
        spinnerPeriod = findViewById(R.id.spinnerPeriod)
        btnLoadReport = findViewById(R.id.btnLoadReport)
        progressBar = findViewById(R.id.progressBar)
        scrollView = findViewById(R.id.scrollView)
        tvTotalWeight = findViewById(R.id.tvTotalWeight)
        tvTotalInvoices = findViewById(R.id.tvTotalInvoices)
        tvAvgLoadTime = findViewById(R.id.tvAvgLoadTime)
        tvPeriod = findViewById(R.id.tvPeriod)
        pieChart = findViewById(R.id.pieChart)
        barChart = findViewById(R.id.barChart)
    }

    private fun setupPeriodSpinner() {
        val periods = listOf("За неделю", "За месяц", "За квартал", "За год", "За все время")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, periods)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPeriod.adapter = adapter

        spinnerPeriod.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                currentPeriod = when (position) {
                    0 -> "week"
                    1 -> "month"
                    2 -> "quarter"
                    3 -> "year"
                    4 -> "all"
                    else -> "month"
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun setupCharts() {
        // Настройка круговой диаграммы
        pieChart.setUsePercentValues(true)
        pieChart.description.isEnabled = false
        pieChart.setExtraOffsets(5f, 10f, 5f, 5f)
        pieChart.dragDecelerationFrictionCoef = 0.95f
        pieChart.isDrawHoleEnabled = true
        pieChart.setHoleColor(Color.WHITE)
        pieChart.setTransparentCircleColor(Color.WHITE)
        pieChart.setTransparentCircleAlpha(110)
        pieChart.holeRadius = 58f
        pieChart.setDrawCenterText(true)
        pieChart.centerText = "Статус\nнакладных"
        pieChart.setCenterTextSize(12f)
        pieChart.legend.isEnabled = true
        pieChart.legend.textSize = 12f

        // Настройка столбчатой диаграммы
        barChart.description.isEnabled = false
        barChart.setDrawGridBackground(false)
        barChart.setDrawBarShadow(false)
        barChart.setDrawValueAboveBar(true)
        barChart.setPinchZoom(false)
        barChart.legend.isEnabled = true
        barChart.legend.textSize = 12f
        barChart.xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
        barChart.xAxis.setDrawGridLines(false)
        barChart.xAxis.textSize = 11f
        barChart.axisLeft.setDrawGridLines(true)
        barChart.axisRight.isEnabled = false
        barChart.axisLeft.textSize = 12f
    }

    private fun loadReportData() {
        progressBar.visibility = View.VISIBLE
        scrollView.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val reportData = Database.getWarehouseReport(currentPeriod)
                updateStats(reportData)
                updatePieChart(reportData)
                updateBarChart(reportData)
                tvPeriod.text = "Отчет ${periodNames[currentPeriod] ?: ""}"
                scrollView.visibility = View.VISIBLE
            } catch (e: Exception) {
                Toast.makeText(this@WarehouseReportActivity, "Ошибка загрузки: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun updateStats(reportData: ReportData) {
        tvTotalWeight.text = String.format("%.1f т", reportData.totalWeight)
        tvTotalInvoices.text = reportData.totalInvoices.toString()

        val avgTime = when {
            reportData.avgLoadTimeHours > 1 -> "${String.format("%.1f", reportData.avgLoadTimeHours)} ч"
            reportData.avgLoadTimeMinutes > 0 -> "${String.format("%.0f", reportData.avgLoadTimeMinutes)} мин"
            else -> "< 1 мин"
        }
        tvAvgLoadTime.text = avgTime
    }

    private fun updatePieChart(reportData: ReportData) {
        val entries = ArrayList<PieEntry>()
        val colors = ArrayList<Int>()

        if (reportData.pendingCount > 0) {
            entries.add(PieEntry(reportData.pendingCount.toFloat(), "Ожидают загрузки"))
            colors.add(Color.parseColor("#FF9800"))
        }
        if (reportData.loadedCount > 0) {
            entries.add(PieEntry(reportData.loadedCount.toFloat(), "Загружены"))
            colors.add(Color.parseColor("#4CAF50"))
        }
        if (reportData.inProgressCount > 0) {
            entries.add(PieEntry(reportData.inProgressCount.toFloat(), "В пути"))
            colors.add(Color.parseColor("#2196F3"))
        }
        if (reportData.completedCount > 0) {
            entries.add(PieEntry(reportData.completedCount.toFloat(), "Завершены"))
            colors.add(Color.parseColor("#9E9E9E"))
        }

        if (entries.isEmpty()) {
            pieChart.clear()
            pieChart.setNoDataText("Нет данных")
            pieChart.invalidate()
            return
        }

        val dataSet = PieDataSet(entries, "Статус накладных")
        dataSet.colors = colors
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.WHITE
        dataSet.setDrawIcons(false)
        dataSet.sliceSpace = 3f
        dataSet.selectionShift = 5f

        val data = PieData(dataSet)
        data.setValueFormatter(PercentFormatter(pieChart))
        data.setValueTextSize(11f)
        data.setValueTextColor(Color.WHITE)

        pieChart.data = data
        pieChart.invalidate()
    }

    private fun updateBarChart(reportData: ReportData) {
        val entries = ArrayList<BarEntry>()
        val labels = ArrayList<String>()

        reportData.monthlyStats.forEachIndexed { index, stat ->
            entries.add(BarEntry(index.toFloat(), stat.count.toFloat()))
            labels.add(stat.monthName)
        }

        if (entries.isEmpty()) {
            barChart.clear()
            barChart.setNoDataText("Нет данных")
            barChart.invalidate()
            return
        }

        val dataSet = BarDataSet(entries, "Количество накладных")
        dataSet.setColors(Color.parseColor("#2196F3"))
        dataSet.valueTextSize = 12f
        dataSet.valueTextColor = Color.BLACK
        dataSet.setDrawIcons(false)

        val barData = BarData(dataSet)
        barData.barWidth = 0.7f

        barChart.data = barData
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        barChart.xAxis.labelRotationAngle = -45f
        barChart.xAxis.granularity = 1f
        barChart.axisLeft.axisMinimum = 0f
        barChart.invalidate()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}