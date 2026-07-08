package com.honneybuu.tool

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * BUU TOOL Application Entry Point
 * Hilt Dependency Injection wird hier initialisiert
 */
@HiltAndroidApp
class BuuToolApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Weitere Initialisierungen hier bei Bedarf
    }
}
