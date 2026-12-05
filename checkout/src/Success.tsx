import { buildAppReturnUrl } from './checkoutParams';
import Disclaimer from './Disclaimer';

export default function Success() {
  const params = new URLSearchParams(window.location.search);
  const category = params.get('category');
  const appUrl = buildAppReturnUrl(params);

  const membershipLabel =
    category === 'NIFTY50'
      ? 'NIFTY-50'
      : category === 'NASDAQ100'
        ? 'NASDAQ-100'
        : 'Membership';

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
          <p
            className="
              text-xs
              font-semibold
              uppercase
              tracking-[0.2em]
              text-white/40
            "
          >
            Payment complete
          </p>

          <h1
            className="
              mt-3
              text-3xl
              font-extrabold
            "
          >
            Thank you
          </h1>

          <p
            className="
              mt-3
              text-sm
              leading-6
              text-white/50
            "
          >
            Your {membershipLabel} payment
            was submitted successfully.
            Your membership is active for
            one month and does not renew
            automatically.
          </p>

          {appUrl ? (
            <a
              href={appUrl.toString()}
              className="
                mt-7
                flex
                h-13
                w-full
                items-center
                justify-center
                rounded-2xl
                bg-white
                px-5
                text-sm
                font-bold
                text-black
                no-underline
              "
            >
              Return to app
            </a>
          ) : (
            <p className="mt-7 text-sm text-white/70" role="alert">
              The app return URL is not configured correctly.
              Open the app directly to check your membership.
            </p>
          )}

          <p
            className="
              mt-5
              text-center
              text-xs
              leading-5
              text-white/30
            "
          >
            If your membership does not appear
            within a few minutes, check your
            transaction history in the app or
            contact support.
          </p>
        </div>

        <Disclaimer />
      </div>
    </main>
  );
}
