# LSPatch Camera Replacement — implementation plan

## Status

Planning scaffold only. No camera-hook implementation is claimed by this document.

Target branch: `feature/lspatch-camera-replacement`

## Goal

Provide an opt-in, non-root camera test workflow for APKs that the device owner is authorized to modify. The first implementation target must be an Orbit-owned sample camera app. Do not claim compatibility with arbitrary third-party apps.

## Important platform constraints

- LSPatch is an APK repackaging/injection approach; it does not create a system-wide camera provider.
- The patched target is a separately signed APK. Existing app data/signature relationships, updates, split APK delivery, integrity checks, and app-to-app signature permissions can prevent installation or operation.
- The upstream LSPosed/LSPatch repository is archived. Pin and audit any maintained fork before depending on it; do not silently download executable artifacts from unverified sources.
- Camera1 and Camera2 are different API surfaces. CameraX normally sits above Camera2. A hook that only intercepts `Camera.open()` does not implement Camera2 replacement.
- Android camera frames are delivered through buffer/Surface pipelines. A reliable implementation must handle session lifecycle, sizes, formats, timestamps, orientation, rotation, backpressure, and resource cleanup.
- LSPatch cannot patch the Android camera HAL or force unrelated unmodified apps to consume a virtual camera stream.

## Safe initial scope

1. Build an Orbit-owned camera demo app with an explicit test mode and a visible "Synthetic camera source" indicator.
2. Add a local video/image source picker using Android's Storage Access Framework.
3. Define a source abstraction that emits timestamped frames and owns its decoder lifecycle.
4. Implement and test the Camera1 path only if the demo app uses Camera1.
5. Implement Camera2 separately for the demo app's Camera2 path; do not infer Camera2 support from Camera1 tests.
6. Add a package allowlist for the Orbit-owned demo target. Require an explicit user action to patch/install.
7. Preserve the original APK and never overwrite it. Clearly label the patched output and explain that it has a different signing certificate.
8. Add tests for pause/resume, rotation, frame pacing, decoder errors, permission denial, and app update/reinstall behavior.

## Explicit non-goals

- No root, Magisk, Zygisk, LSPosed system install, hidden API abuse, or privileged service.
- No stealth installation, hiding the module, bypassing app integrity/security controls, or evading camera-use indicators.
- No camera substitution intended to misrepresent a person's identity or presence in banking, payment, KYC, attendance, exam-proctoring, or other verification flows.
- No promise that WhatsApp, IMO, Messenger, or other unmodified apps will accept the patched APK.

## Proposed repository layout

```
docs/
  LSPATCH_CAMERA_REPLACEMENT.md
camera-lab/
  README.md
  demo-target/       # Orbit-owned camera test app
  hook-module/       # package-scoped test hook, added after API audit
  test-fixtures/     # synthetic clips and test metadata; no personal media
```

## Acceptance criteria

- The unmodified Orbit app still builds and runs.
- The demo target clearly displays when synthetic frames are active.
- Only the explicitly allowlisted Orbit demo package is eligible for patching.
- Camera1 and Camera2 are reported and tested independently.
- The UI reports unsupported target APIs and patch/install failures honestly.
- CI builds the existing Orbit APK and, once implemented, the demo target/module separately.
- Device testing is recorded for the actual Android version and ABI; a successful CI build alone is not proof of camera replacement.

## Next engineering step

Audit the Orbit camera frame-source interfaces and create the Orbit-owned Camera1/Camera2 demo target before adding LSPatch injection. This keeps the first proof-of-concept testable and avoids breaking the existing application.
