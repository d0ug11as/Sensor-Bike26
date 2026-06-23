package com.example.sensorbike.ui.dashboard

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sensorbike.ble.CscGattServer
import com.example.sensorbike.data.DataStoreManager
import com.example.sensorbike.math.MetricsCalculator
import com.example.sensorbike.service.AudioCaptureService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStoreManager = DataStoreManager(application)
    private val metricsCalculator = MetricsCalculator()
    private val gattServer = CscGattServer(application)

    private val _speed = MutableStateFlow(0.0)
    val speed = _speed.asStateFlow()

    private val _cadence = MutableStateFlow(0.0)
    val cadence = _cadence.asStateFlow()

    private val _isBleStarted = MutableStateFlow(false)
    val isBleStarted = _isBleStarted.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                AudioCaptureService.peakEvents,
                dataStoreManager.transmissionRatio,
                dataStoreManager.wheelCircumference
            ) { timestamp, ratio, circumference ->
                val wheelRpm = metricsCalculator.calculateWheelRpm(timestamp)
                val metrics = metricsCalculator.deriveMetrics(wheelRpm, ratio, circumference)
                
                if (_isBleStarted.value) {
                    gattServer.updateMeasurements()
                }
                
                metrics
            }.collect { metrics ->
                _speed.value = metrics.first
                _cadence.value = metrics.second
            }
        }
    }

    fun toggleBle() {
        if (_isBleStarted.value) {
            stopBle()
        } else {
            startBle()
        }
    }

    private fun startBle() {
        _isBleStarted.value = true
        gattServer.startServer()
        
        val intent = Intent(getApplication(), AudioCaptureService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            getApplication<Application>().startForegroundService(intent)
        } else {
            getApplication<Application>().startService(intent)
        }
    }

    private fun stopBle() {
        _isBleStarted.value = false
        gattServer.stopServer()
        
        val intent = Intent(getApplication(), AudioCaptureService::class.java)
        getApplication<Application>().stopService(intent)
        metricsCalculator.reset()
        _speed.value = 0.0
        _cadence.value = 0.0
    }

    override fun onCleared() {
        super.onCleared()
        stopBle()
    }
}