package com.indianservers.parentbustracker.core.map

import android.content.Context
import org.osmdroid.config.Configuration

object OsmdroidInitializer {
    @Volatile
    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return

        synchronized(this) {
            if (initialized) return

            val appContext = context.applicationContext
            Configuration.getInstance().load(
                appContext,
                appContext.getSharedPreferences("osmdroid", Context.MODE_PRIVATE),
            )
            Configuration.getInstance().userAgentValue = appContext.packageName
            initialized = true
        }
    }
}
