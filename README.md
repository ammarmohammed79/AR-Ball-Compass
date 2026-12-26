<p align="center">
  <img src="assets/icon.svg" alt="AR Ball Compass Icon" width="116" height="116" />
</p>

<h1 align="center">AR Ball Compass</h1>

<p align="center">
  <strong>Augmented Reality 3D Spherical Compass for Android</strong><br/>
  Step inside a live 3D compass sphere rendered directly over your rear camera horizon — powered by hardware orientation sensors, GPS declination, Sun &amp; Moon AR path, Qibla AR, Horizon Cities &amp; Peaks, Custom Waypoints, Mini Radar, Clinometer, and AR Snapshots.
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

- **Unified CameraX + OpenGL ES 3.0 AR Engine**: Live rear camera stream rendered directly into OpenGL ES (`GL_TEXTURE_EXTERNAL_OES`) behind the 3D interior compass sphere with automatic vertical FOV matching and zero black-screen compositing glitches.
- **Sensor-Driven 360° Motion**: Hardware `TYPE_ROTATION_VECTOR` (with Accelerometer + Magnetometer fallback) smoothed via **Quaternion SLERP** — look 360° around, straight up to **Zenith (+90°)**, or straight down to **Nadir (-90°)**.
- **True North & Magnetic North**: Instant switching between **True North** (live GPS magnetic declination via `GeomagneticField`) and **Magnetic North**, complete with smooth sphere animation and secondary `MN`/`TN` indicator.
- **Horizon Cities & Mountain Peaks**: Shows surrounding cities and famous mountain summits (with elevations) along the real horizon within your configurable distance range (`50 km – 5,000 km`, default `600 km`), backed by a 230+ offline regional & global database with anti-overlap elevation staggering.
- **Target City Sight Lines**: Enter one or more city or peak names in Settings (instant offline autocomplete + Android Geocoder worldwide fallback) to draw a bold **straight 3D sight-line** extending directly from you to each destination with its live distance.
- **Qibla AR Mode**: One-tap emerald straight 3D sight-line toward the Kaaba (`21.4225° N, 39.8262° E`) with live distance and haptic target lock.
- **Sun & Moon AR Path**: Real-time astronomical ephemeris engine projecting today's 3D solar arc (sunrise → solar noon → sunset) plus live Sun altitude and Moon illumination percentage inside the sphere.
- **Custom Saved Waypoints**: Pin your current GPS spot (`Parked Car`, `Camp`, `Meeting Point`) or enter custom coordinates to get a straight 3D return line with meter/km distance.
- **Off-Screen Target Arrows & Mini 360° Polar Radar**: Left/right edge directional arrows guide you toward off-screen targets, while the compact rotating radar plots your FOV cone and all markers at a glance.
- **Haptic Target Lock-On & EMF (µT) Interference Alert**: Tactile click + glowing reticle when aligned with Qibla, a tracked city, or a waypoint, plus live magnetic field readout (`µT`) warning of nearby metallic interference.
- **Clinometer & Height Estimator**: Measure terrain slope (`°` and grade `%`), check roll balance with a live bubble level, and estimate building/mountain height from distance.
- **AR Photo Snapshot**: Capture the live camera horizon merged with the 3D compass sphere and stamped telemetry directly to your Gallery (`Pictures/AR Ball Compass`).
- **Light / White & Night-Vision Red Modes**: Clean Material 3 Light/White UI with backgroundless uniform-font HUD telemetry, plus a low-glare **Night-Vision Red** mode for desert & stargazing use.

## Installation

### Via Komi Store (Recommended)
1. Open **Komi Store** on Android.
2. Search for **AR Ball Compass** (`ammarmohammed79/AR-Ball-Compass`).
3. Tap **Install latest** to install and receive updates directly from GitHub Releases.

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
