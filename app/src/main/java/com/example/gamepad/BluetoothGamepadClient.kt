package com.example.gamepad

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data class Connecting(val deviceName: String, val address: String) : ConnectionState
    data class Connected(val deviceName: String, val address: String) : ConnectionState
    data class Error(val message: String) : ConnectionState
}

data class PairedDeviceInfo(
    val name: String,
    val address: String,
    val isComputer: Boolean,
)

/**
 * Manages Bluetooth Classic (RFCOMM / SPP) connection and low-latency binary packet streaming.
 * Compatible with Android 10 (API 29) through Android 14+ (API 34+).
 */
class BluetoothGamepadClient(
    private val context: Context,
    private val externalScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(BluetoothManager::class.java)

    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _packetsSent = MutableStateFlow(0L)
    val packetsSent: StateFlow<Long> = _packetsSent.asStateFlow()

    private val packetCounter = AtomicLong(0L)
    private var activeSocket: BluetoothSocket? = null
    private var connectionJob: Job? = null
    private val sendTrigger = Channel<Unit>(Channel.CONFLATED)

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_ADMIN,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Queries previously paired (bonded) Bluetooth devices safely across API 29..36.
     */
    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<PairedDeviceInfo> {
        val adapter = bluetoothAdapter ?: return emptyList()
        if (!hasConnectPermission()) return emptyList()

        return try {
            adapter.bondedDevices
                .orEmpty()
                .map { device ->
                    val majorClass = device.bluetoothClass?.majorDeviceClass
                    val isComputer = majorClass == BluetoothClass.Device.Major.COMPUTER
                    PairedDeviceInfo(
                        name = device.name?.takeIf { it.isNotBlank() } ?: "Dispositivo sin nombre",
                        address = device.address,
                        isComputer = isComputer,
                    )
                }
                .sortedWith(
                    compareByDescending<PairedDeviceInfo> { it.isComputer }
                        .thenBy { it.name.lowercase() },
                )
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    /**
     * Initiates an RFCOMM SPP connection to [address] and streams [stateFlow] updates.
     */
    @SuppressLint("MissingPermission")
    fun connect(
        address: String,
        deviceName: String,
        stateFlow: StateFlow<GamepadState>,
    ) {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _connectionState.value = ConnectionState.Error("Adaptador Bluetooth no disponible")
            return
        }
        if (!adapter.isEnabled) {
            _connectionState.value = ConnectionState.Error("Bluetooth está desactivado")
            return
        }
        if (!hasConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Permiso BLUETOOTH_CONNECT denegado")
            return
        }

        val previousJob = connectionJob
        connectionJob = externalScope.launch {
            previousJob?.cancelAndJoin()
            closeActiveSocket()

            _connectionState.value = ConnectionState.Connecting(deviceName, address)
            packetCounter.set(0L)
            _packetsSent.value = 0L

            val device: BluetoothDevice = try {
                adapter.getRemoteDevice(address)
            } catch (e: IllegalArgumentException) {
                _connectionState.value = ConnectionState.Error("Dirección MAC inválida: $address")
                return@launch
            }

            if (hasScanPermission()) {
                try {
                    if (adapter.isDiscovering) {
                        adapter.cancelDiscovery()
                    }
                } catch (_: SecurityException) {
                    // Safe to ignore if scan permission was revoked between check and call.
                }
            }

            val socket: BluetoothSocket = try {
                device.createRfcommSocketToServiceRecord(SPP_UUID)
            } catch (e: SecurityException) {
                _connectionState.value = ConnectionState.Error("Sin permiso para abrir socket RFCOMM")
                return@launch
            } catch (e: IOException) {
                _connectionState.value = ConnectionState.Error(
                    e.message ?: "No se pudo crear el socket RFCOMM",
                )
                return@launch
            }

            activeSocket = socket

            try {
                withContext(Dispatchers.IO) {
                    socket.connect()
                }
            } catch (e: SecurityException) {
                closeSocketQuietly(socket)
                activeSocket = null
                _connectionState.value = ConnectionState.Error("Permiso Bluetooth revocado al conectar")
                return@launch
            } catch (e: IOException) {
                closeSocketQuietly(socket)
                activeSocket = null
                _connectionState.value = ConnectionState.Error(
                    "No se pudo conectar con $deviceName. Verifica que el receptor PC esté escuchando en SPP.",
                )
                return@launch
            }

            if (!isActive) {
                closeSocketQuietly(socket)
                activeSocket = null
                _connectionState.value = ConnectionState.Disconnected
                return@launch
            }

            _connectionState.value = ConnectionState.Connected(deviceName, address)

            // Reactive collector wakes up the writer loop immediately on every state change.
            val observerJob = launch {
                stateFlow.collect {
                    sendTrigger.trySend(Unit)
                }
            }

            try {
                runSendLoop(socket, stateFlow)
            } catch (e: IOException) {
                if (isActive) {
                    _connectionState.value = ConnectionState.Error(
                        "Conexión perdida: ${e.message ?: "Error de E/S"}",
                    )
                }
            } finally {
                observerJob.cancel()
                closeSocketQuietly(socket)
                if (activeSocket === socket) {
                    activeSocket = null
                }
            }
        }
    }

    /**
     * Hot loop sending 17-byte Little-Endian packets without per-frame allocations.
     * Emits immediately on input changes and sends a 50ms keepalive heartbeat.
     */
    private suspend fun runSendLoop(
        socket: BluetoothSocket,
        stateFlow: StateFlow<GamepadState>,
    ) {
        val outputStream = socket.outputStream
        val reusablePacket = ByteArray(GamepadState.PACKET_SIZE)
        val reusableBuffer = ByteBuffer.wrap(reusablePacket).order(ByteOrder.LITTLE_ENDIAN)

        // Send initial state immediately upon connection.
        stateFlow.value.writeToBuffer(reusableBuffer, reusablePacket)
        outputStream.write(reusablePacket)
        outputStream.flush()
        _packetsSent.value = packetCounter.incrementAndGet()

        while (coroutineContextIsActive(socket)) {
            withTimeoutOrNull(KEEPALIVE_INTERVAL_MS) {
                sendTrigger.receive()
            }
            if (!socket.isConnected) {
                throw IOException("Socket desconectado")
            }
            stateFlow.value.writeToBuffer(reusableBuffer, reusablePacket)
            outputStream.write(reusablePacket)
            outputStream.flush()
            val count = packetCounter.incrementAndGet()
            if (count % TELEMETRY_UI_DECIMATION == 0L || count <= 5L) {
                _packetsSent.value = count
            }
        }
    }

    private suspend fun coroutineContextIsActive(socket: BluetoothSocket): Boolean {
        return kotlinx.coroutines.currentCoroutineContext().isActive && socket.isConnected
    }

    fun disconnect() {
        val job = connectionJob
        connectionJob = null
        externalScope.launch {
            job?.cancelAndJoin()
            closeActiveSocket()
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    fun release() {
        connectionJob?.cancel()
        connectionJob = null
        closeActiveSocket()
        sendTrigger.close()
    }

    private fun closeActiveSocket() {
        val socket = activeSocket
        activeSocket = null
        if (socket != null) {
            closeSocketQuietly(socket)
        }
    }

    private fun closeSocketQuietly(socket: BluetoothSocket) {
        try {
            socket.close()
        } catch (_: IOException) {
            // Ignore close errors during teardown.
        }
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val KEEPALIVE_INTERVAL_MS = 50L
        private const val TELEMETRY_UI_DECIMATION = 4L

        fun requiredPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                )
            } else {
                emptyArray()
            }
        }
    }
}
