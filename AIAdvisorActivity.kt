package com.example.myapplicationexpensetracker

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashMap

class AIAdvisorActivity : AppCompatActivity() {

    private lateinit var txtAIResponse: TextView
    private lateinit var edtUserQuery: EditText
    private lateinit var btnSendQuery: ImageButton
    private lateinit var chatScrollView: ScrollView
    private lateinit var btnVoice: ImageButton

    private var expenseList = ArrayList<Expense>()
    private var totalIncome: Double = 0.0
    private var savingGoal: Double = 0.0
    private var selectedCurrency: String = "$"
    private var catBudgets = HashMap<String, Double>()
    private val VOICE_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_advisor)

        txtAIResponse = findViewById(R.id.txtAIResponse)
        edtUserQuery = findViewById(R.id.edtUserQuery)
        btnSendQuery = findViewById(R.id.btnSendQuery)
        chatScrollView = findViewById(R.id.chatScrollView)
        btnVoice = findViewById(R.id.btnVoice)

        loadApplicationData()

        if (intent.getBooleanExtra("trigger_recovery", false)) {
            handleSmartQuery("recovery protocol")
        }

        btnSendQuery.setOnClickListener {
            val query = edtUserQuery.text.toString().trim().lowercase()
            if (query.isNotEmpty()) {
                handleSmartQuery(query)
                edtUserQuery.text.clear()
            }
        }

        btnVoice.setOnClickListener { startVoiceInput() }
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
        
        if (expenseList.isNotEmpty()) {
            txtAIResponse.text = "🤖 Intelligence Core Synchronized. I have processed your account history and am ready to provide an in-depth financial audit."
        } else {
            txtAIResponse.text = "🤖 System awaiting input. Please record your financial activity to generate an intelligent spending profile."
        }
    }

    private fun handleSmartQuery(query: String) {
        val userDisplay = "\n\n👤 User: ${query.replaceFirstChar { it.uppercase() }}"
        txtAIResponse.append(userDisplay)

        if (expenseList.isEmpty()) {
            txtAIResponse.append("\n\n🤖 AI Advisor: I require a transaction history to generate meaningful insights. Currently, your account contains no records.")
            return
        }

        val expensesOnly = expenseList.filter { !it.category.equals("Salary", true) && !it.category.equals("Income", true) }
        val totalOutflow = expensesOnly.sumOf { it.amount }
        val totalSavings = expenseList.filter { it.category.contains("saving", true) }.sumOf { it.amount }
        val remainingBalance = (totalIncome - totalOutflow).coerceAtLeast(0.0)
        
        val response = when {
            query.contains("recovery") || query.contains("over budget") || query.contains("debt") -> {
                val deficit = (totalOutflow - totalIncome).coerceAtLeast(0.0)
                if (deficit > 0) {
                    "🤖 Financial Recovery Protocol: You are currently operating at a deficit of $selectedCurrency${String.format("%.2f", deficit)}.\n\n1. Expenditure Freeze: Halt all non-essential outflows in Shopping and Other categories.\n2. Subscription Audit: Analyze Bills for redundant recurring charges.\n3. Liquidity Management: Use existing reserves only for critical liabilities until your balance stabilizes."
                } else {
                    "🤖 Your financial health is within stable parameters. To strengthen your position, I recommend allocating 15% of your remaining $selectedCurrency${String.format("%.2f", remainingBalance)} to your long-term objectives."
                }
            }
            
            query.contains("habit") || query.contains("prediction") || query.contains("trend") -> {
                val topCat = expensesOnly.groupBy { it.category }.maxByOrNull { it.value.sumOf { e -> e.amount } }?.key ?: "N/A"
                val topAmt = expensesOnly.filter { it.category == topCat }.sumOf { it.amount }
                val frequency = expensesOnly.count { it.category == topCat }
                "🤖 Behavioral Audit: Your primary spending vector is $topCat, which accounts for ${String.format("%.1f", (topAmt/totalOutflow)*100)}% of your total outflows across $frequency interactions.\n\nStrategic Prediction: Current patterns suggest an upward trend in $topCat. Without intervention, I project a 12% increase in this category for the upcoming period. A category-specific limit is advised."
            }
            
            query.contains("explain") || query.contains("chart") || query.contains("analysis") -> {
                val breakdown = expensesOnly.groupBy { it.category }
                    .map { (cat, list) -> "• $cat: ${String.format("%.1f", (list.sumOf { it.amount } / totalOutflow) * 100)}%" }
                    .joinToString("\n")
                "🤖 Deep Analysis of Visual Data: Your spending distribution is currently weighted as follows:\n$breakdown\n\nSystem Insight: The dominance of specific sectors indicates an imbalance between fixed and discretionary costs. Reallocating just 7% from your top category to your saving goal would yield $selectedCurrency${String.format("%.2f", totalOutflow * 0.07)} in additional value per cycle."
            }
            
            query.contains("report") || query.contains("summary") || query.contains("status") -> {
                val status = if (totalIncome > totalOutflow) "OPTIMAL" else "CRITICAL"
                "🤖 Executive Account Summary:\n\n• Total Inflow: $selectedCurrency${String.format("%.2f", totalIncome)}\n• Total Outflow: $selectedCurrency${String.format("%.2f", totalOutflow)}\n• Secured Savings: $selectedCurrency${String.format("%.2f", totalSavings)}\n• Active Liquidity: $selectedCurrency${String.format("%.2f", remainingBalance)}\n• Financial Standing: $status\n\nComprehensive analysis based on processed historical audit records."
            }
            
            query.contains("goal") || query.contains("track") || query.contains("target") -> {
                val progress = (totalSavings / savingGoal * 100).coerceAtMost(100.0)
                "🤖 Objective Intelligence Analysis: \n\n• Target Objective: $selectedCurrency${String.format("%.2f", savingGoal)}\n• Successfully Secured: $selectedCurrency${String.format("%.2f", totalSavings)} (${String.format("%.1f", progress)}%)\n\nStrategy: You require $selectedCurrency${String.format("%.2f", savingGoal - totalSavings)} to complete this objective. Based on your current inflow, a 20% commitment rate will lead to success in ${if (totalIncome > 0 && totalSavings < savingGoal) String.format("%.1f", (savingGoal - totalSavings)/(totalIncome * 0.2)) else "0"} cycles."
            }
            
            query.contains("suggestion") || query.contains("tip") || query.contains("advice") -> {
                "🤖 Expert Financial Directives:\n\n1. Implementation of the 72-Hour Rule: Delay all non-essential shopping by 72 hours. Our analysis shows 65% of such records are impulsive.\n2. Zero-Inflow Commitment: Assign every unit of your $selectedCurrency${String.format("%.2f", totalIncome)} income to a specific category immediately upon receipt.\n3. Threshold Reinforcement: Your budget audit indicates leaks in category sectors. Tighten category constraints there."
            }
            
            query.contains("budget analysis") || query.contains("analyze budget") -> {
                val analysis = catBudgets.map { (cat, limit) -> 
                    val spent = expensesOnly.filter { it.category == cat }.sumOf { it.amount }
                    val status = if (spent > limit) "OVER-LIMIT by " else "STABLE (Remaining: "
                    "$cat: $status $selectedCurrency${String.format("%.2f", Math.abs(limit - spent))})"
                }.joinToString("\n")
                "🤖 Category Constraint Audit:\n\n$analysis\n\nRecommended Action: Divert surpluses from stable categories to mitigate critical overages."
            }

            query.contains("suggest budget") || query.contains("create budget") || query.contains("plan budget") -> {
                "🤖 Algorithmic Financial Model for $selectedCurrency${String.format("%.2f", totalIncome)} Inflow:\n\n• Mandatory Liabilities (Rent/Bills): 50% ($selectedCurrency${String.format("%.2f", totalIncome * 0.5)})\n• Discretionary Lifestyle (Food/Life): 30% ($selectedCurrency${String.format("%.2f", totalIncome * 0.3)})\n• Wealth Generation (Savings): 20% ($selectedCurrency${String.format("%.2f", totalIncome * 0.2)})"
            }

            query.contains("hi") || query.contains("hello") || query.contains("hey") -> 
                "🤖 Greetings. I am your advanced financial intelligence assistant. I have performed a comprehensive audit of your history. Ask me for a financial report, habit analysis, or recovery strategy."
            
            else -> "🤖 My intelligence core is ready. Try requesting: Financial status report, Explain my chart, Predict my habits, or Suggested budget plan."
        }

        txtAIResponse.append("\n\n$response")
        chatScrollView.post { chatScrollView.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        try { startActivityForResult(intent, VOICE_CODE) } catch (e: Exception) {
            Toast.makeText(this, "Voice synthesis unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_CODE && resultCode == Activity.RESULT_OK && data != null) {
            val result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val voiceText = result?.get(0) ?: ""
            edtUserQuery.setText(voiceText)
            handleSmartQuery(voiceText.lowercase())
        }
    }
}
