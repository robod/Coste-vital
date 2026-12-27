package com.costevital.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.costevital.app.ui.CosteVitalRoot
import com.costevital.app.ui.CosteVitalViewModel
import com.costevital.app.ui.theme.CosteVitalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as CosteVitalApp).container
        setContent {
            CosteVitalTheme {
                val viewModel: CosteVitalViewModel = viewModel(
                    factory = CosteVitalViewModel.factory(container),
                )
                CosteVitalRoot(viewModel = viewModel)
            }
        }
    }
}
