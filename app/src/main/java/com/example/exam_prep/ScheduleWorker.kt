package com.example.exam_prep

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class ScheduleWorker(context: Context, workerParams: WorkerParameters) : Worker(context, workerParams) {
    override fun doWork(): Result {
        val expenseName = inputData.getString("expense_name") ?: "An expense"
        NotificationHelper.showNotification(
            applicationContext,
            "Expense Reminder",
            "Your recurring payment for $expenseName is due soon!"
        )
        return Result.success()
    }
}
