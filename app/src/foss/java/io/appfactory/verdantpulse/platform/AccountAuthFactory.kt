package io.appfactory.verdantpulse.platform

import android.content.Context

object AccountAuthFactory {
    fun create(context: Context): AccountAuthRepository {
        checkNotNull(context.applicationContext)
        return PlatformAccountAuthRepository()
    }
}
