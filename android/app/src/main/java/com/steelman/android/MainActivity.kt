package com.steelman.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.steelman.android.ui.SteelmanRoot
import com.steelman.android.ui.SteelmanViewModel
import com.steelman.android.ui.theme.SteelmanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SteelmanTheme {
                val viewModel: SteelmanViewModel = viewModel()
                SteelmanRoot(viewModel)
            }
        }
    }
}
