package com.example.sensorbike.math

class MetricsCalculator {

    private var lastPulseTimestamp: Long = 0
    private var smoothedSpeed: Double = 0.0
    private var smoothedCadence: Double = 0.0

    fun calculateWheelRpm(timestamp: Long): Double {
        // Se receber o código secreto de silêncio absoluto (-1L)
        if (timestamp == -1L) {
            lastPulseTimestamp = 0L // Limpa o histórico
            return -1.0
        }

        if (lastPulseTimestamp == 0L) {
            lastPulseTimestamp = timestamp
            return 0.0
        }

        val deltaT = timestamp - lastPulseTimestamp
        lastPulseTimestamp = timestamp

        if (deltaT <= 0) return 0.0

        return 60000.0 / deltaT
    }

    fun deriveMetrics(
        wheelRpm: Double,
        transmissionRatio: Double,
        wheelCircumferenceMm: Int
    ): Pair<Double, Double> {

        // ZERAMENTO INSTANTÂNEO: Se a roda enviou sinal de parada, zera tudo.
        if (wheelRpm == -1.0) {
            smoothedSpeed = 0.0
            smoothedCadence = 0.0
            return Pair(0.0, 0.0)
        }

        val rawSpeed = wheelRpm * 0.25
        val rawCadence = wheelRpm

        // AMORTECEDOR DE QUEDA DRÁSTICA:
        // Se estava rápido (> 5km/h) e do nada leu uma queda maior que 40%,
        // nós assumimos que o microfone "perdeu" um pulso.
        // Então ele cai só 15% gradativamente em vez de despencar.
        if (smoothedSpeed > 5.0 && rawSpeed < (smoothedSpeed * 0.6)) {
            smoothedSpeed *= 0.85
            smoothedCadence *= 0.85
        } else {
            smoothedSpeed = rawSpeed
            smoothedCadence = rawCadence
        }

        return Pair(smoothedSpeed, smoothedCadence)
    }

    fun reset() {
        lastPulseTimestamp = 0
        smoothedSpeed = 0.0
        smoothedCadence = 0.0
    }
}