package com.costevital.app

import android.app.Application

class CosteVitalApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
