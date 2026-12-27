# Rootless Camera API: supported scope

Orbit provides a frame-source interface for Orbit-owned preview/rendering surfaces, a still-image source, a decoded-video source, and non-invasive Camera1/Camera2 hardware diagnostics.

An ordinary Android 11 application cannot register or replace the system camera HAL/provider, add an init service or privileged camera service, or inject code into unrelated application processes. It therefore cannot force an unmodified third-party Camera1, Camera2, or CameraX app to consume Orbit frames.

CameraX is a library abstraction over Camera2; it is not a system-wide virtual-camera endpoint.

A developer-controlled app can integrate Orbit's CameraFrameSource and render frames in its own preview/processing pipeline. Other apps must use their documented media import/attachment flow or a user-visible camera intent where supported.

Target: Android 11/API 30 and arm64 devices. No root, LSPosed, Zygisk, hidden APIs, or privileged permissions are required.

This source commit is not a claim of a tested APK build or arbitrary third-party camera compatibility. GitHub Actions and physical-device testing remain required.
