import express from 'express';
import helmet from 'helmet';
import cors from 'cors';
import { z } from 'zod';
import { PrismaClient } from '@prisma/client';

const app = express();
const prisma = new PrismaClient();
app.use(helmet());
app.use(cors({ origin: process.env.ALLOWED_ORIGIN?.split(',') ?? false }));
app.use(express.json({ limit: '32kb' }));
const port = Number(process.env.PORT ?? 8080);

app.get('/health', (_req, res) => res.json({ status: 'ok', service: 'roadguard-api' }));

// Location endpoints remain deliberately disabled until authentication and consent are implemented.
app.post('/v1/vehicle/location', (req, res) => {
 const schema = z.object({ driverId: z.string().min(1), vehicleId: z.string().min(1), latitude: z.number().min(-90).max(90), longitude: z.number().min(-180).max(180), speedKmh: z.number().min(0).max(350), accuracyM: z.number().min(0).max(10000) });
 const parsed = schema.safeParse(req.body);
 if (!parsed.success) return res.status(400).json({ error: 'invalid_location' });
 return res.status(501).json({ error: 'authentication_required', message: 'Configure authentication before accepting live vehicle data.' });
});
app.get('/v1/vehicles/nearby', (_req, res) => res.status(501).json({ error: 'authentication_required', message: 'Nearby vehicle lookup is disabled until authentication and privacy controls are implemented.' }));
app.post('/v1/hazards', (_req, res) => res.status(501).json({ error: 'authentication_required', message: 'Hazard reporting is disabled until authenticated reporting is implemented.' }));

app.listen(port, '0.0.0.0', () => console.log('RoadGuard API listening on ' + port));
process.on('SIGTERM', async () => { await prisma.$disconnect(); process.exit(0); });