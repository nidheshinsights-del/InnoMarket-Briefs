import type {
  Membership,
} from '../types/membership';

export function todayDateString(
  now: Date = new Date(),
): string {
  return now.toISOString().slice(0, 10);
}

export function membershipDate(
  value: string | null | undefined,
): string | null {
  if (typeof value !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(value) || value.length !== 10) {
    return null;
  }

  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime()) || todayDateString(parsed) !== value) {
    return null;
  }

  return value;
}

export function isMembershipActive(
  membership: Membership | null | undefined,
  now: Date = new Date(),
): boolean {
  if (!membership || membership.status !== 'ACTIVE') {
    return false;
  }

  const startDate = membershipDate(membership.startDate);
  const endDate = membershipDate(membership.endDate);
  const today = todayDateString(now);

  return startDate !== null && endDate !== null
    && startDate <= today && today <= endDate;
}

export function formatMembershipDate(
  value: string | null | undefined,
): string | null {
  const date = membershipDate(value);

  if (!date) {
    return null;
  }

  return new Date(date).toLocaleDateString('en-IN', {
    timeZone: 'UTC',
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  });
}
