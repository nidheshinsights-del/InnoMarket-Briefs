import {
  useEffect,
  useState,
} from 'react';

import {
  ArrowLeft,
  CheckCircle2,
  XCircle,
  Store,
  Settings,
  Loader2,
} from 'lucide-react';

import {
  getProfile,
} from '../api/profile';

import {
  logError,
} from '../utils/logger';

import {
  getMembership,
} from '../api/membership';

import ProfileAvatar from '../components/ProfileAvatar';

import {
  useProfilePicture,
} from '../hooks/useProfilePicture';

import {
  formatMembershipDate,
  isMembershipActive,
} from '../membership/membershipAccess';

import type {
  Membership as MembershipRecord,
} from '../types/membership';

import type {
  UserProfile,
} from '../types/profile';

function computeInitials(profile: UserProfile | null): string {
  const first = profile?.firstName?.trim() || '';
  const last = profile?.lastName?.trim() || '';

  if (first && last) {
    return `${first.charAt(0)}${last.charAt(0)}`.toUpperCase();
  }

  const displayName = profile?.displayName?.trim() || '';
  if (displayName) {
    const parts = displayName.split(/\s+/).filter(Boolean);
    if (parts.length >= 2) {
      return `${parts[0].charAt(0)}${parts[parts.length - 1].charAt(0)}`.toUpperCase();
    }
    return parts[0].slice(0, 2).toUpperCase();
  }

  const email = profile?.email?.trim() || '';
  if (email) {
    return email.slice(0, 2).toUpperCase();
  }

  return 'U';
}

interface ProfileProps {
  onBack: () => void;
  onStore: () => void;
  onSettings: () => void;
}

export default function Profile({
  onBack,
  onStore,
  onSettings,
}: ProfileProps) {
  const [
    profile,
    setProfile,
  ] = useState<UserProfile | null>(
    null,
  );

  const [
    niftyMembership,
    setNiftyMembership,
  ] = useState<MembershipRecord | null>(
    null,
  );

  const [
    nasdaqMembership,
    setNasdaqMembership,
  ] = useState<MembershipRecord | null>(
    null,
  );

  const [
    loading,
    setLoading,
  ] = useState(true);

  const [
    error,
    setError,
  ] = useState('');

  useEffect(() => {
    let cancelled = false;

    async function load() {
      setLoading(true);
      setError('');

      try {
        const [
          profileData,
          nifty,
          nasdaq,
        ] = await Promise.all([
          getProfile(),
          getMembership('NIFTY50').catch(
            () => null,
          ),
          getMembership('NASDAQ100').catch(
            () => null,
          ),
        ]);

        if (cancelled) {
          return;
        }

        setProfile(profileData);
        setNiftyMembership(nifty);
        setNasdaqMembership(nasdaq);
      } catch (loadError) {
        logError(
          'Unable to load profile',
          loadError,
        );

        if (!cancelled) {
          setError(
            'Unable to load your profile. Please try again.',
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    load();

    return () => {
      cancelled = true;
    };
  }, []);

  const initials = computeInitials(profile);

  const {
    pictureUrl,
    uploading,
    error: pictureError,
    selectPicture,
    removePicture,
    canEdit,
  } = useProfilePicture({
    profile,
  });

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-gray-50 transition-colors duration-200 dark:bg-gray-950">
        <Loader2
          size={34}
          className="animate-spin text-blue-600"
        />
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-gray-50 text-gray-900 transition-colors duration-200 dark:bg-gray-950 dark:text-white">

      {/* =====================================================
          HEADER
          ===================================================== */}

      <header className="sticky top-0 z-40 flex h-[60px] items-center border-b border-gray-200 bg-white px-4 transition-colors duration-200 dark:border-gray-800 dark:bg-gray-900">

        <button
          type="button"
          onClick={onBack}
          aria-label="Back"
          className="mr-2 flex h-9 w-9 items-center justify-center rounded-full transition hover:bg-gray-100 dark:hover:bg-gray-800"
        >
          <ArrowLeft
            size={22}
            strokeWidth={1.8}
            className="text-gray-900 dark:text-white"
          />
        </button>

        <h1 className="flex-1 text-xl font-extrabold text-gray-900 dark:text-white">
          Profile
        </h1>

      </header>

      <main className="space-y-4 p-4">

        {/* =====================================================
            ERROR ALERTS
            ===================================================== */}

        {error && (
          <div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-medium text-red-700 dark:border-red-900 dark:bg-red-950/40 dark:text-red-400">
            {error}
          </div>
        )}

        {/* =====================================================
            PROFILE CARD
            ===================================================== */}

        <div className="overflow-hidden rounded-3xl border border-gray-200 bg-white shadow-sm transition-colors duration-200 dark:border-gray-800 dark:bg-gray-900">

          {/* Avatar / identity */}

          <div className="flex flex-col items-center px-5 py-7">

            <ProfileAvatar
              initials={initials}
              pictureUrl={pictureUrl}
              uploading={uploading}
              error={pictureError}
              canEdit={canEdit}
              onSelectFile={
                selectPicture
              }
              onRemove={
                removePicture
              }
            />

            <h2 className="mt-3 text-lg font-bold text-gray-900 dark:text-white">
              {profile?.displayName ||
                'Market Member'}
            </h2>

            <p className="mt-1 text-sm text-gray-500 dark:text-gray-400">
              {profile?.email}
            </p>

          </div>

          {/* Memberships */}

          <div className="border-t border-gray-200 p-4 dark:border-gray-800">

            <h3 className="mb-3 text-xs font-bold uppercase tracking-wide text-gray-500 dark:text-gray-400">
              Briefing Access
            </h3>

            <div className="grid grid-cols-2 gap-3">

              <Membership
                label="NIFTY-50"
                membership={niftyMembership}
              />

              <Membership
                label="NASDAQ-100"
                membership={nasdaqMembership}
              />

            </div>

          </div>

        </div>

        {/* =====================================================
            NAVIGATION
            ===================================================== */}

        <div className="grid grid-cols-2 gap-4">

          <button
            type="button"
            onClick={onStore}
            className="flex min-h-[120px] flex-col items-center justify-center gap-3 rounded-3xl border border-gray-200 bg-white p-5 transition hover:bg-gray-50 dark:border-gray-800 dark:bg-gray-900 dark:hover:bg-gray-800"
          >
            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-blue-50 dark:bg-blue-950/60">
              <Store
                size={21}
                strokeWidth={1.8}
                className="text-blue-600 dark:text-blue-400"
              />
            </div>

            <span className="font-bold text-gray-900 dark:text-white">
              Store
            </span>

            <span className="text-xs text-gray-400 dark:text-gray-500">
              Manage briefings
            </span>
          </button>

          <button
            type="button"
            onClick={onSettings}
            className="flex min-h-[120px] flex-col items-center justify-center gap-3 rounded-3xl border border-gray-200 bg-white p-5 transition hover:bg-gray-50 dark:border-gray-800 dark:bg-gray-900 dark:hover:bg-gray-800"
          >
            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-gray-100 dark:bg-gray-800">
              <Settings
                size={21}
                strokeWidth={1.8}
                className="text-gray-700 dark:text-gray-300"
              />
            </div>

            <span className="font-bold text-gray-900 dark:text-white">
              Settings
            </span>

            <span className="text-xs text-gray-400 dark:text-gray-500">
              App preferences
            </span>
          </button>

        </div>

      </main>

    </div>
  );
}

/* =========================================================
   MEMBERSHIP
   ========================================================= */

function Membership({
  label,
  membership,
}: {
  label: string;
  membership: MembershipRecord | null;
}) {
  const active =
    isMembershipActive(membership);
  const startLabel =
    formatMembershipDate(
      membership?.startDate,
    );
  const endLabel =
    formatMembershipDate(
      membership?.endDate,
    );
  const period = active
    ? endLabel
      ? `Until ${endLabel}`
      : startLabel
        ? `Since ${startLabel}`
        : null
    : endLabel
      ? `Ended ${endLabel}`
      : null;

  return (
    <div
      className={`flex flex-col items-center rounded-2xl border p-4 transition-colors duration-200 ${
        active
          ? 'border-green-200 bg-green-50 dark:border-green-900 dark:bg-green-950/40'
          : 'border-red-200 bg-red-50 dark:border-red-900 dark:bg-red-950/40'
      }`}
    >

      <span className="text-xs font-bold text-gray-800 dark:text-gray-200">
        {label}
      </span>

      {active ? (
        <>
          <CheckCircle2
            size={25}
            strokeWidth={1.8}
            className="mt-2 text-green-600 dark:text-green-400"
          />

          <span className="mt-1 text-xs font-semibold text-green-700 dark:text-green-400">
            Active
          </span>
        </>
      ) : (
        <>
          <XCircle
            size={25}
            strokeWidth={1.8}
            className="mt-2 text-red-500 dark:text-red-400"
          />

          <span className="mt-1 text-xs font-semibold text-red-700 dark:text-red-400">
            Inactive
          </span>
        </>
      )}

      {period && (
        <span className="mt-1 text-center text-[11px] text-gray-500 dark:text-gray-400">
          {period}
        </span>
      )}

    </div>
  );
}
