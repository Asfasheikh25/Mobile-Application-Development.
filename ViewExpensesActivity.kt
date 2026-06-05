package com.example.myapplicationexpensetracker

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashMap

class ViewExpensesActivity : AppCompatActivity() {

    private var expenseList = ArrayList<Expense>()
    private var filteredList = ArrayList<Expense>()
    private lateinit var listView: ListView
    private lateinit var monthFilterSpinner: Spinner
    private lateinit var totalAmountTxt: TextView
    private lateinit var txtTotalSavings: TextView
    private lateinit var txtRemaining: TextView
    private lateinit var btnClearHistory: Button
    
    private var selectedMonth = "All"
    private var totalIncome: Double = 0.0
    private var savingGoal: Double = 0.0
    private var selectedCurrency: String = "$"
    private var catBudgets = HashMap<String, Double>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_expenses)

        // Initialize UI
        listView = findViewById(R.id.listView)
        monthFilterSpinner = findViewById(R.id.monthFilterSpinner)
        totalAmountTxt = findViewById(R.id.totalAmountTxt)
        txtTotalSavings = findViewById(R.id.txtTotalSavings)
        txtRemaining = findViewById(R.id.txtRemaining)
        btnClearHistory = findViewById(R.id.btnClearHistory)
        
        loadData()
        setupMonthSpinner()

        listView.setOnItemClickListener { _, _, position, _ -> showEditDialog(position) }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            showDeleteDialog(position)
            true
        }

        btnClearHistory.setOnClickListener { showClearHistoryDialog() }
        totalAmountTxt.setOnClickListener { showCategorySummary() }
    }

    private fun loadData() {
        val sp = getSharedPreferences("ExpenseApp", MODE_PRIVATE)
        totalIncome = sp.getFloat("income", 0.0f).toDouble()
        savingGoal = sp.getFloat("goal", 0.0f).toDouble()
        selectedCurrency = sp.getString("currency", "$") ?: "$"
        
        val json = sp.getString("data", null)
        val type = object : TypeToken<ArrayList<Expense>>() {}.type
        expenseList = Gson().fromJson(json, type) ?: ArrayList()
        
        val budgetJson = sp.getString("budgets", null)
        val budgetType = object : TypeToken<HashMap<String, Double>>() {}.type
        catBudgets = Gson().fromJson(budgetJson, budgetType) ?: HashMap()
        
        updateDisplayList()
    }

    private fun setupMonthSpinner() {
        val months = arrayOf("All", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, months)
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        monthFilterSpinner.adapter = spinnerAdapter

        val calendar = Calendar.getInstance()
        val currentMonthName = SimpleDateFormat("MMMM", Locale.US).format(calendar.time)
        val currentMonthPos = months.indexOf(currentMonthName)

        monthFilterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedMonth = months[position]
                updateDisplayList()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        if (currentMonthPos != -1) {
            monthFilterSpinner.setSelection(currentMonthPos)
            selectedMonth = months[currentMonthPos]
        }
    }

    private fun updateDisplayList() {
        filteredList.clear()
        if (selectedMonth == "All") {
            filteredList.addAll(expenseList)
        } else {
            expenseList.forEach { 
                if (isSameMonthStrict(it.date, selectedMonth)) {
                    filteredList.add(it)
                }
            }
        }

        val customAdapter = object : ArrayAdapter<Expense>(this, R.layout.item_expense, filteredList) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_expense, parent, false)
                val item = getItem(position)!!
                
                view.findViewById<TextView>(R.id.txtCategory).text = item.category
                view.findViewById<TextView>(R.id.txtAmount).text = String.format(Locale.US, "%s%.2f", selectedCurrency, item.amount)
                view.findViewById<TextView>(R.id.txtDateNote).text = "${item.date} • ${item.note}"
                
                val imgIcon = view.findViewById<ImageView>(R.id.imgIcon)
                val cat = item.category.lowercase()
                when {
                    cat.contains("food") -> imgIcon.setImageResource(android.R.drawable.ic_menu_today)
                    cat.contains("rent") -> imgIcon.setImageResource(android.R.drawable.ic_menu_view)
                    cat.contains("saving") -> imgIcon.setImageResource(android.R.drawable.ic_menu_save)
                    cat.contains("salary") || cat.contains("income") -> imgIcon.setImageResource(android.R.drawable.ic_input_add)
                    else -> imgIcon.setImageResource(android.R.drawable.ic_menu_edit)
                }
                
                return view
            }
        }
        listView.adapter = customAdapter
        
        val monthSpent = filteredList.filter { 
            !it.category.equals("Salary", ignoreCase = true) && 
            !it.category.equals("Income", ignoreCase = true) &&
            !it.category.contains("saving", true)
        }.sumOf { it.amount }
        
        val monthSavings = filteredList.filter { it.category.contains("saving", true) }.sumOf { it.amount }
        
        val totalSpentAll = expenseList.filter { 
            !it.category.equals("Salary", ignoreCase = true) && 
            !it.category.equals("Income", ignoreCase = true) 
        }.sumOf { it.amount }
        
        val balance = (totalIncome - totalSpentAll).coerceAtLeast(0.0)

        totalAmountTxt.text = String.format(Locale.US, "%s%.2f", selectedCurrency, monthSpent)
        txtTotalSavings.text = String.format(Locale.US, "%s%.2f", selectedCurrency, monthSavings)
        txtRemaining.text = String.format(Locale.US, "%s%.2f", selectedCurrency, balance)
        
        txtRemaining.setTextColor(ContextCompat.getColor(this, android.R.color.black))
    }

    private fun isSameMonthStrict(dateStr: String, monthName: String): Boolean {
        val months = arrayOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
        val targetMonthIdx = months.indexOf(monthName)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()
        val parts = dateStr.split("/")
        if (parts.size == 3) {
            val m = parts[1].toIntOrNull() ?: 0
            val y = parts[2]
            return (m - 1) == targetMonthIdx && y == currentYear
        }
        return false
    }

    private fun showClearHistoryDialog() {
        AlertDialog.Builder(this)
            .setTitle("Clear History")
            .setMessage("Are you sure you want to delete records for $selectedMonth?")
            .setPositiveButton("Clear") { _, _ ->
                if (selectedMonth == "All") expenseList.clear()
                else expenseList.removeAll { isSameMonthStrict(it.date, selectedMonth) }
                saveData()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCategorySummary() {
        if (filteredList.isEmpty()) return
        val categoryMap = mutableMapOf<String, Double>()
        for (expense in filteredList) {
            categoryMap[expense.category] = categoryMap.getOrDefault(expense.category, 0.0) + expense.amount
        }
        val summary = StringBuilder("Breakdown for $selectedMonth:\n\n")
        categoryMap.forEach { (cat, total) -> summary.append("$cat: $selectedCurrency${String.format(Locale.US, "%.2f", total)}\n") }
        AlertDialog.Builder(this).setTitle("Summary").setMessage(summary.toString()).setPositiveButton("OK", null).show()
    }

    private fun showEditDialog(position: Int) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_expense, null)
        val editAmount = dialogView.findViewById<EditText>(R.id.editAmount)
        val editCategory = dialogView.findViewById<EditText>(R.id.editCategory)
        val editDate = dialogView.findViewById<EditText>(R.id.editDate)
        val editNote = dialogView.findViewById<EditText>(R.id.editNote)

        val expense = filteredList[position]
        editAmount.setText(expense.amount.toString())
        editCategory.setText(expense.category)
        editDate.setText(expense.date)
        editNote.setText(expense.note)
        
        editDate.inputType = InputType.TYPE_NULL
        editDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                editDate.setText(String.format(Locale.US, "%02d/%02d/%d", day, month + 1, year))
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        AlertDialog.Builder(this).setTitle("Update").setView(dialogView).setPositiveButton("Save") { _, _ ->
            val amt = editAmount.text.toString().toDoubleOrNull() ?: 0.0
            val cat = editCategory.text.toString()
            val originalIndex = expenseList.indexOfFirst { it === expense }
            if (originalIndex != -1) {
                expenseList[originalIndex] = Expense(amt, cat, editDate.text.toString(), editNote.text.toString())
                saveData()
            }
        }.setNegativeButton("Cancel", null).show()
    }

    private fun showDeleteDialog(position: Int) {
        AlertDialog.Builder(this).setTitle("Delete Record?").setPositiveButton("Delete") { _, _ ->
            val expense = filteredList[position]
            expenseList.removeAll { it === expense }
            saveData()
        }.setNegativeButton("Cancel", null).show()
    }

    private fun saveData() {
        val sp = getSharedPreferences("ExpenseApp", MODE_PRIVATE)
        val editor = sp.edit()
        editor.putString("data", Gson().toJson(expenseList))
        editor.apply()
        updateDisplayList()
        Toast.makeText(this, "Updated Successfully", Toast.LENGTH_SHORT).show()
    }
}
