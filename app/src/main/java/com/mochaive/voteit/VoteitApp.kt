package com.mochaive.voteit

import android.app.Application

class VoteitApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(
            BuildConfig.VOTEIT_REAL.split(',').map(String::trim).filter(String::isNotEmpty).toSet(),
        )
    }
}
