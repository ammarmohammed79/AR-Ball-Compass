<p align="center">
  <img src="assets/icon.svg" alt="AR Ball Compass Icon" width="128" height="128" />
</p>

<h1 align="center">AR Ball Compass</h1>

<p align="center">
  <strong>Augmented Reality 3D Spherical Compass for Android</strong><br/>
  Step inside a live 3D compass sphere projected over your real camera horizon — powered by hardware orientation sensors, GPS magnetic declination, Horizon Cities, and Target City Sight Lines.
</p>

<p align="center">
  <a href="https://github.com/ammarmohammed79/AR-Ball-Compass/releases/latest">
    <img src="https://img.shields.io/github/v/release/ammarmohammed79/AR-Ball-Compass?style=for-the-badge&color=6BB6F5" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/OpenGL%20ES-3.0-5586A4?style=for-the-badge" alt="OpenGL ES 3.0" />
</p>

---

## Features

- **Inside-the-Sphere 3D AR Experience**: Transparent OpenGL ES 3.0 compass sphere rendered around the viewer `(0, 0, 0)` directly over a live CameraX rear camera feed showing the real horizon.
- **Pure Sensor-Driven 360° Tracking**: Smooth, gimbal-lock-free rotation driven exclusively by Android's `TYPE_ROTATION_VECTOR` (with automatic Accelerometer + Magnetometer fallback) and Quaternion SLERP smoothing — look 360° around, straight up to **Zenith (+90°)**, or straight down to **Nadir (-90°)**.
- **True North & Magnetic North**: Switch instantaneously between **True North** (computed from live GPS location via Android's World Magnetic Model `GeomagneticField` declination) and **Magnetic North**, complete with smooth sphere transition and secondary `MN` / `TN` pole indicator.
- **Horizon Cities by Custom Range**: Automatically displays surrounding cities along the real horizon with exact geodesic distance (e.g., `600 km` range configurable from `50 km` to `5,000 km`), smart elevation de-cluttering, and a built-in offline database of 180+ regional & global cities.
- **Target City Sight Lines**: Type one or more city names in Settings (offline autocomplete + Android Geocoder worldwide fallback) to project a bold **straight 3D line extending directly from you to each city on the horizon** along with its live distance.
- **Clean Light / White Material 3 Interface**: Backgroundless top-left and top-right HUD telemetry (Heading, North mode, Sensor accuracy, Elevation/Roll, Altitude, GPS coordinates, and Magnetic Declination) with a crisp white Settings sheet and interactive Figure-8 calibration guide.

## Installation

### Via Komi Store (Recommended)
1. Open **Komi Store** on your Android device.
2. Search for **AR Ball Compass** (`ammarmohammed79/AR-Ball-Compass`).
3. Tap **Install latest** to download and auto-update directly from GitHub Releases.

### Direct APK Download
1. Download the latest `AR-Ball-Compass-v*.apk` from the [Releases](https://github.com/ammarmohammed79/AR-Ball-Compass/releases/latest) page.
2. Open the APK on Android 8.0+ (API 26+) and grant **Camera** and **Location (GPS)** permissions for full AR horizon and True North support.

## Building from Source

```bash
git clone https://github.com/ammarmohammed79/AR-Ball-Compass.git
cd AR-Ball-Compass
./gradlew testDebugUnitTest assembleDebug
```

## Tech Stack

- **Language & UI**: Kotlin 2.0, Jetpack Compose, Material 3 (Light Theme)
- **3D Rendering**: OpenGL ES 3.0 (`GLSurfaceView`, custom shaders, dynamic texture atlases)
- **Camera**: AndroidX CameraX (`PreviewView` + Camera2 vertical FOV auto-matching)
- **Sensors & Geodesy**: `SensorManager`, Quaternion SLERP, `LocationManager`, `GeomagneticField`, Haversine distance & great-circle bearing

## License

MIT License — see [LICENSE](LICENSE) for details.
