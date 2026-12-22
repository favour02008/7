# Favour Cast

**Built by Favour** — an Android screen-mirroring app for TVs on the same Wi-Fi network.

## Screen mirroring
- Tap **Mirror Screen** and approve Android's screen-capture permission prompt.
- Favour Cast starts a local receiver on the phone.
- Open the address shown in the app on the TV's web browser to view the live screen.
- Stop sharing from the app.

## Network
The phone and TV must be connected to the same local Wi-Fi network. The receiver uses HTTP on port 8765. Some routers isolate wireless clients; if the TV cannot load the address, check that client/AP isolation is disabled.

## Compatibility
The receiver streams the screen as a live MJPEG image feed. It does not currently transmit device audio. TV browsers must support multipart MJPEG images.

## Build
The project uses Java 17 and Android Gradle Plugin 8.7.3. Build the debug APK with `gradle assembleDebug`.

The CodeMagic workflow uses a **Mac mini M2** and exports the APK from `app/build/outputs/`.

---
**Favour Cast** · Built by Favour
