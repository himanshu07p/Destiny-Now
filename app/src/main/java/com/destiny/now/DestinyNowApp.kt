package com.destiny.now

import android.app.Application
import com.destiny.now.alarm.NotificationHelper
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.di.appModule
import com.destiny.now.worker.RolloverWorker
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

class DestinyNowApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@DestinyNowApp)
            workManagerFactory()
            modules(appModule)
        }
        // Warm up cached settings immediately so first frame & Settings tabs never flash defaults.
        get<AppPreferences>().settingsState
        NotificationHelper.ensureChannels(this)
        RolloverWorker.scheduleNightly(this)
    }
}
