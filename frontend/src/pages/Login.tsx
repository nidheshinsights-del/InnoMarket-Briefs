import { useState } from 'react';
import type { FormEvent } from 'react';

import {
  ArrowRight,
  Lock,
  Mail,
} from 'lucide-react';

import { useAuth } from '../auth/AuthContext';

interface LoginProps {
  onSuccess: () => void;
  onSignup: () => void;
  onForgotPassword: () => void;
}

export default function Login({
  onSuccess,
  onSignup,
  onForgotPassword,
}: LoginProps) {
  const {
    login,
  } = useAuth();

  const [
    email,
    setEmail,
  ] = useState('');

  const [
    password,
    setPassword,
  ] = useState('');

  const [
    error,
    setError,
  ] = useState('');

  const [
    submitting,
    setSubmitting,
  ] = useState(false);

  async function handleSubmit(
    event: FormEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    setError('');
    setSubmitting(true);

    try {
      await login(
        email.trim(),
        password,
      );

      onSuccess();
    } catch (error) {
      setError(
        error instanceof Error
          ? error.message
          : 'Unable to sign in.',
      );
    } finally {
      setSubmitting(false);
    }
  }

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
            Welcome back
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
            Sign in to access InnoMarket Briefs.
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
          <form
            onSubmit={handleSubmit}
            className="space-y-5"
          >

            {/* Email */}
            <div>
              <label
                htmlFor="login-email"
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
                  id="login-email"
                  type="email"
                  autoComplete="email"
                  value={email}
                  onChange={(event) =>
                    setEmail(event.target.value)
                  }
                  placeholder="you@example.com"
                  required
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

            {/* Password */}
            <div>
              <div
                className="
                  mb-2.5
                  flex
                  items-center
                  justify-between
                "
              >
                <label
                  htmlFor="login-password"
                  className="
                    block
                    text-[13px]
                    font-semibold
                    text-gray-300
                  "
                >
                  Password
                </label>

                <button
                  type="button"
                  onClick={onForgotPassword}
                  className="
                    text-[13px]
                    font-semibold
                    text-blue-500
                    transition
                    hover:text-blue-400
                  "
                >
                  Forgot password?
                </button>
              </div>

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
                  id="login-password"
                  type="password"
                  autoComplete="current-password"
                  value={password}
                  onChange={(event) =>
                    setPassword(event.target.value)
                  }
                  placeholder="Enter your password"
                  required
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

            {/* Error */}
            {error && (
              <div
                className="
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

            {/* Sign In */}
            <button
              type="submit"
              disabled={submitting}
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
              {submitting
                ? 'Signing in...'
                : 'Sign in'}

              {!submitting && (
                <ArrowRight
                  size={18}
                  strokeWidth={2}
                />
              )}
            </button>
          </form>

          {/* Signup */}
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
              Don't have an account?
            </p>

            <button
              type="button"
              onClick={onSignup}
              className="
                mt-2
                text-[14px]
                font-semibold
                text-blue-500
                transition
                hover:text-blue-400
              "
            >
              Sign up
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