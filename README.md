<p align="center">
  <img src="assets/icon.svg" alt="AR Ball Compass Icon" width="116" height="116" />
</p>

<h1 align="center">AR Ball Compass</h1>

<p align="center">
  <strong>Augmented Reality 3D Spherical Compass for Android</strong><br/>
  Step inside a live 3D compass sphere rendered directly over your rear camera horizon — powered by hardware orientation sensors, GPS declination, vivid Sun &amp; Moon AR ribbons, Polaris &amp; bright stars, Qibla AR, Smart Anti-Overlap Cities &amp; True-Elevation Peaks (English &amp; Arabic), Pinch-to-Zoom FOV Sync, Offline Backtrack Trail, GPX/KML, Flat-Table Bubble Compass, and AR Snapshots.
</p>

<p align="center">
  <a href="https://github.com/ammarmohammed79/AR-Ball-Compass/releases/latest">
    <img src="https://img.shields.io/github/v/release/ammarmohammed79/AR-Ball-Compass?style=for-the-badge&color=6BB6F5" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/OpenGL%20ES-3.0-5586A4?style=for-the-badge&logo=opengl&logoColor=white" alt="OpenGL ES 3.0" />
</p>

<p align="center">
  <img src="assets/showcase.svg" alt="AR Ball Compass Feature Showcase" width="100%" />
</p>

---

## Features

- **Unified CameraX + OpenGL ES 3.0 AR Engine & Increase Contrast Mode**: Live rear camera stream rendered directly into OpenGL ES (`GL_TEXTURE_EXTERNAL_OES`) behind the 3D interior compass sphere, with a one-tap **Increase Contrast** button in the Quick Dock for ultra-crisp bold lines, dark halos, opaque pills & bold HUD fonts in bright sunlight, plus **Pinch-to-Zoom (`1x–4x`) + Dynamic Optical FOV Sync**, **Torch**, **Exposure (`EV`)**, and **Digital Sky / 30 FPS Eco Mode**.
- **Sun / Moon Optical True-North Alignment & Manual Trim**: Aim the center reticle at the real Sun or Moon in the camera and tap **Align Now** to automatically compute astronomical heading & pitch calibration offsets in high magnetic interference zones, plus manual heading (`±45°`) and pitch (`±25°`) trim sliders.
- **Aviation HUD Top Compass Tape, 4 Reticles & Course Lock (`±10°` Corridor)**: Optional scrolling top linear heading tape with target & course bugs, 4 selectable aiming reticles (`Classic`, `Crosshair`, `Target Ring`, `Minimal Dot`), and a 3D **Course Lock** AR corridor with visual & haptic drift alerts.
- **Global Online Place Search & Instant QR Location Share**: Search any village, district, street, or address worldwide via OpenStreetMap right inside Settings (Track Red Line or Save Pin Offline), and generate a scannable **QR Code** (`geo:` URI or Google Maps link) or share card for your GPS location or any tapped/tracked place.
- **Interactive Tap-on-AR Info Cards & Clean HUD Mode**: Tap any 3D city, peak, landmark, airport, Qibla, or waypoint pill right on the camera to view distance, bearing, elevation, and coordinates — with instant **Track Red Line**, **Open in Maps**, and **QR Share** actions. Double-tap anywhere on screen for an unobstructed **Clean HUD** view.
- **Smart Anti-Overlap Horizon Cities, Peaks, Historical Landmarks & Airports**: Content-fitted compact pills with a strict 2D angular decluttering engine, **English or Arabic names** (`English` / `العربية`), True 3D Peak Elevation, plus curated **Historical Landmarks** and **International Airports**.
- **Pro Geo-Stamp on AR Photos**: Capture live AR snapshots with an optional engineering-grade footer bar featuring a miniature compass rose, heading, altitude, coordinates, magnetic declination, timestamp, and active target.
- **Vivid Sun & Moon AR Paths, Polaris & Bright Stars, Qibla AR, Backtrack Trail & GPX/KML**: Full astronomy & outdoor navigation suite in Light/White or Night-Vision Red, with Customizable Quick Dock, Flat-Table Bubble Compass, Nautical Miles / NATO Mils, App Shortcuts, and Quick Settings Tile.

## Installation

### Via Komi Store (Recommended)
1. Open **Komi Store** on Android.
2. Search for **AR Ball Compass** (`ammarmohammed79/AR-Ball-Compass`).
3. Tap **Install latest** to install and receive automatic updates directly from GitHub Releases.

### Direct APK Download
1. Download the latest signed `AR-Ball-Compass-v*.apk` from [Releases](https://github.com/ammarmohammed79/AR-Ball-Compass/releases/latest).
2. Install on Android 8.0+ (API 26+) and grant **Camera** and **Location (GPS)** permissions.

## Building from Source

```bash
git clone https://github.com/ammarmohammed79/AR-Ball-Compass.git
cd AR-Ball-Compass
./gradlew testDebugUnitTest assembleDebug
```

## License

MIT License — see [LICENSE](LICENSE) for details.
