# Orbit Virtual Space

A non-root Android media workspace and camera-capability diagnostic starter.

## Included in this repository

- App Vault enumerates launcher-visible installed apps through Android package visibility and launches them normally in the host Android profile.
- APK metadata inspection using Android's package parser. Imported APKs are inspected only; they are not installed, executed, modified, or cloned by Orbit.
- System Photo Picker / Storage Access Framework selection for local images and videos.
- Media3 video preview with playback controls and repeat mode.
- Image preview and rotation controls.
- Runtime diagnostics for declared camera hardware features and Android VirtualDevice / virtual-camera capability APIs when exposed by the device.
- Camera1/Camera2 physical hardware inventory for device diagnostics.
- Rootless still-image and decoded-video frame-source interfaces for Orbit-owned preview/runtime surfaces.
- Explicit platform-boundary documentation and an RMX3842 / Android 16 test plan.
- GitHub Actions debug APK build.

## Target device

Primary validation target: **Realme 12 Pro 5G (RMX3842), Android 16 / API 36, ARM64**. Confirm the installed regional firmware and ABI on the handset before treating any capability as available.

## Virtual camera compatibility: important platform boundary

The app currently provides a **local media preview**, not a system-wide virtual camera. Selecting a video here does not replace the camera feed in IMO, WhatsApp, or another unrelated app.

Android's platform virtual-camera stack is built around a virtual-camera HAL/service, the system VirtualDeviceManager, a virtual-camera owner/producer, and a consumer app using Camera2/CameraX, NDK, or camera1. Availability and access depend on the Android system image, device implementation, and platform permissions. A regular third-party APK cannot add an init service, install a camera HAL, grant itself privileged permissions, or silently replace another app's camera stream.

The capability panel reports what can be detected at runtime. A positive platform capability report is not, by itself, proof that this app has permission to create a virtual device or publish a virtual camera.

## App Vault and APK import

App Vault now lists launcher-visible apps on the device and opens them through Android's normal launch intents. The APK picker is an inspector only. Imported APKs are not installed or executed by Orbit. This project does **not** yet implement a general-purpose Android app virtualization runtime. An APK file cannot be safely cloned into an independent Android UID/sandbox by simply parsing its manifest or launching its activities from this app. A true app-container product requires a separately engineered runtime, package/resource loading, process and storage isolation, lifecycle management, permission mediation, and compatibility work. Android's normal SDK does not let an ordinary app impersonate the package installer or grant another app arbitrary runtime privileges.

Do not describe the App Vault launcher or APK inspector as an app clone feature.

## CodeOrbit-CAM engine integration audit

The candidate VirtualApp-derived engine has been reviewed for integration risks. It is not yet embedded in Orbit: its legacy Android build, host application shell, Android 14–16 runtime risks, and lack of a camera-feed replacement implementation require a staged port. See [the integration audit](docs/CODEORBIT_CAM_INTEGRATION_AUDIT.md). Do not treat the existing App Vault or media preview as virtual app execution or camera injection.

## LSPatch camera replacement work

Development is tracked on branch `feature/lspatch-camera-replacement`. A standalone Camera Lab proof of concept contains an Orbit-owned Camera1 demo target and a package-allowlisted LSPatch/Xposed hook module that substitutes only callback frame bytes with synthetic color bars. It does not replace the native preview Surface, Camera2, CameraX, or the system camera provider. See [Camera Lab build and test instructions](docs/LSPATCH_CAMERA_REPLACEMENT.md) and the [Camera Lab source](camera-lab/). The project must pass CI and physical-device testing before compatibility can be claimed.

## Build

1. Open the repository in Android Studio.
2. Use JDK 17.
3. Install the Android SDK Platform required by the workflow, Build Tools, CMake 3.22.1, and the configured NDK.
4. Sync Gradle and run the `:app` configuration.

GitHub Actions builds a debug APK on pushes to the configured branches and on manual dispatch. The artifact is named `VirtualSpace-Debug-APK`.

## Project structure

- `MainActivity.kt`: Compose UI and media/APK picker flows.
- `ApkInspector.kt`: read-only APK metadata inspection.
- `InstalledAppRepository.kt`: launcher-visible app discovery and normal host-profile launching.
- `CameraCapabilityProbe.kt`: non-invasive device and platform capability detection.
- `camera/`: Orbit-owned frame-source contract, still/video sources, and Camera1/Camera2 hardware diagnostics.
- `docs/ROOTLESS_CAMERA_LIMITS.md`: supported scope and Android platform limitations.
- `docs/CAMERA_API_TEST_PLAN.md`: RMX3842 / Android 16 target-device verification checklist.
- `docs/LSPATCH_CAMERA_REPLACEMENT.md`: non-root LSPatch camera replacement plan and constraints.
- `MediaPicker.kt`: SAF media selection and metadata.
- `MediaPreview.kt`: Media3 video and image preview.
- `NativeBridge.kt` / `native_renderer.cpp`: optional OpenGL ES capability probe scaffold.

## Device verification

The runtime capability report is device-specific. Test on the RMX3842 handset and check the displayed VirtualDeviceManager and virtual-camera capability lines. The debug build alone does not validate camera publishing, isolated app execution, or compatibility with third-party apps.
