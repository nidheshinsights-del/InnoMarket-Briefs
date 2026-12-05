const DISCLAIMER_TEXT =
  'All content published on this website is provided solely for educational and informational purposes. It consists of news and factual reporting only. Nothing herein constitutes investment advice, a recommendation, or speculative opinion.';

export default function Disclaimer() {
  return (
    <p
      className="
        mt-6
        text-center
        text-xs
        leading-5
        text-white/30
      "
    >
      <span className="font-semibold text-white/40">
        Disclaimer:{' '}
      </span>

      {DISCLAIMER_TEXT}
    </p>
  );
}
