# ArCode Android

An Android-native adaptation project for [ArCode](https://github.com/e2sy/arcode-opensource).

## Goal
Bring the ArCode workspace to Android as a standalone APK, minimizing reliance on Termux. This is a port, not an Electron APK wrapper: Android-specific implementations are required for the engine runtime, terminal, filesystem access, Git, previews, and network controls.

## Current status
This repository is the Android port foundation. The first milestone is a reproducible Android build and a native app shell. ArCode desktop functionality is **not yet fully ported**.

| Capability | Android approach | Status |
|---|---|---|
| Workspace UI and navigation | Kotlin + Jetpack Compose | Foundation |
| AI sessions, streaming, model selection | OpenCode-compatible client/service layer | Planned |
| Local engine runtime | Android-compatible runtime investigation; no Termux dependency target | Research required |
| Terminal | Android process/PTY implementation with scoped permissions | Planned |
| File workspace | Storage Access Framework | Planned |
| Git and diff | Android-compatible Git implementation | Planned |
| DOCX/XLSX/PPTX previews | Android document preview modules | Planned |
| Themes and settings | Native Compose settings | Foundation |
| Egress Shield | Android network policy and explicit routing controls | Planned |

## Build
Open this repository in Android Studio, or run:
```bash
./gradlew assembleDebug
```
The GitHub Actions workflow builds a debug APK on pushes and pull requests. Download it from the workflow run's **Artifacts** section.

## Important technical note
ArCode desktop currently depends on Electron and native desktop modules. Linux ARM64 binaries are not automatically compatible with Android. A genuinely standalone Android app requires porting or replacing those pieces; simply embedding the desktop web UI would not provide the original engine or terminal features.

## Upstream and license
This project adapts the open-source ArCode project by its original contributors. Upstream is licensed under MIT; see [LICENSE](LICENSE). Original notices must be retained when upstream source is incorporated.
