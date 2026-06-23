package com.example.sensorbike.service

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.sensorbike.dsp.PeakDetector
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class AudioCaptureService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    
    private val peakDetector = PeakDetector()

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "AudioCaptureChannel"
        
        private val _peakEvents = MutableSharedFlow<Long>(extraBufferCapacity = 64)
        val peakEvents = _peakEvents.asSharedFlow()
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundService()
        startRecording()
        return START_STICKY
    }

    private fun startForegroundService() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SensorBike Ativo")
            .setContentText("Capturando pulsos do sensor...")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startRecording() {
        if (isRecording) return

        val bufferSize = AudioRecord.getMinBufferSize(
            44100,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                44100,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            isRecording = true
            audioRecord?.startRecording()

            serviceScope.launch {
                val buffer = ShortArray(bufferSize)
                // Criamos o relógio que marca a última vez que bateu no plástico
                var lastPeakTime = System.currentTimeMillis()

                while (isRecording) {
                    val readSize = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (readSize > 0) {
                        peakDetector.processBuffer(buffer, readSize) { timestamp ->
                            lastPeakTime = timestamp // Atualiza o relógio quando faz barulho
                            serviceScope.launch {
                                _peakEvents.emit(timestamp)
                            }
                        }
                    }

                    // --- REGRA DO ZERAMENTO (TIMEOUT DE 3 SEGUNDOS) ---
                    val now = System.currentTimeMillis()
                    if (now - lastPeakTime > 3000) {
                        lastPeakTime = now // Reseta para não travar o loop
                        serviceScope.launch {
                            _peakEvents.emit(-1L) // -1L é o nosso código para "BICICLETA PARADA"
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            stopSelf()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SensorBike Service Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        serviceScope.cancel()
        super.onDestroy()
    }
}