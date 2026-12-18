package com.example.thesishub

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

// Runs once when the app starts: applies the saved light/dark mode choice.
// Light mode is the default until the user turns on Dark Mode in the profile sheet.
class ThesisHubApp : Application() {

    override fun onCreate() {
        super.onCreate()
        val dark = getSharedPreferences("settings", MODE_PRIVATE).getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(
            if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }
}
