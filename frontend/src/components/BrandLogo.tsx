interface BrandLogoProps {
  width?: string;
  className?: string;
}

export default function BrandLogo({
  width = '190px',
  className = '',
}: BrandLogoProps) {
  return (
    <img
      src="/assets/innomarket-briefs-logo-tight.png"
      alt="InnoMarket Briefs"
      draggable={false}
      style={{
        width,
        height: 'auto',
      }}
      className={className}
    />
  );
}