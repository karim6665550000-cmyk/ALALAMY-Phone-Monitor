# ALALAMY Next Generation — Product Requirements

## Project direction
A clean, new-generation Android application under the ALALAMY / فخرى العالمى brand. This work lives on branch `alalamy-nextgen-rebuild`; the existing `main` branch remains untouched as the legacy reference. Rebuild the experience and module architecture rather than patching the old home screen.

## Design
- Entirely new visual identity for the app UI and every in-app tool icon; do not reuse the old icon grid.
- Premium dark sci-fi / technical aesthetic, polished Arabic RTL layout, consistent icon family, clear status indicators, responsive cards, useful empty/loading/error states.
- Brand text: فخرى العالمى / ALALAMY.
- Intro/splash before home. Home should be organized and uncluttered; device status belongs in its own icon/page, not as a large home status panel.
- Each feature opens as an independent module with its own state, lifecycle, permissions, progress, errors, and return navigation.
- Confirm before app exit (Exit / Cancel).
- No AI assistant/Gemini feature and no electronic payments.

## Required modules
1. Phone cleaner / storage care: scan temporary files, show exactly what can be safely removed, clean only app-owned cache and files that Android permits. Never promise clearing other apps' private data or silently delete user photos/videos/documents.
2. Device health: accurate Android-exposed battery, storage, memory, connectivity and device information; show unavailable readings honestly.
3. RAM monitor: display system memory usage and Android-managed limits; do not pretend to force-free other apps' RAM.
4. Wi-Fi monitor: current connection, signal/link details when Android exposes them, local network diagnostics, upload/download/latency monitoring, permissions and clear limitations. Do not claim to enumerate all router clients unless supported by router/admin integration.
5. File manager: user-selected folders/files through Android Storage Access Framework; preview/organize permitted content.
6. Device-to-device transfer / phone copy: send and receive files, multi-file transfer, progress/speed, integrity validation, retry/error handling, Wi-Fi Direct primary and Bluetooth fallback where supported.
   - A connected session must remain open between files and after a transfer; do not disconnect automatically after a successful file.
   - Disconnect only after explicit user action, app teardown, or actual remote/system link loss. Provide a clear manual disconnect control and persistent connection state.
   - Discover peers on user request, show nearby permission requirements, handle BUSY/stale Wi-Fi Direct groups, repeated connect/disconnect/reconnect, and repeated transfers without restarting the app.
   - Server accept loops and client socket ownership must be explicit; never retain stale sockets. Do not close a healthy stream at end-of-file if the protocol expects another file on that same session.
   - Validate transfer framing, file size, stream completion, SHA-256, cancellation, storage capacity, and cleanup of partial files. Test two devices with multiple files and reconnection.
7. Bluetooth / earbuds discovery: discover paired and nearby supported devices; show name/type and battery only when exposed by standard profiles/services or manufacturer APIs. Media controls and ANC/transparency only when device supports them. Never promise universal support for every brand.
8. Device tests: screen colors/touch, sensors, camera launch and other safe diagnostics supported by Android.
9. App manager: list/search/open app details and Android-supported management actions; explain system restrictions.
10. Privacy/security checks: transparent Android settings and permission checks; no false malware-scanner claims.

## Engineering and reliability
- Modular architecture; separate UI, domain/service logic, platform adapters, and transfer protocol.
- Explicit lifecycle cleanup; no UI-thread blocking; bounded executors; cancellation and timeouts.
- Permission handling by Android version, graceful unsupported-feature states, manufacturer variation handling.
- Every control must have a real action; no decorative/nonfunctional buttons.
- Automated build, lint/static checks where available, unit tests for parsing/protocol/state transitions, and integration test plan.
- Do not call a build success a device test. Verify APK integrity and report exact test coverage.
- Never claim “cannot fail” or universal compatibility. Aim for robust recovery, transparent limitations, and no silent failures.
- Release builds require signing configuration; do not mislabel unsigned release artifacts as install-ready.
