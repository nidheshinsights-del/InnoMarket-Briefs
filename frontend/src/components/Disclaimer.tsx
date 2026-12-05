export const DISCLAIMER_TEXT =
  'All content published on this website is provided solely for educational and informational purposes. It consists of news and factual reporting only. Nothing herein constitutes investment advice, a recommendation, or speculative opinion.';

export default function Disclaimer() {
  return (
    <footer
      className="
        border-t
        border-gray-200
        px-4
        py-6
      "
    >
      <p
        className="
          text-center
          text-[11px]
          leading-5
          text-gray-500
        "
      >
        <span className="font-semibold">
          Disclaimer:{' '}
        </span>

        {DISCLAIMER_TEXT}
      </p>
    </footer>
  );
}
