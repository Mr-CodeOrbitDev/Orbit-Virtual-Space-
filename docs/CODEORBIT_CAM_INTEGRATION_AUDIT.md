# CodeOrbit-CAM Engine Integration Audit

**Status:** audited; integration is gated, not yet embedded.
**Target host:** Orbit Virtual Space (AGP 8.9.2, Kotlin 2.1.10, compileSdk 35, minSdk 26).
**Candidate engine:** `Mr-CodeOrbitDev/CodeOrbit-CAM` (VirtualApp-derived; reviewed at commit `1843babf6c365d9458ba42081e672ebc6fd16a9c`).
**Primary device target:** Realme 12 Pro 5G (RMX3842), Android 16 / API 36, ARM64.

## Findings

### What the candidate actually contains

The candidate includes a substantial VirtualApp-derived runtime:
- `VirtualCore`, `VAppManagerService`, `VPackageManagerService`, `VClientImpl` and Binder/AIDL service contracts.
- Virtual package parsing/installation, virtual process startup, activity/service stubs and package/storage redirection.
- A JNI library (`libva++.so`) built through ndk-build, including IOUniformer/VMPatch and ARM64 inline-hook code.
- The host application initializes `VirtualCore` in `XApp.attachBaseContext()`.

This is a genuine virtualization-engine codebase, but repository documentation is not proof that every advertised capability works on current retail Android firmware.

### Blocking integration incompatibilities

1. **Build-system mismatch**
   - Candidate wrapper: Gradle 7.5.
   - Candidate root plugin: AGP 7.4.2; library compileSdk 30; application compileSdk 34.
   - Candidate library uses NDK 21.4.7075529 and ndk-build.
   - Orbit uses AGP 8.9.2, Kotlin 2.1.10, compileSdk 35, Java 17 and CMake 3.22.1.
   - Candidate Gradle properties disable AndroidX and Jetifier. Its app depends on Android Support 28.0.0.
   - Directly including the old app or library as a project dependency is not a safe integration strategy without a deliberate AndroidX/build migration.

2. **Application-shell collision**
   - Candidate application entry point is `io.virtualapp.XApp`, with its own manifest, activities, providers, stub components and process configuration.
   - Orbit's application ID/namespace is `com.virtualspace` and its Compose `MainActivity` is the existing product shell.
   - Replacing Orbit's manifest or app module with the candidate app would discard Orbit's current UI and build configuration. The candidate app shell must not be copied over Orbit.

3. **Android 14–16 runtime risk**
   - Candidate `docs/KNOWN-ISSUES.md` acknowledges Epic/SandHook incompatibility on API 34+, hidden-API bypass failure risk on API 35–36, background activity launch restrictions, Binder hook failures, DEX loading restrictions and SELinux denials.
   - Candidate's documented primary test environment is Android 15 x86_64 emulator. This is not RMX3842/Android 16 device validation.
   - Its own documentation says cloned apps share the host app's SELinux context; virtual app identity is not an OS-enforced independent UID/security domain.

4. **Camera replacement is not supplied by this engine**
   - The candidate source tree contains no dedicated Camera1/Camera2/CameraX replacement module or camera-frame provider integration.
   - The presence of general Java/native hooking code does not prove a working virtual camera.
   - Orbit's current Camera Lab remains a limited, allowlisted Camera1 callback-frame proof of concept. It does not establish Camera2, CameraX, native Surface, or system-wide camera replacement.

5. **Licensing and dependency review**
   - The candidate repository contains an Apache License 2.0 file. Before vendoring or redistributing source, retain required notices and review the licenses/attributions of bundled native and third-party dependencies separately.

## Integration decision

Do not add the candidate's legacy `:app` module to Orbit and do not claim that the engine is integrated. The safe route is to port the engine into an isolated Android library/module while keeping Orbit's Compose app module and manifest as the host shell.

## Required port sequence

1. Freeze a source snapshot and preserve upstream attribution/license notices.
2. Inventory all Java, AIDL, resource, manifest, provider, activity-stub, service-stub and native dependencies used by the engine.
3. Migrate the library build to the Orbit toolchain, AndroidX, Java 17 and a compatible NDK build. Resolve duplicate platform stubs/resources and manifest merger conflicts.
4. Port package parsing and storage paths to scoped-storage-era APIs; remove reliance on deprecated writable external paths.
5. Audit hidden API access and Binder/ActivityManager hooks against API 35/36. A build pass is not runtime compatibility proof.
6. Add a consent-based Orbit adapter for import, install, list, launch, stop and uninstall. The UI must report unsupported operations instead of silently falling back to normal host-profile launching.
7. Add instrumentation tests for engine startup, APK import, package listing, process launch/stop, data separation, permissions and crash recovery.
8. Only after those gates pass, design camera replacement as a separate feature with explicitly supported APIs and per-app opt-in. Do not reuse generic hooks as a claim of virtual-camera support.
9. Run GitHub Actions and then validate on the physical RMX3842 / Android 16 handset. Record logs and test outcomes; do not infer device success from emulator builds.

## Current Orbit capability truth

Until the above gates pass:
- App Vault's installed-app entries launch in the normal Android host profile.
- APK import is inspection/Android Package Installer handoff, not virtual installation.
- Media selection is an Orbit-owned preview source, not a feed injected into another app.
- Camera capability probes report platform/device availability, not permission to publish a virtual camera.

This audit intentionally preserves Orbit's current UI and prevents unsupported virtualization/camera claims.


## Port phase 1 completed: Orbit engine boundary

The Orbit repository now contains an isolated `:virtualization-engine` Android library module:
- `VirtualAppEngine` defines install/list/launch/stop/uninstall operations independently of Compose UI.
- `EngineStatus` and `EngineAvailability` expose readiness without implying that a runtime is present.
- `UnavailableVirtualAppEngine` is the fail-closed implementation. It rejects virtual operations and never silently falls back to launching a package in the host profile.
- App Vault displays the engine readiness state. Existing installed-app shortcuts remain explicitly host-profile shortcuts.
- The module is included from `settings.gradle.kts` and consumed by the app module.

**This is an integration seam, not the VirtualApp runtime port.** No CodeOrbit-CAM Java/AIDL/JNI runtime sources have been vendored or executed yet. The next phase is source migration and API 35/36 compatibility work, beginning with manifest/provider/stub inventory and native ABI/build migration.


### Additional camera-hook finding (source-level clarification)

A deeper native-source inspection found a Camera1 hook path that the initial tree-level scan did not expose:
- `NativeMethods.init()` reflectively searches several legacy `android.hardware.Camera.native_setup(...)` signatures.
- `NativeEngine.launchEngine()` passes that reflected method and a signature selector into JNI.
- `VMPatch.cpp` replaces the native function pointer and rewrites the package-name argument to the Orbit/CodeOrbit host package before calling the original camera setup method.

This is **not a virtual camera source**. It does not supply frames, replace the Camera HAL/provider, or implement Camera2/CameraX. It is a low-level Camera1 native-setup/package-identity hook that depends on ART method-layout/native-function offsets. The source itself skips hooking when it cannot determine a native offset or detects a translation layer. That makes it especially important to validate on API 36/ARM64 before enabling it; it must remain disabled by default until verified.
