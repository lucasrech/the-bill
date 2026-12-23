package com.lucasrech.thebill

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lucasrech.thebill.ui.home.HomeScreen
import com.lucasrech.thebill.ui.theme.TheBillTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TheBillTheme {
                HomeScreen()
            }
        }
    }
}
