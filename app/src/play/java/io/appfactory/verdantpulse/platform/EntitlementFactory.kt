package io.appfactory.verdantpulse.platform

import android.content.Context

object EntitlementFactory {
    fun create(context: Context): EntitlementRepository =
        PlatformEntitlementRepository(context.applicationContext)
}
