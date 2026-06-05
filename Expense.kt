package com.example.myapplicationexpensetracker

data class Expense(
    val amount: Double = 0.0,
    val category: String = "",
    val date: String = "",
    val note: String = ""
)