package com.honneybuu.tool

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.honneybuu.tool.ui.BuuToolRoot
import com.honneybuu.tool.ui.storage.loadSessionSettings
import com.honneybuu.tool.ui.theme.BuuToolTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        loadSessionSettings(this)
        setContent {
            BuuToolTheme {
                BuuToolRoot()
            }
        }
    }
}
