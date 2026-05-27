package com.example.todayvoiceplan

import android.app.Application
import com.example.todayvoiceplan.data.PlanDatabase
import com.example.todayvoiceplan.data.PlanRepository

class PlanApplication : Application() {
    val database: PlanDatabase by lazy { PlanDatabase.getInstance(this) }
    val repository: PlanRepository by lazy { PlanRepository(database) }
}

