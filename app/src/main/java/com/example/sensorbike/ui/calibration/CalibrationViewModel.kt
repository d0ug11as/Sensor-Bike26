package com.example.sensorbike.ui.calibration

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.sensorbike.data.DataStoreManager
import com.example.sensorbike.service.AudioCaptureService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CalibrationViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStoreManager = DataStoreManager(application)
    
    private val _pulseCount = MutableStateFlow(0)
    val pulseCount = _pulseCount.asStateFlow()

    private val _isCalibrating = MutableStateFlow(false)
    val isCalibrating = _isCalibrating.asStateFlow()

    private val _calculatedRatio = MutableStateFlow(0.0)
    val calculatedRatio = _calculatedRatio.asStateFlow()

    init {
        viewModelScope.launch {
            AudioCaptureService.peakEvents.collect {
                if (_isCalibrating.value) {
                    _pulseCount.value++
                }
            }
        }
    }

    fun startCalibration() {
        _pulseCount.value = 0
        _isCalibrating.value = true
        val intent = Intent(getApplication(), AudioCaptureService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            getApplication<Application>().startForegroundService(intent)
        } else {
            getApplication<Application>().startService(intent)
        }
    }

    fun stopAndCalculate() {
        _isCalibrating.value = false
        val ratio = _pulseCount.value / 10.0
        _calculatedRatio.value = ratio
        
        val intent = Intent(getApplication(), AudioCaptureService::class.java)
        getApplication<Application>().stopService(intent)
    }

    fun saveRatio() {
        viewModelScope.launch {
            dataStoreManager.saveTransmissionRatio(_calculatedRatio.value)
        }
    }
}