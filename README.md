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

- **Unified CameraX + OpenGL ES 3.0 AR Engine**: Live rear camera stream rendered directly into OpenGL ES (`GL_TEXTURE_EXTERNAL_OES`) behind the 3D interior compass sphere, with **Pinch-to-Zoom (`1x–4x`) + Dynamic Optical FOV Sync**, **Torch (Flashlight)**, **Exposure (`EV`) Slider**, and **Digital Sky / 30 FPS Battery Saver Eco Mode**.
- **Sensor-Driven 360° Motion & Flat-Table Compass**: Hardware `TYPE_ROTATION_VECTOR` smoothed via **Quaternion SLERP** — look 360° around, straight up to **Zenith (+90°)**, or lay the phone flat for an automatic **Flat-Table Compass & 2-Axis Bubble Level**.
- **Interactive Tap-on-AR Info Cards & Clean HUD Mode**: Tap any 3D city, peak, landmark, airport, Qibla, or waypoint pill right on the camera to view distance, bearing, elevation, and coordinates — with instant **Track Red Line** and **Open in Google Maps** actions. Double-tap anywhere on screen for an unobstructed **Clean HUD** view.
- **Smart Anti-Overlap Horizon Cities, Peaks, Historical Landmarks & Airports**: Content-fitted compact pills with a strict 2D angular decluttering engine, **English or Arabic names** (`English` / `العربية`), True 3D Peak Elevation, plus curated **Historical Landmarks** (Babylon, Ur, Malwiya, Marshes, Petra, Pyramids...) and **International Airports** (`BGW`, `NJF`, `EBL`, `BSR`, `DXB`, `DOH`, `IST`...).
- **Manual Heading & Horizon Pitch Offset + Customizable Quick Dock**: Fine-tune hardware sensor bias (`±15°` Heading/Pitch trim) and pick exactly which quick tools appear in your bottom dock.
- **Vivid Sun & Moon AR Paths + Sunrise/Sunset & Golden Hour**: Bold 3D glowing ribbons for both the 24-hour **Sun** and **Moon** diurnal arcs, hourly markers, live Sun altitude, Moon phase %, **Sunrise/Sunset horizon markers**, and a **Golden Hour** indicator.
- **Polaris & Bright Stars Night-Sky Overlay**: Real-time astronomical positions for **Polaris (North Star)**, 25+ brightest navigational stars (English & Arabic names), and key constellations (Big Dipper, Cassiopeia, Orion).
- **Qibla AR Mode, Target City Sight Lines & Custom Waypoints**: Bold 3D ribbon sight-lines toward the **Kaaba**, any typed cities/peaks (English or Arabic), and saved waypoints — plus **Share-to-Compass** support for **Google Maps / WhatsApp / `geo:`** links and **GPX / KML Import & Export**.
- **Offline Backtrack Trail & Bearing Lock (`A ↔ B` Angle)**: Record GPS breadcrumbs offline to project a 3D return path to your start point, or lock a reference bearing `A` to measure live angular delta to `B`.
- **Unified Top-Left Backgroundless Telemetry + Advanced Units**: Clean uniform-font HUD stacked on the top-left with **True/Magnetic North**, **Altitude**, **GPS Coordinates**, **Declination**, **EMF (`µT`)**, **Kilometers / Miles / Nautical Miles (`NM`)**, and **Degrees (`360°`) / NATO Mils (`6400`)**.
- **Interactive 3D Figure-8 Calibration, Clinometer, Mini Radar, AR Photo Capture, App Shortcuts & Quick Settings Tile**: Full field-ready navigation toolkit in Light/White or Night-Vision Red, with optional English/Arabic interface toggle.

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
