package com.avgamepad.engine

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.view.InputDevice

/** Read-only inventory of USB peripherals and Android's input-device registry.
 * This scanner does not claim USB interfaces, read reports, create virtual devices,
 * or change the existing Root/Shizuku input engine.
 */
data class UsbPeripheralInfo(
    val usbPath: String,
    val usbDeviceId: Int,
    val vendorId: Int,
    val productId: Int,
    val displayName: String,
    val manufacturer: String,
    val product: String,
    val interfaces: String,
    val hasHidInterface: Boolean,
)

data class AndroidInputInfo(
    val id: Int,
    val name: String,
    val descriptor: String,
    val vendorId: Int,
    val productId: Int,
    val sources: String,
    val isGamepad: Boolean,
    val isJoystick: Boolean,
    val isVirtual: Boolean,
)

data class UsbScanResult(
    val usbDevices: List<UsbPeripheralInfo>,
    val inputDevices: List<AndroidInputInfo>,
)

object UsbControllerScanner {
    fun scan(context: Context): UsbScanResult {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val usb = usbManager.deviceList.values
            .sortedWith(compareBy<UsbDevice>({ it.deviceName }, { it.deviceId }))
            .map { it.toInfo() }

        val input = InputDevice.getDeviceIds().mapNotNull { id ->
            InputDevice.getDevice(id)?.let { d ->
                val sources = d.sources
                AndroidInputInfo(
                    id = d.id,
                    name = d.name,
                    descriptor = d.descriptor,
                    vendorId = d.vendorId,
                    productId = d.productId,
                    sources = "0x%08x".format(sources),
                    isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD,
                    isJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK,
                    isVirtual = d.isVirtual,
                )
            }
        }.sortedBy { it.id }

        return UsbScanResult(usb, input)
    }

    private fun UsbDevice.toInfo(): UsbPeripheralInfo {
        val names = (0 until interfaceCount).map { index ->
            val intf = getInterface(index)
            "#${intf.id} class=${intf.interfaceClass} sub=${intf.interfaceSubclass} proto=${intf.interfaceProtocol}"
        }
        val hid = (0 until interfaceCount).any { getInterface(it).interfaceClass == 3 }
        val label = listOfNotNull(
            productName?.takeIf { it.isNotBlank() },
            manufacturerName?.takeIf { it.isNotBlank() },
        ).distinct().joinToString(" — ").ifBlank { "USB device" }
        return UsbPeripheralInfo(
            usbPath = deviceName,
            usbDeviceId = deviceId,
            vendorId = vendorId,
            productId = productId,
            displayName = label,
            manufacturer = manufacturerName.orEmpty(),
            product = productName.orEmpty(),
            interfaces = names.joinToString("; ").ifBlank { "No interfaces reported" },
            hasHidInterface = hid,
        )
    }
}
