# RMX3842 Android 16 validation notes

This document defines the first physical-device validation target for Orbit Virtual Space.

- Device: Realme 12 Pro 5G
- Model: RMX3842
- Platform: Android 16 / API 36 (verify on-device)
- CPU family: ARM64; verify `ro.product.cpu.abilist`
- App privilege level: ordinary third-party application, no root

## What can be validated without privileged firmware access

1. Device model, OS build, SDK level, ABI, and available camera IDs.
2. Orbit's own still-image and video preview.
3. Whether the VirtualDeviceManager class/service is visible to this app.
4. Whether a platform virtual-camera capability query exists and returns a result.
5. Whether the OS denies access due to missing privileged permission.

## Android 16 virtual-camera API details

Android 15 introduced virtual-camera support in the VirtualDevice framework, and Android 16 exposes virtual-device camera capability on the platform side. However, the newer static `VirtualDeviceManager.isVirtualCameraSupported()` query is documented as a later SDK extension, not an Android 16/API 36 baseline API. Orbit therefore probes it reflectively only when the method exists and otherwise reports the absence of that query rather than guessing.

Creating a virtual device requires `android.permission.CREATE_VIRTUAL_DEVICE`. AOSP marks this permission as `internal|role`, and the creation API is a protected system API. A normal third-party APK cannot obtain this permission through a runtime permission prompt. A visible VirtualDeviceManager service or existing virtual-device metadata is not proof that Orbit can create its own device.

## What a positive diagnostic does not prove

A visible API or a positive platform capability flag does not authorize this APK to create a VirtualDevice, register a virtual camera, or publish a camera HAL endpoint. Those operations depend on platform implementation and permissions. The app must show the distinction between "API detected" and "creation authorized".

## APK container status

The existing APK inspector is read-only. It parses package metadata and deletes its temporary copy. It does not install the APK, run it, isolate its UID, virtualize its Android framework services, or redirect its Camera API calls. These are separate runtime engineering milestones and must not be represented as complete.

## Device-side data collection

Run the following from an authorized ADB shell and attach the output to a test report:

```sh
getprop ro.product.model
getprop ro.product.device
getprop ro.build.version.release
getprop ro.build.version.sdk
getprop ro.build.fingerprint
getprop ro.product.cpu.abilist
service list | grep -i -E 'virtual|companion'
dumpsys -l | grep -i -E 'virtual|companion'
```

Do not publish serial numbers, account identifiers, or other personal device data in public issue reports.
