# Camera API test plan (Realme 12 Pro 5G RMX3842 / Android 16)

## Target profile

- Device: Realme 12 Pro 5G
- Model: RMX3842
- SoC: Qualcomm Snapdragon 6 Gen 1
- ABI expected: arm64-v8a (verify on the actual handset)
- OS target: Android 16 / API 36 (verify the installed build in Settings and with getprop)
- App execution: ordinary, non-root third-party APK

## Phase A — identify the actual platform build

Record these values from the test phone before interpreting capability results:

```sh
getprop ro.product.model
getprop ro.product.device
getprop ro.build.version.release
getprop ro.build.version.sdk
getprop ro.build.fingerprint
getprop ro.product.cpu.abilist
```

Do not infer Android 16 support from the model number alone; regional firmware and staged OTA rollout can differ.

## Phase B — Orbit-owned media and camera diagnostics

1. Build and install the debug APK from the current branch.
2. Open Orbit's camera/device diagnostics and record the Android release/API, camera IDs, VirtualDeviceManager availability, and virtual-camera capability result.
3. Confirm physical camera IDs appear. This only confirms enumeration, not successful camera open or virtual-camera publishing.
4. Select a still image and validate Orbit's own preview path.
5. Select a short MP4 and validate decoded frames, looping, and stop behavior.
6. Rotate the device and check preview orientation.
7. Test low-memory behavior and source stop/restart.
8. Record frame drops, memory use, and any Android permission/service errors.

## Phase C — platform capability checks

Use the app's capability report first. Optional ADB diagnostics:

```sh
service list | grep -i -E 'virtual|companion'
dumpsys -l | grep -i -E 'virtual|companion'
pm list features | grep -i camera
```

A missing service or denied API means this ordinary app cannot create a system virtual device on that firmware. Do not attempt to bypass platform permissions or write to protected camera HAL/system locations.

## Acceptance boundaries

- Passing Phase B validates Orbit's own media preview and device diagnostics only.
- A positive VirtualDeviceManager/capability probe is not proof that Orbit is authorized to create a VirtualDevice or publish a virtual camera.
- This plan does not validate camera replacement in WhatsApp, Messenger, IMO, or other unmodified third-party apps.
- General APK execution inside an isolated virtual Android runtime is not implemented by the current APK inspector. Do not describe APK metadata inspection as app installation, cloning, or execution.
