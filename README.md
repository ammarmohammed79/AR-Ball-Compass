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

- **Unified CameraX + OpenGL ES 3.0 AR Engine, AR Freeze-Frame & Increase Contrast Mode**: Live rear camera stream rendered directly into OpenGL ES (`GL_TEXTURE_EXTERNAL_OES`) behind the 3D interior compass sphere, with one-tap **Freeze AR** (pauses live camera & sphere while keeping tap-to-inspect active), one-tap **Increase Contrast** in the Quick Dock, **Pinch-to-Zoom (`1x–4x`) + Optical FOV Sync**, **Torch**, **Exposure (`EV`)**, and **Digital Sky / 30 FPS Eco Mode**.
- **Built-in Live QR Target Scanner & Instant QR Location Share**: Generate scannable QR codes (`geo:` URI or Google Maps link) for your location or any marker, and **scan QR codes directly inside the app camera** to project a straight red AR line to a shared spot in one second.
- **Interactive OpenStreetMap Map Picker, Multi-Stop Routes & Speedometer/ETA**: Drop pins anywhere on an interactive map showing your live rotating Camera FOV cone, build **Multi-Stop Routes** with automatic leg advancement & arrival chimes, and track live GPS **Speed (`km/h`, `mph`, `kn`) & ETA**.
- **Floating Quick Search & 6 Color-Coded Waypoint Categories**: Search offline cities/peaks/landmarks/airports or worldwide OpenStreetMap places right from the Quick Dock, and organize saved waypoints into 6 color-coded filterable groups (`General`, `Work`, `Travel`, `Family`, `Emergency`, `Favorite`).
- **Audio / Sonar Bearing Guidance & Bilingual Voice Readout**: Proximity radar sonar beeps that accelerate as you align with your target plus English & Arabic voice bearing/distance announcements.
- **Aviation HUD Top Compass Tape, 4 Reticles, Course Lock (`±10°` Corridor) & Sun/Moon Optical Calibration**: Scrolling top linear heading tape, 4 reticle styles, 3D Course Lock corridor with drift alerts, and optical alignment.
- **Interactive Tap-on-AR Info Cards, Clean HUD Mode & Pro Geo-Stamped AR Photos**: Tap any 3D city, peak, landmark, airport, route stop, Qibla, or waypoint pill for distance, bearing, elevation, Track Red Line, `+Route`, Maps, and QR actions; double-tap for Clean HUD; capture Pro Geo-Stamped photos.
- **Full Outdoor & Astronomy Toolkit**: Smart Anti-Overlap Cities & True-Elevation Peaks (English & Arabic), Historical Landmarks & International Airports, Vivid Sun & Moon AR Ribbons, Polaris & Bright Stars, Qibla AR, Backtrack Trail, GPX/KML, Flat-Table Bubble Compass, Customizable Quick Dock, App Shortcuts, and Quick Settings Tile.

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
