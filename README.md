# RoadGuard AI

RoadGuard AI is an Android-first vehicle awareness prototype. It is designed to display GPS-derived speed and, when connected to a configured backend, exchange consent-based vehicle position updates to support proximity warnings.

## Project status

This repository is being initialized as a native Android Kotlin project with a backend integration contract. The first APK produced by CI will be a **debug/test APK**, not a production-signed release.

### Planned capabilities
- GPS location and speed display while the app is in use.
- Opt-in vehicle presence sharing with authenticated users.
- Server-assisted nearby-vehicle proximity warnings.
- User-triggered SOS and hazard reporting.
- Clear location-sharing controls and privacy safeguards.

### Safety limitations
RoadGuard AI is an assistance tool, not an autonomous driving system, certified collision-avoidance device, emergency service, or substitute for safe driving. GPS and mobile-network data can be delayed or inaccurate. Never rely on this app to determine that a road is safe or that a collision will not occur.

## Build on GitHub

The Android project is built by the GitHub Actions workflow in `.github/workflows/android.yml`. It uses JDK 17 and the Android SDK and uploads the debug APK as a workflow artifact.

## Build locally on Android (Termux)

A native Android SDK build on a phone may be constrained by device memory, storage, and SDK availability. The intended reliable first build path is GitHub Actions. Termux can be used to clone, edit, and inspect the source.

## Backend
The `backend/` directory contains the initial API contract and Prisma data model. The API must be deployed and configured before cross-device vehicle sharing, authentication, SOS delivery, or live hazard exchange can work.

## Configuration
Set the backend base URL in `app/build.gradle.kts` using the `ROADGUARD_API_BASE_URL` Gradle property or update the development default before building. Do not commit API secrets, signing keys, or production credentials.
