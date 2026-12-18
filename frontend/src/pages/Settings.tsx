import {
  useState,
} from 'react';

import {
  ArrowLeft,
  ChevronRight,
  CircleHelp,
  History,
  Info,
  LockKeyhole,
  LogOut,
  Mail,
  MessageSquare,
  FileText,
  HelpCircle,
  X,
  Loader2,
} from 'lucide-react';

import {
  changePassword,
  formatAuthError,
  PASSWORD_POLICY_MESSAGE,
} from '../auth/authService';

import {
  DISCLAIMER_TEXT,
} from '../components/Disclaimer';

interface SettingsProps {
  onBack: () => void;
  onLogout: () => void;
  onTransactions: () => void;
}

type Modal =
  | 'password'
  | 'help'
  | 'about'
  | null;

interface SettingsItemProps {
  label: string;
  icon: React.ComponentType<{
    size?: number;
    className?: string;
    strokeWidth?: number;
  }>;
  onClick: () => void;
  destructive?: boolean;
}

function SettingsItem({
  label,
  icon: Icon,
  onClick,
  destructive = false,
}: SettingsItemProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex h-[68px] w-full items-center justify-between border-b border-gray-200 px-4 text-left transition last:border-b-0 hover:bg-gray-50 active:bg-gray-100 dark:border-gray-800 dark:hover:bg-gray-800 dark:active:bg-gray-800"
    >
      <div className="flex items-center gap-3">

        <div
          className={`flex h-10 w-10 items-center justify-center rounded-xl ${
            destructive
              ? 'bg-red-50 dark:bg-red-950/40'
              : 'bg-gray-100 dark:bg-gray-800'
          }`}
        >
          <Icon
            size={19}
            strokeWidth={1.8}
            className={
              destructive
                ? 'text-red-500 dark:text-red-400'
                : 'text-gray-700 dark:text-gray-300'
            }
          />
        </div>

        <span
          className={`text-sm font-medium ${
            destructive
              ? 'text-red-600 dark:text-red-400'
              : 'text-gray-900 dark:text-white'
          }`}
        >
          {label}
        </span>

      </div>

      <ChevronRight
        size={19}
        strokeWidth={1.8}
        className="text-gray-300 dark:text-gray-600"
      />
    </button>
  );
}

interface ModalShellProps {
  title: string;
  onClose: () => void;
  children: React.ReactNode;
}

function ModalShell({
  title,
  onClose,
  children,
}: ModalShellProps) {
  return (
    <div
      className="
        fixed
        inset-0
        z-[100]
        flex
        items-center
        justify-center
        bg-black/75
        p-4
        backdrop-blur-sm
      "
    >
      <div
        className="w-full max-w-[480px] rounded-[28px] border border-gray-200 bg-white shadow-2xl dark:border-gray-800 dark:bg-gray-900"
      >

        <div className="flex items-center justify-between border-b border-gray-200 px-5 py-4 dark:border-gray-800">
          <h2 className="text-lg font-bold text-gray-900 dark:text-white">
            {title}
          </h2>

          <button
            type="button"
            onClick={onClose}
            aria-label="Close"
            className="flex h-9 w-9 items-center justify-center rounded-full text-gray-400 hover:bg-gray-100 hover:text-gray-900 dark:hover:bg-gray-800 dark:hover:text-white"
          >
            <X size={20} />
          </button>
        </div>

        <div
          className="
            max-h-[75vh]
            overflow-y-auto
            px-5
            pb-6
            pt-5
          "
        >
          {children}
        </div>

      </div>
    </div>
  );
}

export default function Settings({
  onBack,
  onLogout,
  onTransactions,
}: SettingsProps) {
  const [
    modal,
    setModal,
  ] = useState<Modal>(null);

  const [
    helpSection,
    setHelpSection,
  ] = useState<
    'menu' |
    'terms' |
    'faq' |
    'tickets'
  >('menu');

  const [
    currentPassword,
    setCurrentPassword,
  ] = useState('');

  const [
    newPassword,
    setNewPassword,
  ] = useState('');

  const [
    confirmPassword,
    setConfirmPassword,
  ] = useState('');

  const [
    pwLoading,
    setPwLoading,
  ] = useState(false);

  const [
    pwError,
    setPwError,
  ] = useState('');

  const [
    pwSuccess,
    setPwSuccess,
  ] = useState('');

  function openHelp() {
    setHelpSection('menu');
    setModal('help');
  }

  function closeModal() {
    setModal(null);
    setHelpSection('menu');
    setCurrentPassword('');
    setNewPassword('');
    setConfirmPassword('');
    setPwError('');
    setPwSuccess('');
  }

  async function handlePasswordSubmit(
    event: React.FormEvent,
  ) {
    event.preventDefault();
    setPwError('');
    setPwSuccess('');

    if (!currentPassword) {
      setPwError('Please enter your current password.');
      return;
    }

    if (newPassword.length < 8) {
      setPwError(PASSWORD_POLICY_MESSAGE);
      return;
    }

    if (newPassword !== confirmPassword) {
      setPwError('New passwords do not match.');
      return;
    }

    setPwLoading(true);

    try {
      await changePassword(
        currentPassword,
        newPassword,
      );
      setPwSuccess('Password changed successfully.');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err) {
      setPwError(
        formatAuthError(err, 'Failed to change password.'),
      );
    } finally {
      setPwLoading(false);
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
          Settings
        </h1>
      </header>

      {/* =====================================================
          CONTENT
          ===================================================== */}

      <main className="space-y-4 p-4">

        {/* Account */}

        <p className="mb-2 px-1 text-xs font-bold uppercase tracking-wide text-gray-500 dark:text-gray-400">
          Account
        </p>

        <div className="overflow-hidden rounded-3xl border border-gray-200 bg-white shadow-sm dark:border-gray-800 dark:bg-gray-900">

          <SettingsItem
            label="Password"
            icon={LockKeyhole}
            onClick={() =>
              setModal('password')
            }
          />

          <SettingsItem
            label="Transaction History"
            icon={History}
            onClick={onTransactions}
          />

        </div>

        {/* Support */}

        <p className="mb-2 mt-3 px-1 text-xs font-bold uppercase tracking-wide text-gray-500 dark:text-gray-400">
          Support
        </p>

        <div className="overflow-hidden rounded-3xl border border-gray-200 bg-white shadow-sm dark:border-gray-800 dark:bg-gray-900">

          <SettingsItem
            label="Help"
            icon={CircleHelp}
            onClick={openHelp}
          />

          <SettingsItem
            label="About Us"
            icon={Info}
            onClick={() =>
              setModal('about')
            }
          />

        </div>

        {/* Logout */}

        <div className="overflow-hidden rounded-3xl border border-red-200 bg-white shadow-sm dark:border-red-900 dark:bg-gray-900">
          <SettingsItem
            label="Logout"
            icon={LogOut}
            destructive
            onClick={onLogout}
          />
        </div>

      </main>

      {/* =====================================================
          PASSWORD
          ===================================================== */}

      {modal === 'password' && (
        <ModalShell
          title="Password"
          onClose={closeModal}
        >
          <form
            onSubmit={handlePasswordSubmit}
            className="space-y-4"
          >
            <div
              className="
                rounded-2xl
                border
                border-gray-200
                bg-gray-50
                p-4
                dark:border-gray-800
                dark:bg-gray-800/50
              "
            >
              <div className="flex items-center gap-2">
                <LockKeyhole
                  size={20}
                  className="text-gray-500 dark:text-gray-400"
                />
                <h3 className="font-semibold text-gray-900 dark:text-white">
                  Change Password
                </h3>
              </div>
              <p
                className="
                  mt-1
                  text-xs
                  leading-5
                  text-gray-500
                  dark:text-gray-400
                "
              >
                Password must be 8 to 256 characters long and include at least one uppercase letter, one lowercase letter, and one number.
              </p>
            </div>

            {pwError && (
              <div className="rounded-xl border border-red-200 bg-red-50 p-3 text-xs font-medium text-red-700 dark:border-red-900 dark:bg-red-950/40 dark:text-red-400">
                {pwError}
              </div>
            )}

            {pwSuccess && (
              <div className="rounded-xl border border-green-200 bg-green-50 p-3 text-xs font-medium text-green-700 dark:border-green-900 dark:bg-green-950/40 dark:text-green-400">
                {pwSuccess}
              </div>
            )}

            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700 dark:text-gray-300">
                Current Password
              </label>
              <input
                type="password"
                value={currentPassword}
                onChange={(e) =>
                  setCurrentPassword(e.target.value)
                }
                placeholder="Enter current password"
                required
                className="w-full rounded-xl border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 focus:border-blue-500 focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700 dark:text-gray-300">
                New Password
              </label>
              <input
                type="password"
                value={newPassword}
                onChange={(e) =>
                  setNewPassword(e.target.value)
                }
                placeholder="Enter new password"
                required
                className="w-full rounded-xl border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 focus:border-blue-500 focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-gray-700 dark:text-gray-300">
                Confirm New Password
              </label>
              <input
                type="password"
                value={confirmPassword}
                onChange={(e) =>
                  setConfirmPassword(e.target.value)
                }
                placeholder="Confirm new password"
                required
                className="w-full rounded-xl border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 focus:border-blue-500 focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              />
            </div>

            <div className="flex gap-3 pt-2">
              <button
                type="button"
                onClick={closeModal}
                className="
                  h-11
                  flex-1
                  rounded-xl
                  border
                  border-gray-300
                  bg-white
                  text-sm
                  font-semibold
                  text-gray-700
                  transition
                  hover:bg-gray-50
                  dark:border-gray-700
                  dark:bg-gray-800
                  dark:text-gray-300
                  dark:hover:bg-gray-700
                "
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={pwLoading}
                className="
                  flex
                  h-11
                  flex-1
                  items-center
                  justify-center
                  gap-2
                  rounded-xl
                  bg-blue-600
                  text-sm
                  font-bold
                  text-white
                  transition
                  hover:bg-blue-700
                  disabled:opacity-50
                "
              >
                {pwLoading && (
                  <Loader2
                    size={16}
                    className="animate-spin"
                  />
                )}
                Update Password
              </button>
            </div>
          </form>
        </ModalShell>
      )}

      {/* =====================================================
          HELP
          ===================================================== */}

      {modal === 'help' && (
        <ModalShell
          title="Help"
          onClose={closeModal}
        >
          {helpSection === 'menu' && (
            <div className="space-y-3">

              <p
                className="
                  mb-4
                  text-sm
                  leading-5
                  text-gray-500
                  dark:text-gray-400
                "
              >
                Find answers, review our terms,
                or contact support.
              </p>

              <button
                type="button"
                onClick={() =>
                  setHelpSection('terms')
                }
                className="
                  flex
                  w-full
                  items-center
                  gap-3
                  rounded-2xl
                  border
                  border-gray-200
                  bg-gray-50
                  p-4
                  text-left
                  transition
                  hover:bg-gray-100
                  dark:border-gray-800
                  dark:bg-gray-800/50
                  dark:hover:bg-gray-800
                "
              >
                <FileText
                  size={20}
                  className="text-gray-500 dark:text-gray-400"
                />

                <div>
                  <p className="text-sm font-semibold">
                    Terms
                  </p>

                  <p className="mt-1 text-xs text-gray-400 dark:text-gray-500">
                    Terms of service and usage
                  </p>
                </div>

                <ChevronRight
                  size={18}
                  className="ml-auto text-gray-300 dark:text-gray-600"
                />
              </button>

              <button
                type="button"
                onClick={() =>
                  setHelpSection('faq')
                }
                className="
                  flex
                  w-full
                  items-center
                  gap-3
                  rounded-2xl
                  border
                  border-gray-200
                  bg-gray-50
                  p-4
                  text-left
                  transition
                  hover:bg-gray-100
                  dark:border-gray-800
                  dark:bg-gray-800/50
                  dark:hover:bg-gray-800
                "
              >
                <HelpCircle
                  size={20}
                  className="text-gray-500 dark:text-gray-400"
                />

                <div>
                  <p className="text-sm font-semibold">
                    FAQ
                  </p>

                  <p className="mt-1 text-xs text-gray-400 dark:text-gray-500">
                    Frequently asked questions
                  </p>
                </div>

                <ChevronRight
                  size={18}
                  className="ml-auto text-gray-300 dark:text-gray-600"
                />
              </button>

              <button
                type="button"
                onClick={() =>
                  setHelpSection('tickets')
                }
                className="
                  flex
                  w-full
                  items-center
                  gap-3
                  rounded-2xl
                  border
                  border-gray-200
                  bg-gray-50
                  p-4
                  text-left
                  transition
                  hover:bg-gray-100
                  dark:border-gray-800
                  dark:bg-gray-800/50
                  dark:hover:bg-gray-800
                "
              >
                <MessageSquare
                  size={20}
                  className="text-gray-500 dark:text-gray-400"
                />

                <div>
                  <p className="text-sm font-semibold">
                    Tickets
                  </p>

                  <p className="mt-1 text-xs text-gray-400 dark:text-gray-500">
                    Contact support
                  </p>
                </div>

                <ChevronRight
                  size={18}
                  className="ml-auto text-gray-300 dark:text-gray-600"
                />
              </button>

            </div>
          )}

          {helpSection === 'terms' && (
            <div>
              <button
                type="button"
                onClick={() =>
                  setHelpSection('menu')
                }
                className="
                  mb-5
                  text-sm
                  text-gray-500
                  dark:text-gray-400
                  hover:text-gray-900
                  dark:hover:text-white
                "
              >
                ← Back
              </button>

              <h3 className="text-lg font-bold">
                Terms
              </h3>

              <p
                className="
                  mt-3
                  text-sm
                  leading-6
                  text-gray-500
                  dark:text-gray-400
                "
              >
                InnoMarket Briefs provides
                market research and informational
                briefings. Please review the full
                terms of service before using the
                service.
              </p>

              <div
                className="
                  mt-4
                  rounded-2xl
                  border
                  border-gray-200
                  bg-gray-50
                  p-4
                  dark:border-gray-800
                  dark:bg-gray-800/50
                "
              >
                <p className="text-sm font-semibold">
                  Disclaimer
                </p>

                <p
                  className="
                    mt-1
                    text-sm
                    leading-6
                    text-gray-500
                    dark:text-gray-400
                  "
                >
                  {DISCLAIMER_TEXT}
                </p>
              </div>
            </div>
          )}

          {helpSection === 'faq' && (
            <div>
              <button
                type="button"
                onClick={() =>
                  setHelpSection('menu')
                }
                className="
                  mb-5
                  text-sm
                  text-gray-500
                  dark:text-gray-400
                  hover:text-gray-900
                  dark:hover:text-white
                "
              >
                ← Back
              </button>

              <h3 className="text-lg font-bold">
                FAQ
              </h3>

              <div className="mt-4 space-y-4">

                <div>
                  <p className="text-sm font-semibold">
                    How do I subscribe?
                  </p>

                  <p
                    className="
                      mt-1
                      text-sm
                      leading-5
                      text-gray-500
                  dark:text-gray-400
                    "
                  >
                    Open Store, select a briefing,
                    and continue to the secure
                    checkout website.
                  </p>
                </div>

                <div>
                  <p className="text-sm font-semibold">
                    Where can I see my payments?
                  </p>

                  <p
                    className="
                      mt-1
                      text-sm
                      leading-5
                      text-gray-500
                  dark:text-gray-400
                    "
                  >
                    Your completed transactions
                    appear under Transaction History.
                  </p>
                </div>

                <div>
                  <p className="text-sm font-semibold">
                    How is membership activated?
                  </p>

                  <p
                    className="
                      mt-1
                      text-sm
                      leading-5
                      text-gray-500
                  dark:text-gray-400
                    "
                  >
                    Membership activation is performed
                    after the payment provider confirms
                    the payment.
                  </p>
                </div>

              </div>
            </div>
          )}

          {helpSection === 'tickets' && (
            <div>
              <button
                type="button"
                onClick={() =>
                  setHelpSection('menu')
                }
                className="
                  mb-5
                  text-sm
                  text-gray-500
                  dark:text-gray-400
                  hover:text-gray-900
                  dark:hover:text-white
                "
              >
                ← Back
              </button>

              <div
                className="
                  rounded-2xl
                  border
                  border-gray-200
                  bg-gray-50
                  p-5
                  dark:border-gray-800
                  dark:bg-gray-800/50
                "
              >
                <MessageSquare
                  size={24}
                  className="text-gray-500 dark:text-gray-400"
                />

                <h3
                  className="
                    mt-4
                    text-lg
                    font-bold
                  "
                >
                  Support Tickets
                </h3>

                <p
                  className="
                    mt-2
                    text-sm
                    leading-5
                    text-gray-500
                  dark:text-gray-400
                  "
                >
                  Contact support for account,
                  payment, membership, or technical
                  issues.
                </p>

                <button
                  type="button"
                  onClick={() => {
                    window.location.href =
                      'mailto:nidhesh.insights@gmail.com';
                  }}
                  className="
                    mt-5
                    flex
                    h-11
                    w-full
                    items-center
                    justify-center
                    gap-2
                    rounded-xl
                    bg-[#f9fafb]
                    text-sm
                    font-bold
                    text-[#111827]
                    hover:bg-[#e5e7eb]
                  "
                >
                  <Mail size={17} />

                  Contact Support
                </button>
              </div>
            </div>
          )}
        </ModalShell>
      )}

      {/* =====================================================
          ABOUT US
          ===================================================== */}

      {modal === 'about' && (
        <ModalShell
          title="About Us"
          onClose={closeModal}
        >
          <div className="space-y-5">

            <div>
              <h3 className="text-xl font-bold">
                InnoMarket Briefs
              </h3>

              <p
                className="
                  mt-2
                  text-sm
                  leading-6
                  text-gray-500
                  dark:text-gray-400
                "
              >
                Advancing financial intelligence
                through data, technology, and
                expertise.
              </p>
            </div>

            <div
              className="
                rounded-2xl
                border
                border-gray-200
                bg-gray-50
                p-4
                dark:border-gray-800
                dark:bg-gray-800/50
              "
            >
              <p className="text-sm font-semibold">
                Disclaimer
              </p>

              <p
                className="
                  mt-1
                  text-sm
                  leading-6
                  text-gray-500
                  dark:text-gray-400
                "
              >
                {DISCLAIMER_TEXT}
              </p>
            </div>

            <button
              type="button"
              onClick={closeModal}
              className="
                h-12
                w-full
                rounded-2xl
                bg-[#f9fafb]
                text-sm
                font-bold
                text-[#111827]
                hover:bg-[#e5e7eb]
              "
            >
              Close
            </button>

          </div>
        </ModalShell>
      )}

    </div>
  );
}