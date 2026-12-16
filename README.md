# RoadGuard AI

RoadGuard AI is an Android-first vehicle-awareness project. The current Android application is a GPS speed and location display prototype. The backend source contains an initial authenticated API for vehicle ownership, consent-based location sharing, nearby-vehicle queries and hazard reports.

## Current release status

**Not ready for public or paid distribution.** The current Android app does not yet call the backend. Cross-device vehicle sharing, nearby-vehicle alerts and hazard reporting are therefore not available in the installed app. The current CI Android artifact is a debug APK, not a signed production release.

The existing Prisma project must be initialized with the repository's Prisma schema, and a backend service must be deployed and configured before API functionality can be tested end to end. Do not use placeholder API URLs or commit credentials.

## Planned capabilities
- GPS location and speed display while the app is in use.
- Opt-in vehicle presence sharing with authenticated users.
- Server-assisted nearby-vehicle proximity information.
- User-triggered hazard reporting.
- Clear location-sharing controls and privacy safeguards.

## Safety limitations

RoadGuard AI is an assistance project, not an autonomous driving system, certified collision-avoidance device, emergency service, or substitute for safe driving. GPS and mobile-network data can be delayed or inaccurate. A proximity result is not a prediction that a collision will occur or will be avoided. Never rely on this app to determine that a road is safe.

## Build and test

The Android project is built by GitHub Actions. The current workflow creates a debug APK for testing. See [TESTING.md](TESTING.md) for the current functional boundary and release gates.

The backend is in the `backend/` directory. Run `npm install`, `npm run db:generate`, `npm test` and configure a real PostgreSQL database before deployment. See `backend/.env.example` for variable names. Generate a unique `TOKEN_SECRET` of at least 32 characters and store it only in the deployment's secret environment.

## Privacy and credentials

Do not commit production database URLs, authentication secrets, signing keys or private user data. Before public distribution, publish a privacy policy and terms, document location collection/sharing/retention, complete a POPIA review, and independently validate all safety-related claims.
