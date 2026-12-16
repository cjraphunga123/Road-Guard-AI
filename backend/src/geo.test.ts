import { test } from 'node:test';
import assert from 'node:assert/strict';
import { distanceMeters } from './geo';

test('distance is zero for identical coordinates', () => {
  assert.equal(distanceMeters(-23.9, 29.45, -23.9, 29.45), 0);
});
test('distance is symmetric', () => {
  const a = distanceMeters(-23.9, 29.45, -23.91, 29.46);
  const b = distanceMeters(-23.91, 29.46, -23.9, 29.45);
  assert.ok(Math.abs(a - b) < 0.001);
});
test('distance between nearby coordinates is positive and plausible', () => {
  const d = distanceMeters(0, 0, 0, 0.01);
  assert.ok(d > 1100 && d < 1125);
});
