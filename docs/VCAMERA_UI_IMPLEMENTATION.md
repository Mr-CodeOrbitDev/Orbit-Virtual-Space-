# VCamera-inspired Orbit UI

The Android Compose UI follows the supplied VCamera Live Assist reference: deep blue radial background, cyan accents, translucent glass panels, rounded controls, six primary screens, floating in-app HUD, and a five-position bottom navigation bar.

## Screens
- Start / onboarding
- Home dashboard with search, category chips, and two-column quick modules
- App Vault / app workspace
- Live Feed local media preview and controls
- Media Tools
- Engine Settings and read-only camera diagnostics

## Functional wiring
- Start and navigation controls switch Compose screens.
- Search and category filters update the visible module cards.
- Media picker uses Android's Storage Access Framework and the existing Media3 preview.
- Rotate and repeat controls affect the selected local preview.
- Floating HUD is an in-app overlay; it does not request draw-over-other-apps permission.
- APK selection remains read-only inspection.

## Deliberate platform and safety boundaries
- App shortcuts are not app clones; they do not run inside an isolated Android guest OS.
- The Live Feed screen controls a local preview only. The UI does not claim to inject frames into unrelated apps or the system camera provider.
- No stealth icon disguise, hidden background behavior, camera-permission bypass, GPS/device-identity spoofing, or identity/voice impersonation is implemented.
- Camera capability screens report diagnostics only. A normal third-party APK cannot install a privileged camera HAL or silently replace another app's camera feed.

## Build
Pushes to `main` and `feature/lspatch-camera-replacement` run `.github/workflows/build.yml` and publish the debug APK artifact after CI succeeds.
