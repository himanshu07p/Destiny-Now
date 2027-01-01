package com.destiny.now.di

import androidx.room.Room
import com.destiny.now.ai.AiAgentCoordinator
import com.destiny.now.ai.AiClient
import com.destiny.now.ai.AiToolExecutor
import com.destiny.now.alarm.DeadlineAlarmScheduler
import com.destiny.now.data.backup.BackupManager
import com.destiny.now.data.local.DestinyDatabase
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.security.ApiKeyStore
import com.destiny.now.ui.screens.focus.FocusViewModel
import com.destiny.now.ui.screens.settings.SettingsViewModel
import com.destiny.now.ui.screens.today.TodayViewModel
import com.destiny.now.worker.RolloverWorker
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.workerOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            DestinyDatabase::class.java,
            "destiny_now.db"
        )
            .addMigrations(
                DestinyDatabase.MIGRATION_1_2,
                DestinyDatabase.MIGRATION_2_3,
                DestinyDatabase.MIGRATION_3_4,
                DestinyDatabase.MIGRATION_4_5
            )
            .fallbackToDestructiveMigration(false)
            .build()
    }
    single { get<DestinyDatabase>().taskDao() }
    single { AppPreferences(androidContext()) }
    single { ApiKeyStore(androidContext()) }
    single { DeadlineAlarmScheduler(androidContext()) }
    single { BackupManager(androidContext(), get(), get()) }

    single { AiClient() }
    single { AiToolExecutor(get()) }
    single { AiAgentCoordinator(get(), get(), get(), get(), get(), get()) }

    workerOf(::RolloverWorker)

    viewModel { TodayViewModel(get(), get(), get(), get()) }
    viewModel { (taskId: String) -> FocusViewModel(taskId, get(), get(), get()) }
    viewModel { SettingsViewModel(androidContext(), get(), get(), get(), get(), get(), get()) }
}
