package com.fitplan.app

import android.app.Application
import com.fitplan.app.data.AppPrefs
import com.fitplan.app.update.UpdateManager

/** Manual dependency container (no DI framework to keep the app small). */
class FitPlanApp : Application() {
    lateinit var prefs: AppPrefs
        private set
    lateinit var updates: UpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = AppPrefs(this)
        updates = UpdateManager(this, prefs)
    }

    companion object {
        lateinit var instance: FitPlanApp
            private set
    }
}
