package com.example.todayvoiceplan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.todayvoiceplan.ui.PlannerApp
import com.example.todayvoiceplan.ui.theme.TodayPlanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as PlanApplication).repository
        setContent {
            TodayPlanTheme {
                PlannerApp(repository)
            }
        }
    }
}

