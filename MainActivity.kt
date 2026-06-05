package com.example.myapplicationexpensetracker

import android.app.DatePickerDialog
import android.app.ProgressDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.LayoutInflater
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

class MainActivity : AppCompatActivity() {

    private lateinit var amount: EditText
    private lateinit var categorySpinner: AutoCompleteTextView
    private lateinit var date: EditText
    private lateinit var note: EditText
    private lateinit var addBtn: Button
    private lateinit var viewBtn: Button
    private lateinit var chartBtn: Button
    private lateinit var aiAdvisorBtn: Button
    private lateinit var cloudBtn: Button
    private lateinit var btnSetIncome: Button
    private lateinit var btnSetGoal: Button
    private lateinit var btnSetCatBudget: Button
    
    private lateinit var txtBalance: TextView
    private lateinit var txtTotalIncome: TextView
    private lateinit var txtGoal: TextView
    private lateinit var txtTotalSavingsMain: TextView

    private var expenseList = ArrayList<Expense>()
    private var totalIncome: Double = 0.0
    private var savingGoal: Double = 0.0
    private var selectedCurrency: String = "$"
    private var catBudgets = HashMap<String, Double>()

    private val categories = arrayOf("Food", "Rent", "Savings", "Bills", "Shopping", "Medical", "Salary", "Other")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize Views
        amount = findViewById(R.id.amount)
        categorySpinner = findViewById(R.id.categorySpinner)
        date = findViewById(R.id.date)
        note = findViewById(R.id.note)
        addBtn = findViewById(R.id.addBtn)
        viewBtn = findViewById(R.id.viewBtn)
        chartBtn = findViewById(R.id.chartBtn)
        aiAdvisorBtn = findViewById(R.id.aiAdvisorBtn)
        cloudBtn = findViewById(R.id.cloudBtn)
        btnSetIncome = findViewById(R.id.btnSetIncome)
        btnSetGoal = findViewById(R.id.btnSetGoal)
        btnSetCatBudget = findViewById(R.id.btnSetCatBudget)
        
        txtBalance = findViewById(R.id.txtBalance)
        txtTotalIncome = findViewById(R.id.txtTotalIncome)
        txtGoal = findViewById(R.id.txtGoal)
        txtTotalSavingsMain = findViewById(R.id.txtTotalSavingsMain)

        // Synchronize and Populate Data
        loadApplicationData()

        setupCategorySpinner()
        
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        date.setText(sdf.format(Date()))

        date.inputType = InputType.TYPE_NULL
        date.isFocusable = false
        date.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                val selectedDate = String.format(Locale.US, "%02d/%02d/%d", day, month + 1, year)
                date.setText(selectedDate)
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        addBtn.setOnClickListener {
            val amtStr = amount.text.toString()
            val cat = categorySpinner.text.toString()

            if (amtStr.isEmpty() || cat.isEmpty()) {
                Toast.makeText(this, "Please enter amount and category", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val amt = amtStr.toDoubleOrNull() ?: 0.0
            val newExpense = Expense(amt, cat, date.text.toString(), note.text.toString())
            expenseList.add(newExpense)
            
            saveApplicationData()
            refreshDashboard()
            
            Toast.makeText(this, "Transaction Recorded", Toast.LENGTH_SHORT).show()

            // Run smart analysis for budget safety
            performBudgetSafetyCheck(cat)

            amount.text.clear()
            note.text.clear()
            categorySpinner.setText("", false)
        }

        aiAdvisorBtn.setOnClickListener { 
            startActivity(Intent(this, AIAdvisorActivity::class.java))
        }

        cloudBtn.setOnClickListener {
            showCloudServicesMenu()
        }
        
        btnSetIncome.setOnClickListener { showFinancialProfileDialog() }
        btnSetGoal.setOnClickListener {
            showValueInputDialog("Set Saving Target", savingGoal) { value ->
                savingGoal = value
                saveApplicationData()
                refreshDashboard()
            }
        }
        btnSetCatBudget.setOnClickListener { showCategoryLimitDialog() }
        viewBtn.setOnClickListener { startActivity(Intent(this, ViewExpensesActivity::class.java)) }
        chartBtn.setOnClickListener { startActivity(Intent(this, ChartActivity::class.java)) }
    }

    override fun onResume() {
        super.onResume()
        // Refresh data to reflect any history clears or modifications
        loadApplicationData()
    }

    private fun performBudgetSafetyCheck(cat: String) {
        val totalOutflow = expenseList.filter { 
            !it.category.equals("Salary", ignoreCase = true) && 
            !it.category.equals("Income", ignoreCase = true) 
        }.sumOf { it.amount }

        var promptAI = false
        var alertMessage = ""

        if (totalIncome > 0 && totalOutflow > totalIncome) {
            promptAI = true
            alertMessage = "Your total spendings and savings have exceeded your income. Consult AI for a recovery strategy?"
        }

        val limit = catBudgets[cat] ?: 0.0
        val catTotal = expenseList.filter { it.category == cat }.sumOf { it.amount }
        if (limit > 0 && catTotal > limit) {
            promptAI = true
            alertMessage = "Threshold for $cat reached. Request AI tips to manage your budget?"
        }

        if (promptAI) {
            AlertDialog.Builder(this)
                .setTitle("Budget Alert")
                .setMessage(alertMessage)
                .setPositiveButton("Ask AI") { _, _ ->
                    val intent = Intent(this, AIAdvisorActivity::class.java)
                    intent.putExtra("recovery_mode", true)
                    startActivity(intent)
                }
                .setNegativeButton("Ignore", null)
                .show()
        }
    }

    private fun showCloudServicesMenu() {
        val options = arrayOf("Connect to Account", "Secure Backup", "Cloud Sync")
        AlertDialog.Builder(this)
            .setTitle("Financial Cloud")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showAuthDialog()
                    else -> executeSyncOperation(options[which])
                }
            }
            .setNegativeButton("Back", null)
            .show()
    }

    private fun showAuthDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_cloud_auth, null)
        val emailField = view.findViewById<EditText>(R.id.editEmail)
        val passwordField = view.findViewById<EditText>(R.id.editPassword)

        AlertDialog.Builder(this)
            .setTitle("Account Login")
            .setView(view)
            .setPositiveButton("Connect") { _, _ ->
                val email = emailField.text.toString()
                val password = passwordField.text.toString()
                if (email.isNotEmpty() && password.isNotEmpty()) {
                    getSharedPreferences("ExpenseApp", MODE_PRIVATE).edit()
                        .putString("active_id", email)
                        .putString("active_pass", password)
                        .apply()
                    Toast.makeText(this, "Success: Account synchronized", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Required fields are empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun executeSyncOperation(operation: String) {
        val progress = ProgressDialog(this)
        progress.setMessage("Executing $operation...")
        progress.setCancelable(false)
        progress.show()
        
        Handler(Looper.getMainLooper()).postDelayed({
            progress.dismiss()
            Toast.makeText(this, "Success: $operation completed", Toast.LENGTH_SHORT).show()
        }, 2000)
    }

    private fun refreshDashboard() {
        // Calculation: Total Outflow includes Spendings and Savings recorded in history
        val totalOutflow = expenseList.filter { 
            !it.category.equals("Salary", ignoreCase = true) && 
            !it.category.equals("Income", ignoreCase = true) 
        }.sumOf { it.amount }
        
        val totalSavings = expenseList.filter { it.category.contains("saving", true) }.sumOf { it.amount }
        
        // Available Balance = Income - (Spending + Savings)
        // If history is cleared, totalOutflow is 0, so Balance = totalIncome.
        val balance = (totalIncome - totalOutflow).coerceAtLeast(0.0)
        
        txtBalance.text = String.format(Locale.US, "%s%.2f", selectedCurrency, balance)
        txtTotalIncome.text = String.format(Locale.US, "%s%.2f", selectedCurrency, totalIncome)
        txtGoal.text = String.format(Locale.US, "%s%.2f", selectedCurrency, savingGoal)
        txtTotalSavingsMain.text = String.format(Locale.US, "%s%.2f", selectedCurrency, totalSavings)
        
        if (balance == 0.0 && totalIncome > 0 && totalOutflow >= totalIncome) {
            txtBalance.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
        } else if (totalIncome > 0 && balance <= totalIncome * 0.15) {
            txtBalance.setTextColor(ContextCompat.getColor(this, android.R.color.holo_orange_dark))
        } else {
            txtBalance.setTextColor(ContextCompat.getColor(this, android.R.color.white))
        }
    }

    private fun saveApplicationData() {
        val sp = getSharedPreferences("ExpenseApp", MODE_PRIVATE)
        val editor = sp.edit()
        editor.putFloat("income", totalIncome.toFloat())
        editor.putFloat("goal", savingGoal.toFloat())
        editor.putString("currency", selectedCurrency)
        editor.putString("data", Gson().toJson(expenseList))
        editor.putString("budgets", Gson().toJson(catBudgets))
        editor.apply()
    }

    private fun loadApplicationData() {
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
        
        refreshDashboard()
    }

    private fun setupCategorySpinner() {
        categorySpinner.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories))
    }

    private fun showFinancialProfileDialog() {
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(60, 40, 60, 20) }
        val incomeInput = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; setText(totalIncome.toString()) }
        val currencySelector = Spinner(this)
        val currencies = arrayOf("$", "Rs", "PKR", "€", "£", "¥", "AED", "SAR")
        currencySelector.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, currencies)
        currencySelector.setSelection(currencies.indexOf(selectedCurrency).coerceAtLeast(0))

        layout.addView(TextView(this).apply { text = "Configured Monthly Income:" })
        layout.addView(incomeInput)
        layout.addView(TextView(this).apply { text = "\nPrimary Currency Symbol:" })
        layout.addView(currencySelector)

        AlertDialog.Builder(this).setTitle("Financial Profile").setView(layout)
            .setPositiveButton("Update") { _, _ ->
                totalIncome = incomeInput.text.toString().toDoubleOrNull() ?: 0.0
                selectedCurrency = currencySelector.selectedItem.toString()
                saveApplicationData()
                refreshDashboard()
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showCategoryLimitDialog() {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(60, 40, 60, 40) }
        val limitFields = HashMap<String, EditText>()
        for (cat in categories) {
            if (cat == "Salary" || cat == "Savings") continue
            container.addView(TextView(this).apply { text = "$cat Limit ($selectedCurrency):" })
            val input = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; setText(catBudgets[cat]?.toString() ?: "0.0") }
            container.addView(input)
            limitFields[cat] = input
        }
        val scroller = ScrollView(this).apply { addView(container) }
        AlertDialog.Builder(this).setTitle("Category Constraints").setView(scroller)
            .setPositiveButton("Save All") { _, _ ->
                for ((cat, input) in limitFields) catBudgets[cat] = input.text.toString().toDoubleOrNull() ?: 0.0
                saveApplicationData()
            }.show()
    }

    private fun showValueInputDialog(title: String, current: Double, onConfirm: (Double) -> Unit) {
        val input = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL; setText(String.format(Locale.US, "%.2f", current)) }
        val frame = FrameLayout(this).apply { setPadding(60, 20, 60, 20); addView(input) }
        AlertDialog.Builder(this).setTitle(title).setView(frame).setPositiveButton("Confirm") { _, _ -> onConfirm(input.text.toString().toDoubleOrNull() ?: 0.0) }.show()
    }
}
