# Camera API test plan (MI 9 / Android 11)

1. Build the debug APK using the repository GitHub Actions workflow.
2. Install on Android 11/API 30.
3. Confirm physical camera IDs appear in diagnostics.
4. Select an image and validate Orbit's own preview path.
5. Select a short MP4 and validate decoded frames, looping, and stop behavior.
6. Rotate the device and check preview orientation.
7. Test low-memory behavior and source stop/restart.
8. Record frame drops and memory use on-device.

These tests do not validate camera replacement in WhatsApp, Messenger, IMO, or other unmodified apps. That capability is outside the public Android SDK for ordinary apps.
