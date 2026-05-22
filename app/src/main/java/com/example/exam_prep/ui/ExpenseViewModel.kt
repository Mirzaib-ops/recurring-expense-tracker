package com.example.exam_prep.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.exam_prep.ScheduleWorker
import com.example.exam_prep.data.Expense
import com.example.exam_prep.data.ExpenseDatabase
import com.example.exam_prep.data.ExpenseRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ExpenseRepository
    val allExpenses: StateFlow<List<Expense>>
    private val workManager = WorkManager.getInstance(application)

    init {
        val expenseDao = ExpenseDatabase.getDatabase(application).expenseDao()
        repository = ExpenseRepository(expenseDao)
        allExpenses = repository.allExpenses.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun addExpense(name: String, amount: Double, category: String, frequency: String, dueDate: Long) {
        viewModelScope.launch {
            val expense = Expense(
                name = name,
                amount = amount,
                category = category,
                frequency = frequency,
                nextDueDate = dueDate
            )
            repository.insert(expense)
            scheduleReminder(expense)
        }
    }

    private fun scheduleReminder(expense: Expense) {
        val delay = expense.nextDueDate - System.currentTimeMillis()
        if (delay > 0) {
            val workRequest = OneTimeWorkRequestBuilder<ScheduleWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(Data.Builder().putString("expense_name", expense.name).build())
                .build()
            workManager.enqueue(workRequest)
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.delete(expense)
        }
    }
}
