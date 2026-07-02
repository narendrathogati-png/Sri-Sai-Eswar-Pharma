package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.service.FirebaseService
import com.example.ui.navigation.PharmaNavigation
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Dynamic robust initialization for Firebase & Offline fallback caching
        FirebaseService.initialize(applicationContext)

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                PharmaNavigation()
            }
        }
    }
}
