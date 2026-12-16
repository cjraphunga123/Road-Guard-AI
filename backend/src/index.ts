import express, { NextFunction, Request, Response } from 'express';
import helmet from 'helmet';
import cors from 'cors';
import { z } from 'zod';
import { PrismaClient } from '@prisma/client';
import { randomBytes, scrypt as scryptCallback, timingSafeEqual, createHmac } from 'node:crypto';
import { promisify } from 'node:util';
import { distanceMeters } from './geo';

const scrypt = promisify(scryptCallback);
const app = express();
const prisma = new PrismaClient();
app.disable('x-powered-by');
app.use(helmet());
app.use(cors({ origin: process.env.ALLOWED_ORIGIN?.split(',') ?? false }));
app.use(express.json({ limit: '16kb' }));
const port = Number(process.env.PORT ?? 8080);
const tokenSecret = process.env.TOKEN_SECRET;
if (!tokenSecret || tokenSecret.length < 32) {
  console.warn('TOKEN_SECRET is missing or shorter than 32 characters; auth routes will reject requests.');
}
const TOKEN_TTL_SECONDS = 60 * 60 * 24 * 7;
const LOCATION_TTL_MS = 90_000;
const HAZARD_TTL_MS = 6 * 60 * 60 * 1000;
type AuthRequest = Request & { driverId?: string };
const authAttempts = new Map<string, { count: number; resetAt: number }>();
function rateLimit(key: string, limit = 12): boolean {
  const now = Date.now();
  const entry = authAttempts.get(key);
  if (!entry || entry.resetAt <= now) {
    authAttempts.set(key, { count: 1, resetAt: now + 60_000 });
    return true;
  }
  entry.count += 1;
  return entry.count <= limit;
}
function signToken(driverId: string): string {
  if (!tokenSecret || tokenSecret.length < 32) throw new Error('Authentication is not configured');
  const payload = Buffer.from(JSON.stringify({ sub: driverId, exp: Math.floor(Date.now() / 1000) + TOKEN_TTL_SECONDS })).toString('base64url');
  const signature = createHmac('sha256', tokenSecret).update(payload).digest('base64url');
  return payload + '.' + signature;
}
function verifyToken(token: string): string | null {
  if (!tokenSecret || tokenSecret.length < 32) return null;
  const parts = token.split('.');
  if (parts.length !== 2) return null;
  const expected = createHmac('sha256', tokenSecret).update(parts[0]).digest();
  let actual: Buffer;
  try { actual = Buffer.from(parts[1], 'base64url'); } catch { return null; }
  if (actual.length !== expected.length || !timingSafeEqual(actual, expected)) return null;
  try {
    const payload = JSON.parse(Buffer.from(parts[0], 'base64url').toString('utf8'));
    if (typeof payload.sub !== 'string' || typeof payload.exp !== 'number' || payload.exp <= Date.now() / 1000) return null;
    return payload.sub;
  } catch { return null; }
}
async function requireAuth(req: AuthRequest, res: Response, next: NextFunction) {
  const header = req.header('authorization') ?? '';
  const match = /^Bearer ([A-Za-z0-9._-]+)$/.exec(header);
  const driverId = match ? verifyToken(match[1]) : null;
  if (!driverId) return res.status(401).json({ error: 'unauthorized' });
  req.driverId = driverId;
  next();
}
const asyncRoute = (fn: (req: AuthRequest, res: Response) => Promise<unknown>) =>
  (req: AuthRequest, res: Response, next: NextFunction) => { void fn(req, res).catch(next); };
const credentials = z.object({ email: z.string().email().max(254), password: z.string().min(10).max(128), displayName: z.string().trim().min(1).max(80).optional() });
const vehicleInput = z.object({ label: z.string().trim().min(1).max(60) });
const locationInput = z.object({
  vehicleId: z.string().min(1), latitude: z.number().finite().min(-90).max(90),
  longitude: z.number().finite().min(-180).max(180), speedKmh: z.number().finite().min(0).max(350),
  accuracyM: z.number().finite().min(0).max(1000)
});
const hazardInput = z.object({
  type: z.enum(['crash', 'road_hazard', 'flooding', 'roadworks', 'debris', 'animal', 'other']),
  latitude: z.number().finite().min(-90).max(90), longitude: z.number().finite().min(-180).max(180),
  description: z.string().trim().max(240).optional()
});
app.get('/health', (_req, res) => res.json({ status: 'ok', service: 'roadguard-api' }));
app.post('/v1/auth/register', asyncRoute(async (req, res) => {
  const ip = req.ip || 'unknown';
  if (!rateLimit('register:' + ip, 5)) return res.status(429).json({ error: 'rate_limited' });
  const parsed = credentials.safeParse(req.body);
  if (!parsed.success || !parsed.data.displayName) return res.status(400).json({ error: 'invalid_registration', requirements: 'Valid email, password of at least 10 characters and displayName are required.' });
  if (!tokenSecret || tokenSecret.length < 32) return res.status(503).json({ error: 'auth_not_configured' });
  const email = parsed.data.email.toLowerCase();
  const existing = await prisma.driver.findUnique({ where: { email } });
  if (existing) return res.status(409).json({ error: 'email_already_registered' });
  const salt = randomBytes(16);
  const hash = await scrypt(parsed.data.password, salt, 64) as Buffer;
  const passwordHash = salt.toString('hex') + ':' + hash.toString('hex');
  const driver = await prisma.driver.create({ data: { email, displayName: parsed.data.displayName, passwordHash } });
  return res.status(201).json({ token: signToken(driver.id), driver: { id: driver.id, email: driver.email, displayName: driver.displayName } });
}));
app.post('/v1/auth/login', asyncRoute(async (req, res) => {
  if (!rateLimit('login:' + (req.ip || 'unknown'), 10)) return res.status(429).json({ error: 'rate_limited' });
  const parsed = z.object({ email: z.string().email(), password: z.string().min(1).max(128) }).safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'invalid_credentials' });
  if (!tokenSecret || tokenSecret.length < 32) return res.status(503).json({ error: 'auth_not_configured' });
  const driver = await prisma.driver.findUnique({ where: { email: parsed.data.email.toLowerCase() } });
  if (!driver) return res.status(401).json({ error: 'invalid_credentials' });
  const [saltHex, hashHex] = driver.passwordHash.split(':');
  const derived = await scrypt(parsed.data.password, Buffer.from(saltHex, 'hex'), 64) as Buffer;
  const stored = Buffer.from(hashHex, 'hex');
  if (stored.length !== derived.length || !timingSafeEqual(stored, derived)) return res.status(401).json({ error: 'invalid_credentials' });
  return res.json({ token: signToken(driver.id), driver: { id: driver.id, email: driver.email, displayName: driver.displayName } });
}));
app.get('/v1/me', requireAuth, asyncRoute(async (req, res) => {
  const driver = await prisma.driver.findUnique({ where: { id: req.driverId }, select: { id: true, email: true, displayName: true, createdAt: true } });
  if (!driver) return res.status(401).json({ error: 'unauthorized' });
  return res.json({ driver });
}));
app.get('/v1/vehicles', requireAuth, asyncRoute(async (req, res) => {
  const vehicles = await prisma.vehicle.findMany({ where: { driverId: req.driverId }, orderBy: { createdAt: 'desc' } });
  return res.json({ vehicles });
}));
app.post('/v1/vehicles', requireAuth, asyncRoute(async (req, res) => {
  const parsed = vehicleInput.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'invalid_vehicle' });
  const vehicle = await prisma.vehicle.create({ data: { driverId: req.driverId!, label: parsed.data.label } });
  return res.status(201).json({ vehicle });
}));
app.get('/v1/location-sharing', requireAuth, asyncRoute(async (req, res) => {
  const consent = await prisma.locationSharingConsent.findUnique({ where: { driverId: req.driverId } });
  return res.json({ enabled: consent?.enabled ?? false, grantedAt: consent?.grantedAt ?? null, revokedAt: consent?.revokedAt ?? null });
}));
app.post('/v1/location-sharing', requireAuth, asyncRoute(async (req, res) => {
  const parsed = z.object({ enabled: z.boolean() }).safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'invalid_consent' });
  const enabled = parsed.data.enabled;
  const consent = await prisma.locationSharingConsent.upsert({
    where: { driverId: req.driverId! },
    create: { driverId: req.driverId!, enabled, grantedAt: enabled ? new Date() : null, revokedAt: enabled ? null : new Date() },
    update: { enabled, grantedAt: enabled ? new Date() : undefined, revokedAt: enabled ? null : new Date() }
  });
  if (!enabled) await prisma.vehicleLocation.deleteMany({ where: { driverId: req.driverId } });
  return res.json({ enabled: consent.enabled, grantedAt: consent.grantedAt, revokedAt: consent.revokedAt });
}));
app.post('/v1/vehicle/location', requireAuth, asyncRoute(async (req, res) => {
  const parsed = locationInput.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'invalid_location' });
  const consent = await prisma.locationSharingConsent.findUnique({ where: { driverId: req.driverId! } });
  if (!consent?.enabled) return res.status(403).json({ error: 'location_sharing_not_enabled' });
  const vehicle = await prisma.vehicle.findFirst({ where: { id: parsed.data.vehicleId, driverId: req.driverId } });
  if (!vehicle) return res.status(404).json({ error: 'vehicle_not_found' });
  const location = await prisma.vehicleLocation.create({ data: {
    driverId: req.driverId!, vehicleId: vehicle.id, latitude: parsed.data.latitude, longitude: parsed.data.longitude,
    speedKmh: parsed.data.speedKmh, accuracyM: parsed.data.accuracyM, expiresAt: new Date(Date.now() + LOCATION_TTL_MS)
  }});
  await prisma.vehicleLocation.deleteMany({ where: { expiresAt: { lt: new Date() } } });
  return res.status(201).json({ accepted: true, expiresAt: location.expiresAt });
}));
app.get('/v1/vehicles/nearby', requireAuth, asyncRoute(async (req, res) => {
  const lat = Number(req.query.latitude), lon = Number(req.query.longitude);
  const radius = Math.min(Math.max(Number(req.query.radiusM ?? 2000), 100), 5000);
  if (!Number.isFinite(lat) || lat < -90 || lat > 90 || !Number.isFinite(lon) || lon < -180 || lon > 180) return res.status(400).json({ error: 'invalid_coordinates' });
  const now = new Date();
  await prisma.vehicleLocation.deleteMany({ where: { expiresAt: { lt: now } } });
  const rows = await prisma.vehicleLocation.findMany({ where: { driverId: { not: req.driverId }, expiresAt: { gt: now }, accuracyM: { lte: 100 } }, include: { vehicle: { select: { label: true } } }, take: 200, orderBy: { recordedAt: 'desc' } });
  const nearby = rows.map(row => ({ vehicleId: row.vehicleId, label: row.vehicle.label, latitude: Number(row.latitude.toFixed(4)), longitude: Number(row.longitude.toFixed(4)), speedKmh: row.speedKmh, accuracyM: row.accuracyM, ageSeconds: Math.max(0, Math.floor((now.getTime() - row.recordedAt.getTime()) / 1000)), distanceM: Math.round(distanceMeters(lat, lon, row.latitude, row.longitude)) }))
    .filter(row => row.distanceM <= radius && row.ageSeconds <= 90);
  return res.json({ vehicles: nearby, count: nearby.length, radiusM: radius, freshnessSeconds: 90 });
}));
app.post('/v1/hazards', requireAuth, asyncRoute(async (req, res) => {
  if (!rateLimit('hazard:' + req.driverId, 10)) return res.status(429).json({ error: 'rate_limited' });
  const parsed = hazardInput.safeParse(req.body);
  if (!parsed.success) return res.status(400).json({ error: 'invalid_hazard' });
  const hazard = await prisma.hazardReport.create({ data: { reporterId: req.driverId!, type: parsed.data.type, latitude: parsed.data.latitude, longitude: parsed.data.longitude, description: parsed.data.description, expiresAt: new Date(Date.now() + HAZARD_TTL_MS) } });
  return res.status(201).json({ hazard: { id: hazard.id, type: hazard.type, latitude: hazard.latitude, longitude: hazard.longitude, createdAt: hazard.createdAt, expiresAt: hazard.expiresAt } });
}));
app.get('/v1/hazards/nearby', requireAuth, asyncRoute(async (req, res) => {
  const lat = Number(req.query.latitude), lon = Number(req.query.longitude);
  const radius = Math.min(Math.max(Number(req.query.radiusM ?? 5000), 100), 10000);
  if (!Number.isFinite(lat) || lat < -90 || lat > 90 || !Number.isFinite(lon) || lon < -180 || lon > 180) return res.status(400).json({ error: 'invalid_coordinates' });
  const now = new Date();
  await prisma.hazardReport.deleteMany({ where: { expiresAt: { lt: now } } });
  const rows = await prisma.hazardReport.findMany({ where: { expiresAt: { gt: now } }, take: 300, orderBy: { createdAt: 'desc' } });
  const hazards = rows.map(row => ({ id: row.id, type: row.type, latitude: Number(row.latitude.toFixed(4)), longitude: Number(row.longitude.toFixed(4)), description: row.description, ageSeconds: Math.max(0, Math.floor((now.getTime() - row.createdAt.getTime()) / 1000)), distanceM: Math.round(distanceMeters(lat, lon, row.latitude, row.longitude)) }))
    .filter(row => row.distanceM <= radius);
  return res.json({ hazards, count: hazards.length, radiusM: radius });
}));
app.use((_req, res) => res.status(404).json({ error: 'not_found' }));
app.use((err: unknown, _req: Request, res: Response, _next: NextFunction) => {
  console.error('API request failed', err instanceof Error ? err.message : 'unknown error');
  return res.status(500).json({ error: 'internal_error' });
});
app.listen(port, '0.0.0.0', () => console.log('RoadGuard API listening on ' + port));
process.on('SIGTERM', async () => { await prisma.$disconnect(); process.exit(0); });
