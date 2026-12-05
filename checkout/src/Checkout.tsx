import {
  useEffect,
  useState,
} from 'react';

import {
  buildAppReturnUrl,
  readCheckoutParams,
  type CheckoutParams,
} from './checkoutParams';

import Disclaimer from './Disclaimer';

interface RazorpaySuccessResponse {
  razorpay_payment_id?: string;
  razorpay_order_id?: string;
  razorpay_signature?: string;
}

interface RazorpayOptions {
  key: string;
  order_id: string;
  amount: number;
  currency: string;
  name: string;
  description: string;
  theme: {
    color: string;
  };
  handler: (
    response: RazorpaySuccessResponse,
  ) => void;
  modal: {
    ondismiss: () => void;
  };
}

interface RazorpayInstance {
  open: () => void;
  on: (
    event: 'payment.failed',
    handler: () => void,
  ) => void;
}

type RazorpayConstructor = new (
  options: RazorpayOptions,
) => RazorpayInstance;

declare global {
  interface Window {
    Razorpay?: RazorpayConstructor;
  }
}

function categoryLabel(
  category: string,
) {
  if (category === 'NIFTY50') {
    return 'NIFTY-50';
  }

  if (category === 'NASDAQ100') {
    return 'NASDAQ-100';
  }

  return category;
}

function loadRazorpayScript():
  Promise<boolean> {
  return new Promise(
    (resolve) => {
      if (window.Razorpay) {
        resolve(true);
        return;
      }

      const existing =
        document.getElementById(
          'razorpay-checkout-js',
        );

      if (existing) {
        existing.addEventListener(
          'load',
          () =>
            resolve(
              !!window.Razorpay,
            ),
        );

        existing.addEventListener(
          'error',
          () => resolve(false),
        );

        return;
      }

      const script =
        document.createElement(
          'script',
        );

      script.id =
        'razorpay-checkout-js';

      script.src =
        'https://checkout.razorpay.com/v1/checkout.js';

      script.onload = () =>
        resolve(
          !!window.Razorpay,
        );

      script.onerror = () =>
        resolve(false);

      document.body.appendChild(
        script,
      );
    },
  );
}

let checkoutOpened = false;

function openRazorpay(
  params: CheckoutParams,
  onError: (message: string) => void,
  onDismiss: () => void,
) {
  if (!window.Razorpay) {
    onError(
      'Razorpay Checkout is not available.',
    );
    return;
  }

  const razorpay =
    new window.Razorpay({
      key: params.keyId,

      order_id:
        params.orderId,

      amount:
        params.amount,

      currency:
        params.currency,

      name:
        'InnoMarket Briefs',

      description:
        `${categoryLabel(params.category)} Market Briefing`,

      theme: {
        color:
          '#09090b',
      },

      handler:
        function (
          response: RazorpaySuccessResponse,
        ) {
          const paymentParams = new URLSearchParams();
          for (const [name, value] of Object.entries(response)) {
            if (value) {
              paymentParams.set(name, value);
            }
          }

          const returnUrl = buildAppReturnUrl(paymentParams);
          if (returnUrl) {
            window.location.assign(returnUrl.toString());
          } else {
            onError('The app return URL is not configured correctly.');
          }
        },

      modal: {
        ondismiss:
          function () {
            checkoutOpened = false;
            onDismiss();
          },
      },
    });

  razorpay.on(
    'payment.failed',
    function () {
      checkoutOpened = false;
      onError(
        'Payment failed. Please try again.',
      );
    },
  );

  razorpay.open();
}

export default function Checkout() {
  const [
    params,
    setParams,
  ] = useState<CheckoutParams | null>(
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
    const checkoutParams =
      readCheckoutParams(
        window.location.search,
      );

    setParams(
      checkoutParams,
    );

    if (!checkoutParams) {
      setError(
        'This checkout link is invalid or incomplete.',
      );

      setLoading(false);
      return;
    }

    if (!buildAppReturnUrl(new URLSearchParams())) {
      setParams(null);
      setError('The app return URL is not configured correctly.');
      setLoading(false);
      return;
    }

    let cancelled = false;

    loadRazorpayScript()
      .then(
        (loaded) => {
          if (cancelled) {
            return;
          }

          if (
            !loaded ||
            !window.Razorpay
          ) {
            setError(
              'Unable to load Razorpay Checkout.',
            );
            setLoading(false);
            return;
          }

          setLoading(false);

          if (checkoutOpened) {
            return;
          }

          checkoutOpened = true;

          openRazorpay(
            checkoutParams,
            setError,
            () => {
              setLoading(false);
            },
          );
        },
      );

    return () => {
      cancelled = true;
    };
  }, []);

  function openCheckout() {
    if (!params || checkoutOpened) {
      return;
    }

    setError('');
    checkoutOpened = true;

    openRazorpay(
      params,
      setError,
      () => {
        setLoading(false);
      },
    );
  }

  const returnUrl = buildAppReturnUrl(new URLSearchParams());

  function handleCancel() {
    if (returnUrl) {
      window.location.assign(returnUrl.toString());
    } else {
      window.history.back();
    }
  }

  return (
    <main
      className="
        min-h-screen
        bg-[#09090b]
        px-5
        py-10
        text-white
      "
    >
      <div
        className="
          mx-auto
          flex
          min-h-[80vh]
          max-w-lg
          flex-col
          justify-center
        "
      >
        <div
          className="
            rounded-[30px]
            border
            border-white/10
            bg-white/[0.04]
            p-7
          "
        >
          <div className="flex items-center justify-between">
            <p
              className="
                text-xs
                font-semibold
                uppercase
                tracking-[0.2em]
                text-white/40
              "
            >
              InnoMarket Briefs
            </p>

            <button
              type="button"
              onClick={handleCancel}
              className="
                text-xs
                font-medium
                text-white/50
                transition
                hover:text-white
              "
            >
              Cancel
            </button>
          </div>

          <h1
            className="
              mt-3
              text-3xl
              font-extrabold
            "
          >
            {params
              ? categoryLabel(
                  params.category,
                )
              : 'Membership'}
          </h1>

          <p
            className="
              mt-3
              text-sm
              leading-6
              text-white/50
            "
          >
            Continue securely with
            Razorpay. Available
            payment methods are
            presented by Razorpay
            during checkout.
          </p>

          {error && (
            <div
              className="
                mt-6
                rounded-2xl
                border
                border-red-500/20
                bg-red-500/10
                p-4
                text-sm
                text-red-300
              "
            >
              {error}
            </div>
          )}

          <button
            type="button"
            disabled={
              loading ||
              !params
            }
            onClick={
              openCheckout
            }
            className="
              mt-7
              h-13
              w-full
              rounded-2xl
              bg-white
              px-5
              text-sm
              font-bold
              text-black
              disabled:cursor-not-allowed
              disabled:opacity-50
            "
          >
            {loading
              ? 'Opening secure checkout…'
              : 'Continue to payment'}
          </button>

          <button
            type="button"
            onClick={handleCancel}
            className="
              mt-3
              flex
              h-11
              w-full
              items-center
              justify-center
              rounded-2xl
              border
              border-white/10
              bg-white/[0.02]
              text-sm
              font-semibold
              text-white/70
              transition
              hover:bg-white/[0.06]
              hover:text-white
            "
          >
            Cancel and return to app
          </button>

          <p
            className="
              mt-5
              text-center
              text-xs
              leading-5
              text-white/30
            "
          >
            Payment details are
            processed by Razorpay.
            InnoMarket Briefs does
            not store your card or
            UPI credentials.
          </p>
        </div>

        <Disclaimer />
      </div>
    </main>
  );
}