# Orbit Camera Lab: non-root LSPatch proof of concept

## What is implemented

This standalone Android project builds two debug APKs:

- `demo-target`: an Orbit-owned Camera1 test app. It opens the physical camera, registers a Camera1 preview callback, decodes the callback's NV21 frames, and displays the callback output separately from the physical Surface preview.
- `hook-module`: an Xposed-compatible module intended to be loaded by an LSPatch-compatible patching workflow. It is hard-allowlisted to package `com.orbit.cameralab` and substitutes Camera1 preview-callback byte arrays with clearly synthetic moving color bars.

This is a non-root, app-scoped proof of concept. It is not a system camera replacement.

## Build locally

Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0, Gradle 8.11.1.

From the repository root:

```bash
gradle --no-daemon -p camera-lab :demo-target:assembleDebug :hook-module:assembleDebug
```

APK outputs:

- `camera-lab/demo-target/build/outputs/apk/debug/demo-target-debug.apk`
- `camera-lab/hook-module/build/outputs/apk/debug/hook-module-debug.apk`

GitHub Actions workflow: [camera-lab.yml](../.github/workflows/camera-lab.yml). It builds both APKs on pushes to `feature/lspatch-camera-replacement` and manual dispatch.

## Test procedure

1. Install Orbit Camera Lab Demo APK on a test phone.
2. Open it and grant the Android Camera permission when prompted.
3. Confirm the top Surface preview shows the physical camera and the lower callback output shows the physical camera image before patching.
4. Use a trusted LSPatch-compatible manager and its documented module workflow to patch only the Orbit Camera Lab Demo APK with the Orbit Camera Lab Hook module.
5. Install the patched demo as a separate test installation if Android allows it. Android package signing changes can prevent updating an existing install; back up app data first.
6. Enable the module for the patched `com.orbit.cameralab` package, launch the demo, and check the callback output for moving synthetic color bars.
7. The physical Surface preview is expected to remain the physical camera. Only callback byte arrays are replaced in this proof of concept.

Never patch an app unless you own it or have explicit authorization to modify and test it. Keep the original APK unchanged.

## Current technical limits

- Camera1 callback APIs only: `setPreviewCallback`, `setOneShotPreviewCallback`, and `setPreviewCallbackWithBuffer`.
- The hook replaces callback data only. It does not replace the native preview Surface or camera device.
- Camera2 and CameraX are not implemented. They use different capture-session and image-delivery paths; a Camera1 hook does not imply Camera2 support.
- The initial source is synthetic moving color bars, not MP4 decoding. A timestamped video-to-NV21 source is a later milestone.
- Some apps do not use Camera1 callbacks, and some camera configurations use formats other than NV21. Those cases are unsupported.
- Camera permission and a working physical camera are still required because the proof of concept hooks the callback path of an opened Camera1 device.
- LSPatch upstream is archived. Audit the patch manager and module source before installing; do not install unsigned or untrusted third-party builds.
- Repacking changes APK signing identity and may break signature permissions, app updates, split APKs, integrity checks, or app-specific security. No bypass is provided.

## Safety and privacy

The module has a fixed package allowlist for Orbit's own demo target. It does not hook other package names, hide camera use, suppress Android privacy indicators, or attempt to deceive identity, attendance, payment, banking, KYC, exam, or verification workflows. Test output is explicitly synthetic.

## Next milestones

1. Verify the two APKs build in CI.
2. Verify the Camera1 callback replacement on a physical Android device.
3. Add a video decoder that emits correctly sized NV21 frames with pacing and lifecycle cleanup.
4. Add a separate Camera2 research spike only for an Orbit-owned test app, with explicit support boundaries and tests.
