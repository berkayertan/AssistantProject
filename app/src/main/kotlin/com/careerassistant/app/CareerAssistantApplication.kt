package com.careerassistant.app

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.careerassistant.core.common.di.ApplicationScope
import com.careerassistant.core.domain.repository.ReminderScheduler
import com.careerassistant.core.domain.usecase.ObserveUserPreferencesUseCase
import com.careerassistant.core.domain.usecase.SeedSampleDataUseCase
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CareerAssistantApplication : Application(), Configuration.Provider {

    @Inject lateinit var seedSampleData: SeedSampleDataUseCase

    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var observeUserPreferences: ObserveUserPreferencesUseCase

    @Inject lateinit var reminderScheduler: ReminderScheduler

    /** WorkManager is initialised on demand with Hilt's factory, so workers get injected dependencies. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    @Inject @ApplicationScope lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        // Screens observe the database, so they update as soon as the sample data lands.
        applicationScope.launch {
            try {
                seedSampleData()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The app works without sample data; an empty profile is shown instead.
                Log.w(TAG, "Could not seed sample data", e)
            }
        }
        // Keep the daily reminder check in line with the setting in Profile.
        applicationScope.launch {
            observeUserPreferences()
                .map { it.remindersEnabled }
                .distinctUntilChanged()
                .collect(reminderScheduler::setEnabled)
        }
    }

    private companion object {
        const val TAG = "CareerAssistant"
    }
}
