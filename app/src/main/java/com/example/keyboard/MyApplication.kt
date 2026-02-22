package com.example.keyboard

import android.app.Application
import com.example.keyboard.keyboard.KeyboardRepository

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        KeyboardRepository.init(this)
    }
}
