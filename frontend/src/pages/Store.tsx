import {
  useEffect,
  useState,
} from 'react';

import {
  ArrowLeft,
  Loader2,
} from 'lucide-react';

import {
  getMembership,
} from '../api/membership';

import {
  createCheckout,
} from '../api/payment';

import {
  logError,
} from '../utils/logger';

import {
  formatMembershipDate,
  isMembershipActive,
} from '../membership/membershipAccess';

import type {
  Membership,
} from '../types/membership';

interface StoreProps {
  onBack: () => void;
}

type Category =
  | 'NIFTY50'
  | 'NASDAQ100';

/*
 * Resolve the configured checkout URL, rejecting
 * insecure destinations the same way the checkout app
 * validates its return URL: no embedded credentials,
 * and HTTPS except for loopback hosts in development.
 */
function resolveCheckoutBaseUrl(): string | null {
  const configured =
    import.meta.env.VITE_CHECKOUT_BASE_URL;

  if (!configured) {
    return null;
  }

  let url: URL;

  try {
    url = new URL(configured);
  } catch {
    return null;
  }

  if (url.username || url.password) {
    return null;
  }

  const loopback = [
    'localhost',
    '127.0.0.1',
    '[::1]',
  ].includes(url.hostname);

  const development =
    import.meta.env.DEV === true;

  if (
    url.protocol !== 'https:' &&
    !(
      development &&
      loopback &&
      url.protocol === 'http:'
    )
  ) {
    return null;
  }

  return configured.replace(/\/$/, '');
}

const plans: Array<{
  category: Category;
  title: string;
  description: string;
}> = [
  {
    category: 'NIFTY50',
    title: 'NIFTY-50',
    description: 'Indian market briefing',
  },
  {
    category: 'NASDAQ100',
    title: 'NASDAQ-100',
    description: 'US market briefing',
  },
];

export default function Store({
  onBack,
}: StoreProps) {
  const [
    loadingCategory,
    setLoadingCategory,
  ] = useState<Category | null>(null);

  const [
    error,
    setError,
  ] = useState('');

  const [
    redirecting,
    setRedirecting,
  ] = useState(false);

  const [
    memberships,
    setMemberships,
  ] = useState<
    Partial<Record<Category, Membership | null>>
  >({});

  const [
    membershipsLoading,
    setMembershipsLoading,
  ] = useState(true);

  useEffect(() => {
    let cancelled = false;

    async function loadMemberships() {
      const [
        nifty,
        nasdaq,
      ] = await Promise.all([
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

      setMemberships({
        NIFTY50: nifty,
        NASDAQ100: nasdaq,
      });
      setMembershipsLoading(false);
    }

    loadMemberships();

    return () => {
      cancelled = true;
    };
  }, []);

  async function handleSubscribe(
    category: Category,
  ) {
    setError('');
    setLoadingCategory(category);

    try {
      const checkoutBaseUrl =
        resolveCheckoutBaseUrl();

      if (!checkoutBaseUrl) {
        throw new Error(
          'Checkout website is not configured.',
        );
      }

      const checkout =
        await createCheckout(category);

      const params =
        new URLSearchParams({
          order_id:
            checkout.orderId,
          amount:
            String(checkout.amount),
          currency:
            checkout.currency,
          key_id:
            checkout.keyId,
          category:
            checkout.category,
        });

      const checkoutUrl =
        `${checkoutBaseUrl}/?${params.toString()}`;

      setRedirecting(true);

      window.location.assign(
        checkoutUrl,
      );
    } catch (err) {
      logError(
        'Unable to start checkout',
        err,
      );

      setError(
        err instanceof Error
          ? err.message
          : 'Unable to start checkout. Please try again.',
      );

      setLoadingCategory(null);
      setRedirecting(false);
    }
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
          disabled={redirecting}
          aria-label="Back"
          className="mr-2 flex h-9 w-9 items-center justify-center rounded-full transition hover:bg-gray-100 disabled:opacity-50 dark:hover:bg-gray-800"
        >
          <ArrowLeft
            size={22}
            strokeWidth={1.8}
            className="text-gray-900 dark:text-white"
          />
        </button>

        <h1 className="flex-1 text-xl font-extrabold text-gray-900 dark:text-white">
          Store
        </h1>
      </header>

      {/* =====================================================
          CONTENT
          ===================================================== */}

      <main className="space-y-4 p-4">
        {/* Error */}

        {error && (
          <div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-medium text-red-700 dark:border-red-900 dark:bg-red-950/40 dark:text-red-400">
            {error}
          </div>
        )}

        <div className="overflow-hidden rounded-3xl border border-gray-200 bg-white shadow-sm dark:border-gray-800 dark:bg-gray-900">
          <div className="divide-y divide-gray-200 dark:divide-gray-800">

          {plans.map((plan) => {
            const isLoading =
              loadingCategory ===
              plan.category;
            const membership =
              memberships[plan.category];
            const active =
              isMembershipActive(
                membership,
              );
            const endLabel =
              formatMembershipDate(
                membership?.endDate,
              );

            return (
              <div
                key={plan.category}
                className="flex items-center justify-between gap-4 px-5 py-4"
              >
                <div className="min-w-0">
                  <h2 className="text-base font-semibold text-gray-900 dark:text-white">
                    {plan.title}
                  </h2>

                  <p className="mt-0.5 text-sm text-gray-400 dark:text-gray-500">
                    {plan.description}
                  </p>

                  {active && endLabel && (
                    <p className="mt-1 text-xs font-semibold text-green-600 dark:text-green-400">
                      Active until {endLabel}
                    </p>
                  )}
                </div>

                <div className="flex shrink-0 items-center gap-2">
                  <button
                    type="button"
                    disabled={
                      loadingCategory !== null ||
                      membershipsLoading
                    }
                    onClick={() =>
                      handleSubscribe(
                        plan.category,
                      )
                    }
                    className={`flex items-center gap-2 rounded-2xl px-4 py-2 text-sm font-bold shadow-sm transition disabled:opacity-50 ${
                      active
                        ? 'border border-gray-300 bg-white text-gray-800 hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-800 dark:text-gray-200 dark:hover:bg-gray-700'
                        : 'bg-blue-600 text-white hover:bg-blue-700'
                    }`}
                  >
                    {isLoading && (
                      <Loader2
                        size={15}
                        className="animate-spin"
                      />
                    )}
                    <span>
                      {membershipsLoading
                        ? '…'
                        : active
                          ? 'Renew for ₹99'
                          : 'Pay ₹99'}
                    </span>
                  </button>
                </div>
              </div>
            );
          })}
          </div>
        </div>

      </main>
    </div>
  );
}