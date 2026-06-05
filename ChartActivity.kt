package com.example.myapplicationexpensetracker

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.*
import kotlin.collections.ArrayList

class ChartActivity : AppCompatActivity() {

    private lateinit var pieChart: PieChart
    private lateinit var monthSpinner: Spinner
    private lateinit var totalExpenseTxt: TextView
    private var expenseList = ArrayList<Expense>()
    private var selectedMonth = "All"
    private var selectedCurrency = "$"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chart)

        pieChart = findViewById(R.id.pieChart)
        monthSpinner = findViewById(R.id.monthSpinner)
        totalExpenseTxt = findViewById(R.id.totalExpenseTxt)

        loadData()
        setupMonthSpinner()
    }

    private fun loadData() {
        val sp = getSharedPreferences("ExpenseApp", MODE_PRIVATE)
        selectedCurrency = sp.getString("currency", "$") ?: "$"
        val json = sp.getString("data", null)
        val type = object : TypeToken<ArrayList<Expense>>() {}.type
        expenseList = Gson().fromJson(json, type) ?: ArrayList()
        updateChart()
    }

    private fun setupMonthSpinner() {
        val months = arrayOf("All", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, months)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        monthSpinner.adapter = adapter

        val calendar = Calendar.getInstance()
        val currentMonthIndex = calendar.get(Calendar.MONTH) + 1
        monthSpinner.setSelection(currentMonthIndex)

        monthSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedMonth = months[position]
                updateChart()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun updateChart() {
        val filteredList = expenseList.filter { 
            !it.category.equals("Salary", ignoreCase = true) && 
            !it.category.equals("Income", ignoreCase = true) &&
            (selectedMonth == "All" || isSameMonthStrict(it.date, selectedMonth))
        }

        val categoryMap = mutableMapOf<String, Double>()
        var totalAmount = 0.0
        for (expense in filteredList) {
            categoryMap[expense.category] = categoryMap.getOrDefault(expense.category, 0.0) + expense.amount
            totalAmount += expense.amount
        }

        totalExpenseTxt.text = "Total Spending: $selectedCurrency${String.format("%.2f", totalAmount)}"

        val entries = ArrayList<PieEntry>()
        for ((category, total) in categoryMap) {
            // Include both category name and specific amount in the entry label
            entries.add(PieEntry(total.toFloat(), category))
        }

        if (entries.isEmpty()) {
            pieChart.clear()
            pieChart.setNoDataText("No records found for $selectedMonth")
            pieChart.invalidate()
            return
        }

        val dataSet = PieDataSet(entries, "")
        dataSet.colors = ColorTemplate.COLORFUL_COLORS.toList()
        dataSet.valueTextColor = Color.WHITE
        dataSet.valueTextSize = 14f
        dataSet.sliceSpace = 3f
        
        // Formatter to show amount on the chart slices
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                return "$selectedCurrency${String.format("%.2f", value)}"
            }
        }

        val data = PieData(dataSet)
        pieChart.data = data
        pieChart.description.isEnabled = false
        pieChart.centerText = "Spending\nAnalysis"
        pieChart.setCenterTextSize(16f)
        pieChart.holeRadius = 45f
        pieChart.transparentCircleRadius = 50f
        
        pieChart.legend.isEnabled = true
        pieChart.legend.isWordWrapEnabled = true
        pieChart.legend.textSize = 12f
        pieChart.setDrawEntryLabels(true) // Show category names on slices
        pieChart.setEntryLabelColor(Color.BLACK)
        pieChart.setEntryLabelTextSize(11f)

        pieChart.animateY(1000)
        pieChart.invalidate()
    }

    private fun isSameMonthStrict(dateStr: String, monthName: String): Boolean {
        val months = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        val targetMonthIdx = months.indexOf(monthName)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()

        val parts = dateStr.split("/")
        if (parts.size == 3) {
            val monthPart = parts[1].toIntOrNull() ?: 0
            val yearPart = parts[2]
            return (monthPart - 1) == targetMonthIdx && yearPart == currentYear
        }
        return false
    }
}
