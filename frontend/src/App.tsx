import {
  useEffect,
  useState,
} from 'react';

import {
  AuthProvider,
} from './auth/AuthProvider';

import {
  useAuth,
} from './auth/AuthContext';

import {
  useTheme,
} from './theme/ThemeContext';

import Login from './pages/Login';
import Signup from './pages/Signup';
import ForgotPassword from './pages/ForgotPassword';
import Home from './pages/Home';
import Profile from './pages/Profile';
import Store from './pages/Store';
import Settings from './pages/Settings';
import TransactionHistory from './pages/TransactionHistory';

import Disclaimer from './components/Disclaimer';

import {
  confirmPayment,
} from './api/payment';

type Screen =
  | 'login'
  | 'signup'
  | 'forgot-password'
  | 'home'
  | 'profile'
  | 'store'
  | 'transactions'
  | 'settings';

function Application() {
  const {
    authenticated,
    loading,
    refreshAuth,
    logout,
  } = useAuth();

  const [
    screen,
    setScreen,
  ] = useState<Screen>(
    'login',
  );

  const [
    paymentNotice,
    setPaymentNotice,
  ] = useState('');

  const pendingPayment =
    hasPaymentConfirmation(
      window.location.search,
    );

  const [
    paymentSettled,
    setPaymentSettled,
  ] = useState(
    !pendingPayment,
  );

  useEffect(() => {
    if (!authenticated) {
      return;
    }

    const confirmation =
      readPaymentConfirmation(
        window.location.search,
      );

    if (!confirmation) {
      /*
       * There is nothing to confirm. The state was already
       * initialised as settled for this case.
       */
      return;
    }

    let cancelled = false;

    confirmPayment(confirmation)
      .then(() => {
        if (cancelled) {
          return;
        }

        window.history.replaceState(
          {},
          '',
          window.location.pathname,
        );

        setPaymentNotice(
          'Payment received. Your membership is active for one month.',
        );
        setScreen('home');
        setPaymentSettled(true);
      })
      .catch((error) => {
        if (cancelled) {
          return;
        }

        window.history.replaceState(
          {},
          '',
          window.location.pathname,
        );

        setPaymentNotice(
          error instanceof Error
            ? error.message
            : 'Unable to confirm the payment.',
        );
        setScreen('home');
        setPaymentSettled(true);
      });

    return () => {
      cancelled = true;
    };
  }, [authenticated]);

  if (
    loading ||
    (
      authenticated &&
      !paymentSettled
    )
  ) {
    return (
      <div
        className="
          flex
          min-h-screen
          items-center
          justify-center
          bg-[#050505]
          text-white
        "
      >
        <div
          className="
            h-10
            w-10
            animate-spin
            rounded-full
            border-4
            border-white/10
            border-t-white
          "
        />
      </div>
    );
  }

  /*
   * =========================================================
   * AUTHENTICATION
   * =========================================================
   */

  if (!authenticated) {
    if (screen === 'signup') {
      return (
        <Signup
          onBack={() =>
            setScreen('login')
          }
        />
      );
    }

    if (screen === 'forgot-password') {
      return (
        <ForgotPassword
          onBack={() =>
            setScreen('login')
          }
        />
      );
    }

    return (
      <Login
        onSuccess={() => {
          refreshAuth();
          setScreen('home');
        }}
        onSignup={() =>
          setScreen('signup')
        }
        onForgotPassword={() =>
          setScreen('forgot-password')
        }
      />
    );
  }

  /*
   * =========================================================
   * AUTHENTICATED SCREENS
   * =========================================================
   */

  switch (screen) {

    /*
     * -------------------------------------------------------
     * PROFILE
     * -------------------------------------------------------
     */

    case 'profile':
      return (
        <Profile
          onBack={() =>
            setScreen('home')
          }
          onStore={() =>
            setScreen('store')
          }
          onSettings={() =>
            setScreen('settings')
          }
        />
      );

    /*
     * -------------------------------------------------------
     * STORE
     * -------------------------------------------------------
     */

    case 'store':
      return (
        <Store
          onBack={() =>
            setScreen('profile')
          }
        />
      );

    /*
     * -------------------------------------------------------
     * TRANSACTION HISTORY
     * -------------------------------------------------------
     */

    case 'transactions':
      return (
        <TransactionHistory
          onBack={() =>
            setScreen('settings')
          }
        />
      );

    /*
     * -------------------------------------------------------
     * SETTINGS
     * -------------------------------------------------------
     */

    case 'settings':
      return (
        <Settings
          onBack={() =>
            setScreen('profile')
          }
          onLogout={() => {
            logout();
            setScreen('login');
          }}
          onTransactions={() =>
            setScreen('transactions')
          }
        />
      );

    /*
     * -------------------------------------------------------
     * HOME
     * -------------------------------------------------------
     */

    case 'home':
    default:
      return (
        <Home
          onProfile={() =>
            setScreen('profile')
          }
          paymentNotice={
            paymentNotice
          }
        />
      );
  }
}

/*
 * ===========================================================
 * THEMED APPLICATION
 * ===========================================================
 */

function ThemedApplication() {
  const {
    theme,
  } = useTheme();

  return (
    <div
      className={`
        min-h-screen
        w-full
        transition-colors
        duration-200
        ${
          theme === 'dark'
            ? 'bg-black'
            : 'bg-gray-200'
        }
      `}
    >
      <div
        className={`
          mx-auto
          min-h-screen
          w-full
          max-w-[480px]
          shadow-2xl
          transition-colors
          duration-200
          ${
            theme === 'dark'
              ? 'bg-gray-950'
              : 'bg-white'
          }
        `}
      >
        <Application />

        <Disclaimer />
      </div>
    </div>
  );
}

/*
 * ===========================================================
 * ROOT APPLICATION
 * ===========================================================
 */

function hasPaymentConfirmation(
  search: string,
) {
  return (
    readPaymentConfirmation(search) !==
    null
  );
}

function readPaymentConfirmation(
  search: string,
) {
  const params = new URLSearchParams(
    search,
  );

  const razorpayOrderId = params.get(
    'razorpay_order_id',
  );

  const razorpayPaymentId = params.get(
    'razorpay_payment_id',
  );

  const razorpaySignature = params.get(
    'razorpay_signature',
  );

  if (
    !razorpayOrderId ||
    !razorpayPaymentId ||
    !razorpaySignature
  ) {
    return null;
  }

  return {
    razorpayOrderId,
    razorpayPaymentId,
    razorpaySignature,
  };
}

export default function App() {
  return (
    <AuthProvider>
      <ThemedApplication />
    </AuthProvider>
  );
}