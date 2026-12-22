# Favour Cast

**Built by Favour** — an Android companion app focused on native wireless screen sharing, with LG Smart TVs as the primary target.

## Connect to an LG TV
1. Connect the phone and LG TV to the same Wi-Fi network.
2. On the LG TV, open **Screen Share** and leave it ready to receive a connection.
3. In Favour Cast, scan the network. Detected DLNA/UPnP TVs are listed when they advertise that service.
4. Tap **Open Wireless Display** (or a device's **Connect** action) to open the Android system wireless-display settings.
5. Select the LG TV in the system list and accept the connection on the TV if prompted.

## Important compatibility notes
- Favour Cast does not use a TV web browser or ask you to enter an IP address.
- Android owns Miracast / Wi-Fi Display discovery, pairing, video and audio transport. Android does not provide a supported public API for an ordinary third-party app to silently start a Miracast session or force a particular TV to connect. The app therefore hands off to the phone's system wireless-display screen.
- The TV's **Screen Share** feature is a good sign, but the phone must also support Miracast / Wi-Fi Display as a sender. Some Android devices omit this feature or use a different casting technology.
- DLNA/UPnP discovery is shown as supplementary network discovery. Finding a TV through DLNA does not prove that it supports Miracast.
- Audio is carried by the native wireless-display connection when the phone, TV and Android implementation support it. Favour Cast cannot guarantee audio capture or playback on every device.
- Protected content may be blocked from mirroring by the app or streaming service.

## Build
The project uses Java 17 and Android Gradle Plugin 8.7.3. Build the debug APK with `gradle assembleDebug`.

The CodeMagic workflow uses a **Mac mini M2** and exports the APK from `app/build/outputs/`.

---
**Favour Cast** · Built by Favour
