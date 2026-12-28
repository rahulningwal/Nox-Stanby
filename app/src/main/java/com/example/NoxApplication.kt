package com.example

import android.app.Application
import com.example.data.NoxDatabase
import com.example.data.NoxLocalRepository
import com.example.data.PreferencesRepository
import com.example.data.WeatherRepository
import com.example.system.AmbientLightMonitor
import com.example.system.BatteryMonitor
import com.example.system.ChargingMonitorService
import com.example.system.ChargingReceiver
import com.example.system.TimerStopwatchController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Application) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database = NoxDatabase.getInstance(context)
    val localRepository = NoxLocalRepository(database)
    val preferencesRepository = PreferencesRepository(context)
    val weatherRepository = WeatherRepository(localRepository)
    val batteryMonitor = BatteryMonitor(context)
    val ambientLightMonitor = AmbientLightMonitor(context)
    val timerStopwatch = TimerStopwatchController()

    init {
        ChargingReceiver.ensureNotificationChannel(context)
        ChargingMonitorService.ensureMonitorChannel(context)
        batteryMonitor.start()
        applicationScope.launch {
            preferencesRepository.migrateSharedWidgetsIfNeeded()
            localRepository.ensureDefaultWorldClocks()
            val prefs = preferencesRepository.preferencesFlow.first()
            if (prefs.backgroundMonitorEnabled && prefs.standbyEnabled && prefs.launchOnCharging) {
                ChargingMonitorService.start(context)
            }
        }
    }
}

class NoxApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
