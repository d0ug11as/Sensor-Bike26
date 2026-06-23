package com.example.sensorbike.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import java.util.*

class CscGattServer(private val context: Context) {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter = bluetoothManager.adapter
    private var gattServer: BluetoothGattServer? = null
    private var advertiser: BluetoothLeAdvertiser? = bluetoothAdapter?.bluetoothLeAdvertiser

    // Contadores Cumulativos
    private var cumulativeWheelRevolutions: Int = 0
    private var lastWheelEventTime: Int = 0
    private var cumulativeCrankRevolutions: Int = 0
    private var lastCrankEventTime: Int = 0

    // NOVO: Acumulador fracionado para enganar o jogo
    private var virtualWheelRevolutions: Double = 0.0
    private val COMPENSACAO_JOGO = 1.335 // Fator de correção (37.4 / 28)

    companion object {
        private const val TAG = "CscGattServer"
        val CSC_SERVICE_UUID: UUID = UUID.fromString("00001816-0000-1000-8000-00805f9b34fb")
        val CSC_MEASUREMENT_UUID: UUID = UUID.fromString("00002a5b-0000-1000-8000-00805f9b34fb")
        val CSC_FEATURE_UUID: UUID = UUID.fromString("00002a5c-0000-1000-8000-00805f9b34fb") // Nova Identidade
        val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val connectedDevices = mutableSetOf<BluetoothDevice>()

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                connectedDevices.add(device)
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                connectedDevices.remove(device)
            }
        }

        // Responde ao jogo quando ele lê a Identidade (Feature) da bicicleta
        @SuppressLint("MissingPermission")
        override fun onCharacteristicReadRequest(
            device: BluetoothDevice, requestId: Int, offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == CSC_FEATURE_UUID) {
                // 0x03 significa que suportamos Roda (0x01) e Pedal/Cadência (0x02)
                gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, byteArrayOf(0x03, 0x00))
            }
        }

        // Responde ao jogo quando ele ativa o interruptor para receber os dados
        @SuppressLint("MissingPermission")
        override fun onDescriptorWriteRequest(
            device: BluetoothDevice, requestId: Int, descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean, responseNeeded: Boolean, offset: Int, value: ByteArray
        ) {
            if (descriptor.uuid == CLIENT_CHARACTERISTIC_CONFIG_UUID) {
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, value)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startServer() {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) return

        gattServer = bluetoothManager.openGattServer(context, gattServerCallback)

        val cscService = BluetoothGattService(CSC_SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)

        // Característica Principal (Envia os Dados)
        val cscMeasurementChar = BluetoothGattCharacteristic(
            CSC_MEASUREMENT_UUID,
            BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        val configDescriptor = BluetoothGattDescriptor(
            CLIENT_CHARACTERISTIC_CONFIG_UUID,
            BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE
        )
        cscMeasurementChar.addDescriptor(configDescriptor)

        // Característica de Identidade (O que a bike suporta)
        val cscFeatureChar = BluetoothGattCharacteristic(
            CSC_FEATURE_UUID,
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ
        )

        cscService.addCharacteristic(cscMeasurementChar)
        cscService.addCharacteristic(cscFeatureChar)
        gattServer?.addService(cscService)

        startAdvertising()
    }

    @SuppressLint("MissingPermission")
    private fun startAdvertising() {
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .addServiceUuid(ParcelUuid(CSC_SERVICE_UUID))
            .build()

        advertiser?.startAdvertising(settings, data, object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                Log.d(TAG, "Advertising started successfully")
            }

            override fun onStartFailure(errorCode: Int) {
                Log.e(TAG, "Advertising failed with error: $errorCode")
            }
        })
    }

    /**
     * Envia o pacote de 11 bytes exigido pelo padrão BLE CSC
     */
    @SuppressLint("MissingPermission")
    fun updateMeasurements() {
        // A MÁGICA ACONTECE AQUI:
        // A cadência (pedal) continua 1 para 1 para o boneco bater a perna no ritmo certo
        cumulativeCrankRevolutions++

        // A roda agora gira mais rápido de forma invisível para o MyWhoosh atingir os 37km/h
        virtualWheelRevolutions += COMPENSACAO_JOGO
        cumulativeWheelRevolutions = virtualWheelRevolutions.toInt()

        // Converte o tempo real para a unidade fracionada exigida pelo Bluetooth (1/1024s)
        val time1024 = ((System.currentTimeMillis() % 65536) * 1024 / 1000).toInt() and 0xFFFF
        lastWheelEventTime = time1024
        lastCrankEventTime = time1024

        val characteristic = gattServer?.getService(CSC_SERVICE_UUID)?.getCharacteristic(CSC_MEASUREMENT_UUID) ?: return

        // Construindo o pacote de 11 Bytes
        val value = ByteArray(11)
        value[0] = 0x03 // Flags: Diz pro jogo que tem dados de Velocidade E Cadência

        // Velocidade: Voltas Cumulativas da Roda (4 bytes)
        value[1] = (cumulativeWheelRevolutions and 0xFF).toByte()
        value[2] = ((cumulativeWheelRevolutions shr 8) and 0xFF).toByte()
        value[3] = ((cumulativeWheelRevolutions shr 16) and 0xFF).toByte()
        value[4] = ((cumulativeWheelRevolutions shr 24) and 0xFF).toByte()

        // Velocidade: Tempo da Última Volta da Roda (2 bytes)
        value[5] = (lastWheelEventTime and 0xFF).toByte()
        value[6] = ((lastWheelEventTime shr 8) and 0xFF).toByte()

        // Cadência: Voltas Cumulativas do Pedal (2 bytes)
        value[7] = (cumulativeCrankRevolutions and 0xFF).toByte()
        value[8] = ((cumulativeCrankRevolutions shr 8) and 0xFF).toByte()

        // Cadência: Tempo da Última Volta do Pedal (2 bytes)
        value[9] = (lastCrankEventTime and 0xFF).toByte()
        value[10] = ((lastCrankEventTime shr 8) and 0xFF).toByte()

        characteristic.value = value

        for (device in connectedDevices) {
            gattServer?.notifyCharacteristicChanged(device, characteristic, false)
        }
    }

    @SuppressLint("MissingPermission")
    fun stopServer() {
        advertiser?.stopAdvertising(object : AdvertiseCallback() {})
        gattServer?.close()
        gattServer = null
        connectedDevices.clear()
    }
}