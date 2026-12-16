# RoadGuard AI API

Initial Express + Prisma/PostgreSQL service scaffold. The Prisma schema models drivers, vehicles, expiring location records, and hazard reports.

**Security gate:** location and hazard endpoints intentionally return HTTP 501 until authentication, ownership checks, consent, rate limiting, data-retention jobs, and abuse controls are implemented. Do not expose real driver location data through this prototype.

Configure DATABASE_URL, install dependencies, run npm run db:generate, and deploy only after the security gate is closed and API tests pass. Never commit .env or credentials.
