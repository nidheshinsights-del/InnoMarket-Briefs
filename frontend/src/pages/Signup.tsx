import {
  useState,
  type FormEvent,
} from 'react';

import {
  ArrowRight,
  KeyRound,
  Lock,
  Mail,
  RotateCcw,
  User,
} from 'lucide-react';

import {
  signUp,
  confirmSignUp,
  resendConfirmationCode,
  formatAuthError,
} from '../auth/authService';

interface SignupProps {
  onBack: () => void;
}

export default function Signup({
  onBack,
}: SignupProps) {
  const [
    firstName,
    setFirstName,
  ] = useState('');

  const [
    lastName,
    setLastName,
  ] = useState('');

  const [
    email,
    setEmail,
  ] = useState('');

  const [
    password,
    setPassword,
  ] = useState('');

  const [
    confirmPassword,
    setConfirmPassword,
  ] = useState('');

  const [
    code,
    setCode,
  ] = useState('');

  const [
    error,
    setError,
  ] = useState('');

  const [
    success,
    setSuccess,
  ] = useState(false);

  const [
    confirmed,
    setConfirmed,
  ] = useState(false);

  const [
    loading,
    setLoading,
  ] = useState(false);

  const [
    confirming,
    setConfirming,
  ] = useState(false);

  const [
    resendStatus,
    setResendStatus,
  ] = useState('');

  async function submit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    setError('');
    setResendStatus('');

    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setLoading(true);

    const cleanEmail = email.trim();

    try {
      await signUp(
        cleanEmail,
        password,
        firstName.trim(),
        lastName.trim(),
      );

      setSuccess(true);
    } catch (error: unknown) {
      const err = error as { code?: string; name?: string; message?: string };
      const isUsernameExists =
        err?.code === 'UsernameExistsException' ||
        err?.name === 'UsernameExistsException' ||
        (typeof err?.message === 'string' &&
          err.message.toLowerCase().includes('user already exists'));

      if (isUsernameExists) {
        try {
          await resendConfirmationCode(cleanEmail);
          setResendStatus('A verification code has been sent to your email.');
          setSuccess(true);
          return;
        } catch (resendError: unknown) {
          const resendErr = resendError as { code?: string; name?: string; message?: string };
          const isAlreadyConfirmed =
            resendErr?.code === 'InvalidParameterException' ||
            (typeof resendErr?.message === 'string' &&
              resendErr.message.toLowerCase().includes('already confirmed'));

          if (isAlreadyConfirmed) {
            setError('An account with this email already exists. Please sign in.');
            return;
          }

          setError(
            resendError instanceof Error
              ? resendError.message
              : 'Unable to send verification code. Please try again.',
          );
          return;
        }
      }

      setError(
        formatAuthError(
          error,
          'Unable to create account.',
        ),
      );
    } finally {
      setLoading(false);
    }
  }

  async function handleConfirm(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    setError('');
    setResendStatus('');
    setConfirming(true);

    try {
      await confirmSignUp(
        email.trim(),
        code.trim(),
      );

      setConfirmed(true);
    } catch (error: unknown) {
      setError(
        error instanceof Error
          ? error.message
          : 'Unable to verify code. Please check and try again.',
      );
    } finally {
      setConfirming(false);
    }
  }

  async function handleResend() {
    setError('');
    setResendStatus('');

    try {
      await resendConfirmationCode(
        email.trim(),
      );
      setResendStatus('A new verification code has been sent.');
    } catch (error: unknown) {
      setError(
        error instanceof Error
          ? error.message
          : 'Unable to resend code.',
      );
    }
  }

  /*
   * Account verified state
   */
  if (confirmed) {
    return (
      <main
        className="
          min-h-[100dvh]
          w-full
          overflow-y-auto
          bg-[#030712]
          px-5
          pb-[max(1.5rem,env(safe-area-inset-bottom))]
          pt-[max(1.5rem,env(safe-area-inset-top))]
          text-white
        "
      >
        <div
          className="
            mx-auto
            flex
            min-h-[calc(100dvh-3rem)]
            w-full
            max-w-[480px]
            flex-col
            justify-center
          "
        >
          <div
            className="
              rounded-[28px]
              border
              border-white/[0.07]
              bg-[#111827]
              p-6
              text-center
              shadow-[0_24px_80px_rgba(0,0,0,0.38)]
            "
          >
            <div
              className="
                mx-auto
                flex
                h-14
                w-14
                items-center
                justify-center
                rounded-2xl
                bg-green-500/10
              "
            >
              <div
                className="
                  flex
                  h-9
                  w-9
                  items-center
                  justify-center
                  rounded-full
                  border
                  border-green-500/30
                  bg-green-500/10
                  text-green-400
                "
              >
                ✓
              </div>
            </div>

            <h2
              className="
                mt-6
                text-2xl
                font-bold
                tracking-tight
                text-white
              "
            >
              Account verified
            </h2>

            <p
              className="
                mx-auto
                mt-3
                max-w-[320px]
                text-sm
                leading-6
                text-gray-400
              "
            >
              Your email has been verified. You can now sign in to InnoMarket Briefs.
            </p>

            <button
              type="button"
              onClick={onBack}
              className="
                mt-7
                flex
                h-14
                w-full
                items-center
                justify-center
                gap-2
                rounded-2xl
                bg-blue-600
                text-[15px]
                font-bold
                text-white
                shadow-[0_10px_30px_rgba(37,99,235,0.22)]
                transition
                hover:bg-blue-500
                active:scale-[0.99]
              "
            >
              Continue to Sign In
              <ArrowRight size={18} strokeWidth={2} />
            </button>
          </div>
        </div>
      </main>
    );
  }

  /*
   * Verification code entry state
   */
  if (success) {
    return (
      <main
        className="
          min-h-[100dvh]
          w-full
          overflow-y-auto
          bg-[#030712]
          px-5
          pb-[max(1.5rem,env(safe-area-inset-bottom))]
          pt-[max(1.5rem,env(safe-area-inset-top))]
          text-white
        "
      >
        <div
          className="
            mx-auto
            flex
            min-h-[calc(100dvh-3rem)]
            w-full
            max-w-[480px]
            flex-col
            justify-center
          "
        >
          <div className="mb-6 px-1">
            <h1
              className="
                text-[32px]
                font-bold
                leading-[1.1]
                tracking-[-0.03em]
                text-white
              "
            >
              Verify your email
            </h1>

            <p
              className="
                mt-3
                max-w-[340px]
                text-[15px]
                leading-6
                text-gray-400
              "
            >
              We sent a verification code to <span className="font-semibold text-white">{email}</span>.
            </p>
          </div>

          <div
            className="
              rounded-[28px]
              border
              border-white/[0.07]
              bg-[#111827]
              p-6
              shadow-[0_24px_80px_rgba(0,0,0,0.38)]
            "
          >
            {error && (
              <div
                className="
                  mb-5
                  rounded-2xl
                  border
                  border-red-500/20
                  bg-red-500/10
                  px-4
                  py-3
                  text-[13px]
                  leading-5
                  text-red-300
                "
              >
                {error}
              </div>
            )}

            {resendStatus && (
              <div
                className="
                  mb-5
                  rounded-2xl
                  border
                  border-blue-500/20
                  bg-blue-500/10
                  px-4
                  py-3
                  text-[13px]
                  leading-5
                  text-blue-300
                "
              >
                {resendStatus}
              </div>
            )}

            <form onSubmit={handleConfirm} className="space-y-5">
              <div>
                <label
                  htmlFor="signup-code"
                  className="
                    mb-2.5
                    block
                    text-[13px]
                    font-semibold
                    text-gray-300
                  "
                >
                  Verification Code
                </label>

                <div className="relative">
                  <KeyRound
                    size={18}
                    strokeWidth={1.8}
                    className="
                      pointer-events-none
                      absolute
                      left-4
                      top-1/2
                      -translate-y-1/2
                      text-gray-500
                    "
                  />

                  <input
                    id="signup-code"
                    type="text"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    required
                    placeholder="Enter 6-digit code"
                    value={code}
                    onChange={(event) => setCode(event.target.value)}
                    className="
                      h-14
                      w-full
                      rounded-2xl
                      border
                      border-white/[0.08]
                      bg-[#1f2a44]
                      pl-11
                      pr-4
                      text-[15px]
                      font-medium
                      text-white
                      outline-none
                      transition
                      duration-200
                      placeholder:text-gray-500
                      focus:border-blue-500
                      focus:bg-[#24304c]
                      focus:ring-4
                      focus:ring-blue-500/10
                    "
                  />
                </div>
              </div>

              <button
                type="submit"
                disabled={confirming}
                className="
                  flex
                  h-14
                  w-full
                  items-center
                  justify-center
                  gap-2
                  rounded-2xl
                  bg-blue-600
                  text-[15px]
                  font-bold
                  text-white
                  shadow-[0_10px_30px_rgba(37,99,235,0.22)]
                  transition
                  hover:bg-blue-500
                  active:scale-[0.99]
                  disabled:cursor-not-allowed
                  disabled:opacity-50
                "
              >
                {confirming ? 'Verifying...' : 'Verify Code'}
                {!confirming && <ArrowRight size={18} strokeWidth={2} />}
              </button>
            </form>

            <div className="mt-5 flex items-center justify-between border-t border-white/[0.06] pt-5">
              <button
                type="button"
                onClick={handleResend}
                className="
                  flex
                  items-center
                  gap-1.5
                  text-[13px]
                  font-medium
                  text-gray-400
                  transition
                  hover:text-white
                "
              >
                <RotateCcw size={14} />
                Resend code
              </button>

              <button
                type="button"
                onClick={onBack}
                className="
                  text-[13px]
                  font-semibold
                  text-blue-500
                  transition
                  hover:text-blue-400
                "
              >
                Back to Sign in
              </button>
            </div>
          </div>
        </div>
      </main>
    );
  }

  /*
   * Create account
   */
  return (
    <main
      className="
        min-h-[100dvh]
        w-full
        overflow-y-auto
        bg-[#030712]
        px-5
        pb-[max(1.5rem,env(safe-area-inset-bottom))]
        pt-[max(1.5rem,env(safe-area-inset-top))]
        text-white
      "
    >
      <div
        className="
          mx-auto
          flex
          min-h-[calc(100dvh-3rem)]
          w-full
          max-w-[480px]
          flex-col
          justify-center
        "
      >
        {/* Heading */}
        <div className="mb-8 px-1">
          <h1
            className="
              text-[32px]
              font-bold
              leading-[1.1]
              tracking-[-0.03em]
              text-white
            "
          >
            Create account
          </h1>

          <p
            className="
              mt-3
              max-w-[340px]
              text-[15px]
              leading-6
              text-gray-400
            "
          >
            Sign up to access InnoMarket Briefs.
          </p>
        </div>

        {/* Authentication Card */}
        <div
          className="
            rounded-[28px]
            border
            border-white/[0.07]
            bg-[#111827]
            p-5
            shadow-[0_24px_80px_rgba(0,0,0,0.38)]
            sm:p-6
          "
        >
          {error && (
            <div
              className="
                mb-5
                rounded-2xl
                border
                border-red-500/20
                bg-red-500/10
                px-4
                py-3
                text-[13px]
                leading-5
                text-red-300
              "
            >
              {error}
            </div>
          )}

          <form
            onSubmit={submit}
            className="space-y-4"
          >
            {/* Name Fields (First & Last) */}
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label
                  htmlFor="signup-firstname"
                  className="
                    mb-2
                    block
                    text-[13px]
                    font-semibold
                    text-gray-300
                  "
                >
                  First Name
                </label>

                <div className="relative">
                  <User
                    size={17}
                    strokeWidth={1.8}
                    className="
                      pointer-events-none
                      absolute
                      left-3.5
                      top-1/2
                      -translate-y-1/2
                      text-gray-500
                    "
                  />

                  <input
                    id="signup-firstname"
                    type="text"
                    autoComplete="given-name"
                    required
                    placeholder="First name"
                    value={firstName}
                    onChange={(event) =>
                      setFirstName(event.target.value)
                    }
                    className="
                      h-13
                      w-full
                      rounded-2xl
                      border
                      border-white/[0.08]
                      bg-[#1f2a44]
                      pl-10
                      pr-3
                      text-[14px]
                      font-medium
                      text-white
                      outline-none
                      transition
                      duration-200
                      placeholder:text-gray-500
                      focus:border-blue-500
                      focus:bg-[#24304c]
                      focus:ring-4
                      focus:ring-blue-500/10
                    "
                  />
                </div>
              </div>

              <div>
                <label
                  htmlFor="signup-lastname"
                  className="
                    mb-2
                    block
                    text-[13px]
                    font-semibold
                    text-gray-300
                  "
                >
                  Last Name
                </label>

                <div className="relative">
                  <User
                    size={17}
                    strokeWidth={1.8}
                    className="
                      pointer-events-none
                      absolute
                      left-3.5
                      top-1/2
                      -translate-y-1/2
                      text-gray-500
                    "
                  />

                  <input
                    id="signup-lastname"
                    type="text"
                    autoComplete="family-name"
                    required
                    placeholder="Last name"
                    value={lastName}
                    onChange={(event) =>
                      setLastName(event.target.value)
                    }
                    className="
                      h-13
                      w-full
                      rounded-2xl
                      border
                      border-white/[0.08]
                      bg-[#1f2a44]
                      pl-10
                      pr-3
                      text-[14px]
                      font-medium
                      text-white
                      outline-none
                      transition
                      duration-200
                      placeholder:text-gray-500
                      focus:border-blue-500
                      focus:bg-[#24304c]
                      focus:ring-4
                      focus:ring-blue-500/10
                    "
                  />
                </div>
              </div>
            </div>

            {/* Email */}
            <div>
              <label
                htmlFor="signup-email"
                className="
                  mb-2
                  block
                  text-[13px]
                  font-semibold
                  text-gray-300
                "
              >
                Email
              </label>

              <div className="relative">
                <Mail
                  size={18}
                  strokeWidth={1.8}
                  className="
                    pointer-events-none
                    absolute
                    left-4
                    top-1/2
                    -translate-y-1/2
                    text-gray-500
                  "
                />

                <input
                  id="signup-email"
                  type="email"
                  autoComplete="email"
                  required
                  placeholder="you@example.com"
                  value={email}
                  onChange={(event) =>
                    setEmail(event.target.value)
                  }
                  className="
                    h-13
                    w-full
                    rounded-2xl
                    border
                    border-white/[0.08]
                    bg-[#1f2a44]
                    pl-11
                    pr-4
                    text-[14px]
                    font-medium
                    text-white
                    outline-none
                    transition
                    duration-200
                    placeholder:text-gray-500
                    focus:border-blue-500
                    focus:bg-[#24304c]
                    focus:ring-4
                    focus:ring-blue-500/10
                  "
                />
              </div>
            </div>

            {/* Password */}
            <div>
              <label
                htmlFor="signup-password"
                className="
                  mb-2
                  block
                  text-[13px]
                  font-semibold
                  text-gray-300
                "
              >
                Password
              </label>

              <div className="relative">
                <Lock
                  size={18}
                  strokeWidth={1.8}
                  className="
                    pointer-events-none
                    absolute
                    left-4
                    top-1/2
                    -translate-y-1/2
                    text-gray-500
                  "
                />

                <input
                  id="signup-password"
                  type="password"
                  autoComplete="new-password"
                  required
                  placeholder="Create a password"
                  value={password}
                  onChange={(event) =>
                    setPassword(event.target.value)
                  }
                  className="
                    h-13
                    w-full
                    rounded-2xl
                    border
                    border-white/[0.08]
                    bg-[#1f2a44]
                    pl-11
                    pr-4
                    text-[14px]
                    font-medium
                    text-white
                    outline-none
                    transition
                    duration-200
                    placeholder:text-gray-500
                    focus:border-blue-500
                    focus:bg-[#24304c]
                    focus:ring-4
                    focus:ring-blue-500/10
                  "
                />
              </div>
            </div>

            {/* Confirm Password */}
            <div>
              <label
                htmlFor="signup-confirm-password"
                className="
                  mb-2
                  block
                  text-[13px]
                  font-semibold
                  text-gray-300
                "
              >
                Confirm Password
              </label>

              <div className="relative">
                <Lock
                  size={18}
                  strokeWidth={1.8}
                  className="
                    pointer-events-none
                    absolute
                    left-4
                    top-1/2
                    -translate-y-1/2
                    text-gray-500
                  "
                />

                <input
                  id="signup-confirm-password"
                  type="password"
                  autoComplete="new-password"
                  required
                  placeholder="Re-enter your password"
                  value={confirmPassword}
                  onChange={(event) =>
                    setConfirmPassword(event.target.value)
                  }
                  className="
                    h-13
                    w-full
                    rounded-2xl
                    border
                    border-white/[0.08]
                    bg-[#1f2a44]
                    pl-11
                    pr-4
                    text-[14px]
                    font-medium
                    text-white
                    outline-none
                    transition
                    duration-200
                    placeholder:text-gray-500
                    focus:border-blue-500
                    focus:bg-[#24304c]
                    focus:ring-4
                    focus:ring-blue-500/10
                  "
                />
              </div>
            </div>

            {/* Create Account */}
            <button
              type="submit"
              disabled={loading}
              className="
                flex
                h-14
                w-full
                items-center
                justify-center
                gap-2
                rounded-2xl
                bg-blue-600
                text-[15px]
                font-bold
                text-white
                shadow-[0_10px_30px_rgba(37,99,235,0.22)]
                transition
                duration-200
                hover:bg-blue-500
                active:scale-[0.99]
                disabled:cursor-not-allowed
                disabled:opacity-50
              "
            >
              {loading
                ? 'Creating account...'
                : 'Create Account'}

              {!loading && (
                <ArrowRight
                  size={18}
                  strokeWidth={2}
                />
              )}
            </button>
          </form>

          {/* Login */}
          <div
            className="
              mt-6
              border-t
              border-white/[0.06]
              pt-6
              text-center
            "
          >
            <p className="text-[13px] text-gray-500">
              Already have an account?
            </p>

            <button
              type="button"
              onClick={onBack}
              className="
                mt-2
                text-[14px]
                font-semibold
                text-blue-500
                transition
                hover:text-blue-400
              "
            >
              Sign in
            </button>
          </div>
        </div>

        {/* Footer */}
        <p
          className="
            mt-6
            px-2
            text-center
            text-[11px]
            leading-5
            text-gray-600
          "
        >
          Secure access to InnoMarket Briefs
        </p>

      </div>
    </main>
  );
}
