/// <reference types="node" />

import assert from 'node:assert/strict';
import { test } from 'node:test';
import { isMembershipActive } from './membershipAccess.ts';

const now = new Date('2026-11-23T00:00:00Z');

test('membership access requires a valid inclusive UTC date window', () => {
  const cases = [
    ['2026-11-23', '2026-11-24', true],
    ['2026-11-22', '2026-11-23', true],
    ['2026-11-22', '2026-11-22', false],
    ['2026-11-24', '2026-11-25', false],
    ['2026-11-24', '2026-11-22', false],
    [null, '2026-11-24', false],
    ['2026-11-22', null, false],
    ['2026-02-30', '2026-11-24', false],
    ['2026-11-22', '2026-11-24T00:00:00Z', false],
  ] as const;

  for (const [startDate, endDate, expected] of cases) {
    assert.equal(isMembershipActive({
      category: 'NASDAQ100',
      status: 'ACTIVE',
      startDate,
      endDate,
    }, now), expected, `${startDate} through ${endDate}`);
  }
});
