package io.appfactory.verdantpulse.platform

import android.content.Context

object AccountAuthFactory {
    fun create(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context.applicationContext)
}
