package com.brooknimuit.purduepetesplate

import android.app.Application
import com.brooknimuit.purduepetesplate.data.AppRepository

class PurduePlateApp : Application() {
    lateinit var repository: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = AppRepository(this)
    }
}
