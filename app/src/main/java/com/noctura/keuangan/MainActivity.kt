package com.noctura.keuangan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.noctura.keuangan.ui.navigation.AppNavigation
import com.noctura.keuangan.ui.theme.KeuanganTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as KeuanganApp).repository
        setContent {
            KeuanganTheme {
                AppNavigation(repository = repository)
            }
        }
    }
}
