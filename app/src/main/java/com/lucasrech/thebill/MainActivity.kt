package com.lucasrech.thebill

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.data.repository.Repository
import com.lucasrech.thebill.ui.home.HomeScreen
import com.lucasrech.thebill.ui.theme.TheBillTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = Repository(Database(applicationContext))
        setContent {
            TheBillTheme {
                HomeScreen(repository)
            }
        }
    }
}
