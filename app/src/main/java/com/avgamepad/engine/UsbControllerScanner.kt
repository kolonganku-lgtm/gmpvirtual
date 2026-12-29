
package com.avgamepad.engine

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.view.InputDevice

/**
 * Read-only USB and Android input-device scanner.
 *
 * This scanner does not claim USB interfaces, read HID reports,
 * create virtual devices, or modify the existing Root/Shizuku engine.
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

        val usbManager =
            context.getSystemService(Context.USB_SERVICE) as UsbManager

        val usbDevices: List<UsbPeripheralInfo> =
            usbManager.deviceList.values
                .toList()
                .sortedWith(
                    compareBy<UsbDevice>(
                        { device -> device.deviceName },
                        { device -> device.deviceId }
                    )
                )
                .map { device: UsbDevice ->
                    device.toInfo()
                }

        val inputIds: List<Int> =
            InputDevice.getDeviceIds().toList()

        val inputDevices: List<AndroidInputInfo> =
            inputIds
                .mapNotNull { inputId: Int ->
                    val device: InputDevice? =
                        InputDevice.getDevice(inputId)

                    if (device == null) {
                        null
                    } else {
                        val sources: Int = device.sources

                        AndroidInputInfo(
                            id = device.id,
                            name = device.name,
                            descriptor = device.descriptor,
                            vendorId = device.vendorId,
                            productId = device.productId,
                            sources = "0x%08x".format(sources),

                            isGamepad =
                                (sources and InputDevice.SOURCE_GAMEPAD) ==
                                    InputDevice.SOURCE_GAMEPAD,

                            isJoystick =
                                (sources and InputDevice.SOURCE_JOYSTICK) ==
                                    InputDevice.SOURCE_JOYSTICK,

                            isVirtual = device.isVirtual,
                        )
                    }
                }
                .sortedBy { info: AndroidInputInfo ->
                    info.id
                }

        return UsbScanResult(
            usbDevices = usbDevices,
            inputDevices = inputDevices
        )
    }

    private fun UsbDevice.toInfo(): UsbPeripheralInfo {

        val interfaceNames: List<String> =
            (0 until interfaceCount).map { index: Int ->

                val usbInterface = getInterface(index)

                "#${usbInterface.id} " +
                    "class=${usbInterface.interfaceClass} " +
                    "sub=${usbInterface.interfaceSubclass} " +
                    "proto=${usbInterface.interfaceProtocol}"
            }

        val hasHidInterface: Boolean =
            (0 until interfaceCount).any { index: Int ->
                getInterface(index).interfaceClass == 3
            }

        val label: String =
            listOfNotNull(
                productName?.takeIf { name -> name.isNotBlank() },
                manufacturerName?.takeIf { name -> name.isNotBlank() }
            )
                .distinct()
                .joinToString(" — ")
                .ifBlank { "USB device" }

        return UsbPeripheralInfo(
            usbPath = deviceName,
            usbDeviceId = deviceId,
            vendorId = vendorId,
            productId = productId,
            displayName = label,
            manufacturer = manufacturerName.orEmpty(),
            product = productName.orEmpty(),
            interfaces = interfaceNames.joinToString("; ")
                .ifBlank { "No interfaces reported" },
            hasHidInterface = hasHidInterface,
        )
    }
}
