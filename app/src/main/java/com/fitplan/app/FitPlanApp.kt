package com.fitplan.app

import android.app.Application
import com.fitplan.app.data.AppPrefs
import com.fitplan.app.data.RemoteConfig
import com.fitplan.app.data.Repository
import com.fitplan.app.data.db.AppDatabase
import com.fitplan.app.update.UpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency container (no DI framework to keep the app small). */
class FitPlanApp : Application() {
    lateinit var prefs: AppPrefs
        private set
    lateinit var updates: UpdateManager
        private set
    lateinit var db: AppDatabase
        private set
    lateinit var remote: RemoteConfig
        private set
    lateinit var repo: Repository
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        instance = this
        prefs = AppPrefs(this)
        updates = UpdateManager(this, prefs)
        db = AppDatabase.create(this)
        remote = RemoteConfig(prefs)
        repo = Repository(db, prefs) { remote.rules }
        appScope.launch {
            remote.loadCached()
            remote.refresh()
        }
    }

    companion object {
        lateinit var instance: FitPlanApp
            private set
    }
}
