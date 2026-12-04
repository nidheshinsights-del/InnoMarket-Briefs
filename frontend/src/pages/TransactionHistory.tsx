import {
  useEffect,
  useState,
} from 'react';

import {
  ArrowLeft,
  CreditCard,
  Loader2,
  Receipt,
} from 'lucide-react';

import {
  getTransactions,
  type Transaction,
} from '../api/payment';

import {
  logError,
} from '../utils/logger';

interface TransactionHistoryProps {
  onBack: () => void;
}

function formatDate(
  value: string,
): string {
  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat(
    'en-IN',
    {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    },
  ).format(date);
}

function formatAmount(
  amount: number,
  currency: string,
): string {
  if (currency === 'INR') {
    return new Intl.NumberFormat(
      'en-IN',
      {
        style: 'currency',
        currency: 'INR',
        maximumFractionDigits: 2,
      },
    ).format(amount / 100);
  }

  return `${currency} ${(amount / 100).toFixed(2)}`;
}

function getCategoryLabel(
  category: string,
): string {
  if (category === 'NIFTY50') {
    return 'NIFTY-50';
  }

  if (category === 'NASDAQ100') {
    return 'NASDAQ-100';
  }

  return category;
}

function getPaymentMethodLabel(
  method: string,
): string {
  if (!method) {
    return 'Payment';
  }

  return method
    .replace(/_/g, ' ')
    .replace(/\b\w/g, (letter) =>
      letter.toUpperCase(),
    );
}

export default function TransactionHistory({
  onBack,
}: TransactionHistoryProps) {
  const [
    transactions,
    setTransactions,
  ] = useState<Transaction[]>([]);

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

    async function loadTransactions() {
      setLoading(true);
      setError('');

      try {
        const result =
          await getTransactions();

        if (!cancelled) {
          setTransactions(result);
        }
      } catch (err) {
        logError(
          'Unable to load transactions',
          err,
        );

        if (!cancelled) {
          setError(
            'Unable to load your transaction history. Please try again.',
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadTransactions();

    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="min-h-screen bg-gray-50 text-gray-900 transition-colors duration-200 dark:bg-gray-950 dark:text-white">
      {/* Header */}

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
          Transaction History
        </h1>
      </header>

      {/* Content */}

      <main className="space-y-4 p-4">
        {loading && (
          <div className="flex min-h-[300px] items-center justify-center">
            <Loader2
              size={34}
              className="animate-spin text-blue-600"
            />
          </div>
        )}

        {!loading && error && (
          <div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm font-medium text-red-700 dark:border-red-900 dark:bg-red-950/40 dark:text-red-400">
            {error}
          </div>
        )}

        {!loading &&
          !error &&
          transactions.length === 0 && (
            <div className="flex min-h-[400px] flex-col items-center justify-center text-center">
              <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-3xl bg-gray-100 dark:bg-gray-800">
                <Receipt
                  size={28}
                  className="text-gray-400 dark:text-gray-500"
                />
              </div>

              <h2 className="text-lg font-bold text-gray-900 dark:text-white">
                No transactions yet
              </h2>

              <p className="mt-2 max-w-[280px] text-sm leading-5 text-gray-500 dark:text-gray-400">
                Your completed payments will
                appear here.
              </p>
            </div>
          )}

        {!loading &&
          !error &&
          transactions.length > 0 && (
            <div className="space-y-4">
              {transactions.map(
                (transaction) => (
                  <article
                    key={
                      transaction.transactionId
                    }
                    className="rounded-3xl border border-gray-200 bg-white p-4 shadow-sm dark:border-gray-800 dark:bg-gray-900"
                  >
                    <div className="flex items-start justify-between gap-4">
                      <div className="flex min-w-0 items-center gap-3">
                        <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-gray-100 dark:bg-gray-800">
                          <CreditCard
                            size={20}
                            className="text-gray-700 dark:text-gray-300"
                          />
                        </div>

                        <div className="min-w-0">
                          <h2 className="truncate text-sm font-bold text-gray-900 dark:text-white">
                            {getCategoryLabel(
                              transaction.category,
                            )}
                          </h2>

                          <p className="mt-1 text-xs text-gray-500 dark:text-gray-400">
                            {formatDate(
                              transaction.createdAt,
                            )}
                          </p>
                        </div>
                      </div>

                      <div className="shrink-0 text-right">
                        <p className="text-sm font-bold text-gray-900 dark:text-white">
                          {formatAmount(
                            transaction.amount,
                            transaction.currency,
                          )}
                        </p>

                        <span
                          className={`mt-1 inline-flex rounded-full px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide ${
                            transaction.status ===
                            'SUCCESS'
                              ? 'bg-green-50 text-green-700 dark:bg-green-950/40 dark:text-green-400'
                              : 'bg-gray-100 text-gray-500 dark:bg-gray-800 dark:text-gray-400'
                          }`}
                        >
                          {transaction.status}
                        </span>
                      </div>
                    </div>

                    <div className="mt-4 grid grid-cols-2 gap-3 border-t border-gray-200 pt-3 dark:border-gray-800">
                      <div>
                        <p className="text-[10px] font-bold uppercase tracking-wide text-gray-500 dark:text-gray-400">
                          Payment method
                        </p>

                        <p className="mt-1 text-xs text-gray-700 dark:text-gray-300">
                          {getPaymentMethodLabel(
                            transaction.paymentMethod,
                          )}
                        </p>
                      </div>

                      <div className="text-right">
                        <p className="text-[10px] font-bold uppercase tracking-wide text-gray-500 dark:text-gray-400">
                          Transaction ID
                        </p>

                        <p className="mt-1 truncate text-xs text-gray-500 dark:text-gray-400">
                          {
                            transaction.transactionId
                          }
                        </p>
                      </div>
                    </div>
                  </article>
                ),
              )}
            </div>
          )}
      </main>
    </div>
  );
}