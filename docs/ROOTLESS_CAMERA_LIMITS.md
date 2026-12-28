# Rootless Camera API: supported scope and Android 16 boundary

Orbit currently provides a frame-source interface for Orbit-owned preview/rendering surfaces, a still-image source, a decoded-video source, and non-invasive Camera1/Camera2 hardware diagnostics.

## What an ordinary APK can do

- Read user-selected images/videos through Android's document/media picker.
- Decode and render those frames inside Orbit-owned surfaces.
- Enumerate camera hardware exposed to the app and report framework capability checks.
- Let an app developer integrate Orbit's frame-source contract into an app they own.

## What an ordinary APK cannot grant itself

- Register or replace the system camera HAL/provider.
- Add an init service or privileged camera service.
- Obtain signature/privileged permissions or silently create a system VirtualDevice.
- Inject code into unrelated application processes or force unmodified Camera1, Camera2, or CameraX apps to consume Orbit frames.

CameraX is a library abstraction over Camera2; it is not a system-wide virtual-camera endpoint.

## RMX3842 / Android 16 target

The target test device is Realme 12 Pro 5G (RMX3842), Android 16 / API 36. The exact regional firmware build must be recorded on-device. Android framework API presence alone does not establish that the retail firmware exposes the service to a normal app, nor that the app has permission to create a virtual device or publish a camera.

Orbit must treat VirtualDeviceManager and virtual-camera checks as capability diagnostics, not as an authorization bypass. If the service is absent or access is denied, report that limitation clearly.

## App Vault behavior and not implemented runtime

App Vault can enumerate launcher-visible apps and launch them normally in the host Android profile. The APK picker only parses APK metadata. Neither feature creates a private app instance.

The current build does not implement: It does not install or execute imported APKs in a separate UID/sandbox. A general-purpose app virtualization runtime requires package/resource loading, process and storage isolation, activity/task and service lifecycle handling, permission mediation, and extensive compatibility testing. The public Android SDK does not provide a drop-in API for this.

No root, LSPosed, Zygisk, hidden APIs, or privileged permissions are assumed by the supported Orbit app.

A successful CI build is not evidence of physical-device compatibility or arbitrary third-party camera replacement.
