# SoftAp Next

[简体中文](README_zh.md) · Android 11+ · Modern Xposed API 102

[Download signed APK](https://github.com/tentzflip-max/SoftAp-Next/releases/latest) · [Changelog](CHANGELOG.md)

Set a separate IPv4 gateway for Wi-Fi hotspots, USB, Bluetooth, Ethernet and Wi-Fi Direct with LSPosed.

<img src="docs/light.png" width="280" alt="Light"> <img src="docs/dark.png" width="280" alt="Dark">

An independent MIT-licensed derivative of [XhyEax/SoftApHelper](https://github.com/XhyEax/SoftApHelper/tree/331f17a5215e8f3e3e3414e512c9fa4aded3b10b). Choose a private IPv4 gateway for each Android sharing mode. Android handles client leases.

Tested on a Galaxy Z Flip5 with Android 17 and LSPosed 2.2.3. Hotspot gateways, local conflict fallback, MAC rotation and P2P GO addressing were verified. USB, Bluetooth, Ethernet and DHCP metering packets still need verification. Screenshots show the disconnected state.

## Setup

1. Install a signed build of `dev.softaphelper.next`. Disable the original module if installed. Its settings stay separate.
2. Enable Next in LSPosed with API 102 support. Select System Framework and your installed Tethering package. Reboot.
3. Open Next from the launcher or manager. Select a network, edit its gateway and save. Restart that sharing mode manually.
4. To roll back, disable Next, re-enable your original module with its previous scope and reboot.

| Mode | Default gateway |
| --- | --- |
| Wi-Fi hotspot | 192.168.43.1 |
| USB (RNDIS and NCM) | 192.168.42.1 |
| Bluetooth | 192.168.44.1 |
| Ethernet | 192.168.45.1 |
| Wi-Fi Direct group owner | 192.168.46.1 |

All gateways use a fixed /24 prefix. Enter an RFC 1918 address ending in 1–254. An overlap with another active local interface leaves allocation to Android. Remote routes are not checked. Last observed addresses are historical. Framework connection, running processes and interface addresses are distinct checks.

Wi-Fi MAC changes, 5 GHz ACS restrictions, downstream IPv6 advertisement suppression and hiding the DHCP metered flag are opt-in. Hardware, regional policies, system channel settings and vendor method signatures can limit these features. P2P requires the Android Tethering group-owner path. No client IP reservations or custom DHCP server.

The global DHCP switch suppresses the ANDROID_METERED hint in DHCPv4 option 43 across sharing modes using the system DHCP server. Restart sharing and renew the client lease. Clients decide how to classify the network. Random BSSID rotation relies on the system hotspot shutdown broadcast.

## Build

Use JDK 21, Android SDK platform 37.0 and Build Tools 37.0.0. Set ANDROID_HOME or use local.properties.

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
./gradlew installDebug
```

CI produces an unsigned APK under `app/build/outputs/apk/release/`. Sign it with your own key using apksigner. Keep the same key for upgrades. Avoid enabling two versions simultaneously.

## Compatibility and privacy

The reference device runs Android 17. Other Android versions and vendor builds need testing. The module requires no standalone root daemon. LSPosed stores preferences. A device-protected provider accepts status from authorized UIDs only. Logs and status may contain local interface names and addresses.

See [NOTICE](NOTICE) for attribution and [CHANGELOG](CHANGELOG.md) for changes.
