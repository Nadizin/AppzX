package com.appzx.manager

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.appzx.manager.ui.AppzXScreen
import com.appzx.manager.ui.AppzXViewModel
import com.appzx.manager.ui.theme.AppzXTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            AppzXTheme(darkTheme = true) {
                val vm: AppzXViewModel = viewModel()
                AppzXScreen(viewModel = vm)
            }
        }
    }
}
