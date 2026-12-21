# Favour Cast

**Built by Favour** — an Android app for discovering compatible TVs and media displays on the same Wi-Fi network.

## Features
- Automatically scans the local network for DLNA / UPnP media renderers.
- Shows discovered device names, manufacturer, model and network address.
- Manual rescan with a modern dark interface.
- App identity and author credit: **Built by Favour**.

## Build
The project uses Java 17 and Android Gradle Plugin 8.7.3. Build the debug APK with the command gradle assembleDebug.

The CodeMagic workflow uses a **Mac mini M2** and exports the APK from app/build/outputs/.

## Compatibility note
This version implements DLNA / UPnP device discovery. Finding a TV does not automatically mean it accepts Android screen mirroring. Chromecast, AirPlay, Miracast and vendor-specific receiver support are separate integrations and are not claimed by this discovery build.

---
**Favour Cast** · Built by Favour
