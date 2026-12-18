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
} from 'lucide-react';

import {
  requestPasswordReset,
  confirmPasswordReset,
  formatAuthError,
} from '../auth/authService';

interface ForgotPasswordProps {
  onBack: () => void;
}

type Step =
  | 'request'
  | 'reset'
  | 'done';

export default function ForgotPassword({
  onBack,
}: ForgotPasswordProps) {
  const [
    step,
    setStep,
  ] = useState<Step>('request');

  const [
    email,
    setEmail,
  ] = useState('');

  const [
    code,
    setCode,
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
    error,
    setError,
  ] = useState('');

  const [
    notice,
    setNotice,
  ] = useState('');

  const [
    sending,
    setSending,
  ] = useState(false);

  const [
    resetting,
    setResetting,
  ] = useState(false);

  async function handleRequest(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    setError('');
    setNotice('');
    setSending(true);

    const cleanEmail = email.trim();

    try {
      await requestPasswordReset(cleanEmail);
    } catch (error: unknown) {
      const err = error as { code?: string; name?: string };
      const errCode = err?.code ?? err?.name;

      if (
        errCode === 'LimitExceededException' ||
        errCode === 'TooManyRequestsException'
      ) {
        setError(
          'Too many attempts. Please try again later.',
        );
        setSending(false);
        return;
      }

      /*
       * Ignore "user not found" and other
       * errors so we do not reveal which
       * email addresses are registered.
       */
    }

    setNotice(
      `If an account exists for ${cleanEmail}, a verification code has been sent to it.`,
    );
    setStep('reset');
    setSending(false);
  }

  async function handleReset(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    setError('');
    setNotice('');

    if (password !== confirmPassword) {
      setError('Passwords do not match.');
      return;
    }

    setResetting(true);

    try {
      await confirmPasswordReset(
        email.trim(),
        code.trim(),
        password,
      );

      setStep('done');
    } catch (error: unknown) {
      setError(
        formatAuthError(
          error,
          'Unable to reset password. Please check the code and try again.',
        ),
      );
    } finally {
      setResetting(false);
    }
  }

  async function handleResend() {
    setError('');
    setNotice('');

    try {
      await requestPasswordReset(email.trim());
      setNotice('A new verification code has been sent.');
    } catch (error: unknown) {
      setError(
        error instanceof Error
          ? error.message
          : 'Unable to resend code.',
      );
    }
  }

  /*
   * Password reset complete state
   */
  if (step === 'done') {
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
              Password reset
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
              Your password has been updated. You can now sign in with your new password.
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
   * Code + new password entry state
   */
  if (step === 'reset') {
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
              Reset your password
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
              Enter the verification code we sent to{' '}
              <span className="font-semibold text-white">
                {email.trim()}
              </span>{' '}
              and choose a new password.
            </p>
          </div>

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

            {notice && (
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
                {notice}
              </div>
            )}

            <form
              onSubmit={handleReset}
              className="space-y-5"
            >
              {/* Verification code */}
              <div>
                <label
                  htmlFor="reset-code"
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
                    id="reset-code"
                    type="text"
                    inputMode="numeric"
                    autoComplete="one-time-code"
                    required
                    placeholder="Enter 6-digit code"
                    value={code}
                    onChange={(event) =>
                      setCode(event.target.value)
                    }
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

              {/* New password */}
              <div>
                <label
                  htmlFor="reset-password"
                  className="
                    mb-2.5
                    block
                    text-[13px]
                    font-semibold
                    text-gray-300
                  "
                >
                  New Password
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
                    id="reset-password"
                    type="password"
                    autoComplete="new-password"
                    required
                    placeholder="Create a new password"
                    value={password}
                    onChange={(event) =>
                      setPassword(event.target.value)
                    }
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

              {/* Confirm password */}
              <div>
                <label
                  htmlFor="reset-confirm-password"
                  className="
                    mb-2.5
                    block
                    text-[13px]
                    font-semibold
                    text-gray-300
                  "
                >
                  Confirm New Password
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
                    id="reset-confirm-password"
                    type="password"
                    autoComplete="new-password"
                    required
                    placeholder="Re-enter new password"
                    value={confirmPassword}
                    onChange={(event) =>
                      setConfirmPassword(event.target.value)
                    }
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

              {/* Reset password */}
              <button
                type="submit"
                disabled={resetting}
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
                {resetting
                  ? 'Resetting...'
                  : 'Reset password'}

                {!resetting && (
                  <ArrowRight
                    size={18}
                    strokeWidth={2}
                  />
                )}
              </button>
            </form>

            <div
              className="
                mt-5
                flex
                items-center
                justify-between
                border-t
                border-white/[0.06]
                pt-5
              "
            >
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
   * Request reset code state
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
            Forgot password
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
            Enter your email address and we'll send you a code to reset your password.
          </p>
        </div>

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
            onSubmit={handleRequest}
            className="space-y-5"
          >
            <div>
              <label
                htmlFor="reset-email"
                className="
                  mb-2.5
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
                  id="reset-email"
                  type="email"
                  autoComplete="email"
                  required
                  placeholder="you@example.com"
                  value={email}
                  onChange={(event) =>
                    setEmail(event.target.value)
                  }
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
              disabled={sending}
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
              {sending
                ? 'Sending code...'
                : 'Send reset code'}

              {!sending && (
                <ArrowRight
                  size={18}
                  strokeWidth={2}
                />
              )}
            </button>
          </form>

          <div
            className="
              mt-6
              border-t
              border-white/[0.06]
              pt-6
              text-center
            "
          >
            <button
              type="button"
              onClick={onBack}
              className="
                text-[14px]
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
