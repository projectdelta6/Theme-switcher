import Foundation
import IOKit
import IOKit.hid

/// HID Sensor usage page and illuminance usage
let kHIDPage_Sensor: UInt32 = 0x20
let kHIDUsage_SensorData_Light_Illuminance: UInt32 = 0x04D1

func readAmbientLightHID() -> Int? {
    let manager = IOHIDManagerCreate(kCFAllocatorDefault, IOOptionBits(kIOHIDOptionsTypeNone))

    let matching: [String: Any] = [
        kIOHIDPrimaryUsagePageKey as String: kHIDPage_Sensor
    ]
    IOHIDManagerSetDeviceMatching(manager, matching as CFDictionary)

    guard IOHIDManagerOpen(manager, IOOptionBits(kIOHIDOptionsTypeNone)) == kIOReturnSuccess else {
        return nil
    }
    defer { IOHIDManagerClose(manager, IOOptionBits(kIOHIDOptionsTypeNone)) }

    guard let deviceSet = IOHIDManagerCopyDevices(manager) as? Set<IOHIDDevice> else {
        return nil
    }

    for device in deviceSet {
        guard let elements = IOHIDDeviceCopyMatchingElements(
            device, nil, IOOptionBits(kIOHIDOptionsTypeNone)
        ) as? [IOHIDElement] else {
            continue
        }

        for element in elements {
            let usagePage = IOHIDElementGetUsagePage(element)
            let usage = IOHIDElementGetUsage(element)

            if usagePage == kHIDPage_Sensor && usage == kHIDUsage_SensorData_Light_Illuminance {
                var valueRef: Unmanaged<IOHIDValue> = Unmanaged.passUnretained(
                    unsafeBitCast(0, to: IOHIDValue.self)
                )
                guard IOHIDDeviceGetValue(device, element, &valueRef) == kIOReturnSuccess else {
                    continue
                }
                return IOHIDValueGetIntegerValue(valueRef.takeUnretainedValue())
            }
        }
    }

    return nil
}

if let lux = readAmbientLightHID() {
    print(lux)
} else {
    fputs("error: could not read ambient light sensor\n", stderr)
    exit(1)
}
