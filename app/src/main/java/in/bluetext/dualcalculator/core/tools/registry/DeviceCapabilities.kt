package `in`.bluetext.dualcalculator.core.tools.registry

import android.content.Context
import android.content.pm.PackageManager

enum class ToolHardware(val label: String) {
    NONE("None"),
    CAMERA("Camera"),
    FLASH("Flashlight"),
    IR("IR emitter"),
    NFC("NFC"),
    BLE("Bluetooth LE"),
    MAGNETOMETER("Magnetometer"),
    ACCELEROMETER("Accelerometer")
}

object DeviceCapabilities {
    fun isAvailable(context: Context, hardware: ToolHardware): Boolean {
        val pm = context.packageManager
        return when (hardware) {
            ToolHardware.NONE -> true
            ToolHardware.CAMERA -> pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
            ToolHardware.FLASH -> pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
            ToolHardware.IR -> pm.hasSystemFeature(PackageManager.FEATURE_CONSUMER_IR)
            ToolHardware.NFC -> pm.hasSystemFeature(PackageManager.FEATURE_NFC)
            ToolHardware.BLE -> pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
            ToolHardware.MAGNETOMETER -> pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_COMPASS)
            ToolHardware.ACCELEROMETER -> pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_ACCELEROMETER)
        }
    }

    fun unavailableReason(hardware: ToolHardware): String =
        "Requires ${hardware.label}, which is not available on this device."
}
