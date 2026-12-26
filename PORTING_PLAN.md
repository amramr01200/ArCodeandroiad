# Android port plan

The desktop app is not an Android runtime. Work is split into verifiable milestones:

1. **Build foundation:** native Kotlin/Compose app, Android manifest, CI APK artifact.
2. **Protocol/client:** implement OpenCode-compatible API client, streaming events, model/provider selection, session CRUD and history.
3. **Engine:** determine a supported Android-native way to package/run the engine. Do not assume Linux ARM64 executables work on Android; validate ABI, Bionic compatibility, subprocess behavior, storage and background execution.
4. **Workspace tools:** scoped file access, terminal/PTY abstraction, Git operations and diff viewer.
5. **Document previews:** Android preview/rendering for DOCX, XLSX and PPTX with license review for each dependency.
6. **Network safety:** implement Android-aware egress controls and explicit user-visible routing.
7. **Parity tests:** compare each Android capability against the upstream desktop behavior; mark unsupported features clearly.

A feature is only marked complete after implementation and a build/test proving it works. The current first commit is only the Android foundation.

## Termux integration (implemented; device verification pending)

- The Android Terminal screen now sends user-entered commands to Termux through the official `com.termux.RUN_COMMAND` service.
- ArCode declares `com.termux.permission.RUN_COMMAND` and package visibility for `com.termux`.
- The user must enable `allow-external-apps=true` in Termux's `~/.termux/termux.properties` and grant ArCode the Termux command permission in Android app permissions.
- Commands open in a Termux terminal session. This first bridge does not yet stream terminal output back into the ArCode screen and requires Termux to be installed.
- The launcher now uses an adaptive black, gold and silver vector icon.
- CI build and on-device permission/command execution tests are still required before calling this integration verified.
