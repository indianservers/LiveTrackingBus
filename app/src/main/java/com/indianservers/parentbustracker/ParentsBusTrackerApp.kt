package com.indianservers.parentbustracker

import android.app.Application
import com.indianservers.parentbustracker.core.map.OsmdroidInitializer

class ParentsBusTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        OsmdroidInitializer.initialize(this)
    }
}
