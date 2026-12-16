# RoadGuard AI — Device Test and Release Gate

## Current build
The GitHub Actions workflow produces a debug APK. A successful compile confirms that the Android source compiles; it does not prove GPS accuracy, device compatibility, background operation, network sharing, or collision-warning performance.

## Install the debug APK
1. Download the `roadguard-ai-debug-apk` artifact from the latest successful Android APK workflow run.
2. Extract the ZIP and locate `app-debug.apk`.
3. Transfer it to the Android phone and install it. Android may ask you to allow installation from the file manager/browser used to open the APK.
4. Open RoadGuard AI and grant location permission only while using the app.

## Device test checklist
- [ ] App installs and opens without crashing.
- [ ] Denying location permission shows a clear unavailable message.
- [ ] Granting location permission starts location readings.
- [ ] With a clear view of the sky, GPS coordinates update as the device moves.
- [ ] Speed is displayed in km/h; compare cautiously with the vehicle dashboard/GPS test tool.
- [ ] Turning device location off produces a useful status message.
- [ ] Leaving the app stops location updates; returning to it resumes them.
- [ ] No location is transmitted to a server in this prototype.
- [ ] Test on foot or as a passenger; never handle or inspect the phone while driving.

## Current functional boundary
The current Android prototype displays device location and GPS-derived speed while in use. It does not yet exchange positions between vehicles, calculate reliable collision risk, issue validated collision warnings, or deliver SOS alerts. The backend's vehicle and hazard endpoints intentionally return HTTP 501 until authentication, ownership, explicit consent, rate limiting, retention controls, and abuse protections are implemented.

## Release blockers
Do not distribute as a paid or safety-critical product until all of the following are complete:
- Production backend deployed with HTTPS and database migrations.
- Authentication, vehicle ownership, opt-in location sharing, and revocation implemented and security-tested.
- Nearby-vehicle and hazard APIs implemented with freshness/accuracy checks and automated tests.
- Android network client, permission disclosures, and privacy controls implemented.
- Signed release APK/AAB built using protected signing secrets; signing keys must never be committed.
- Privacy policy, terms, data-retention policy, incident response, and South African POPIA review completed.
- Real-device testing across supported Android versions and independent road-safety validation completed.

RoadGuard AI is an assistance prototype, not a certified collision-avoidance system, emergency service, or substitute for safe driving.
