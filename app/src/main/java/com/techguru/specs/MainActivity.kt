package com.techguru.specs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.techguru.specs.ui.navigation.SpecApp
import com.techguru.specs.ui.theme.SpecGuruTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpecGuruTheme {
                SpecApp()
            }
        }
    }
}
