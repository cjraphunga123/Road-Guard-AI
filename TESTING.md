# RoadGuard AI — Device Test and Release Gate

## Current build

The Android CI workflow produces a debug APK. A successful compile confirms that the Android source compiles; it does not prove GPS accuracy, device compatibility, backend connectivity, location sharing, background operation, or collision-warning performance.

## Current functional boundary

The current Android application displays device location and GPS-derived speed while in use. It explicitly reports that location sharing is OFF and does not upload location. It does not currently call the backend, register vehicles, exchange positions between devices, display nearby vehicles, submit hazard reports or deliver SOS alerts.

The backend source contains routes for registration/login, vehicle ownership, location-sharing consent and revocation, vehicle-location updates, nearby-vehicle queries and hazard reports. These routes are not connected to the current Android app. A successful backend compile is not proof that the routes work against a live database.

## Required release gates

- [ ] Initialize the existing Prisma PostgreSQL database from the checked-in schema using a reviewed migration; verify the resulting tables and indexes.
- [ ] Deploy the API over HTTPS with a production database, unique TOKEN_SECRET (at least 32 characters), restrictive CORS configuration, monitoring and backups.
- [ ] Add automated API tests for registration, login, authorization, vehicle ownership, consent, revocation, location expiry, nearby queries, hazard validation and abuse limits.
- [ ] Review security controls, including distributed rate limiting, token lifecycle/revocation, account deletion, data minimization and protection against location enumeration.
- [ ] Implement the Android API client, registration/login, vehicle management, explicit opt-in consent, immediate revocation, visible sharing state and network-error handling.
- [ ] Verify location sharing is never enabled by default and that revocation removes active location data promptly.
- [ ] Add privacy policy, terms, data-retention/deletion policy, support contact and accurate store data-safety disclosures; complete a South African POPIA review.
- [ ] Build a signed release APK/AAB using protected CI signing secrets; never commit keystores or passwords.
- [ ] Test on physical devices and multiple Android versions, including permission denial, GPS loss, network loss, low accuracy, stale data and account deletion.
- [ ] Obtain independent road-safety review before making any collision-warning or accident-prevention claims.

## Safe device testing

Install only the debug artifact for internal testing. Grant location permission only when needed. Test while stationary or as a passenger; never handle or inspect the phone while driving.

RoadGuard AI is an experimental assistance project, not a certified collision-avoidance system, emergency service, or substitute for safe driving. Do not distribute as a paid or safety-critical product until every release gate has been completed and independently verified.
