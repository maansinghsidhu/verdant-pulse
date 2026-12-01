package io.appfactory.verdantpulse

import android.app.Application

class VerdantPulseApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
