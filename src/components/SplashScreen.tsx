import React, { useEffect, useState } from 'react';

interface SplashScreenProps {
  visible: boolean;
  isFa?: boolean;
}

export const SplashScreen: React.FC<SplashScreenProps> = ({ visible, isFa = true }) => {
  const [mounted, setMounted] = useState(visible);

  useEffect(() => {
    if (visible) {
      setMounted(true);
      return;
    }
    const timer = window.setTimeout(() => setMounted(false), 550);
    return () => window.clearTimeout(timer);
  }, [visible]);

  if (!mounted) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      aria-label={isFa ? 'در حال بارگذاری' : 'Loading'}
      className={`fixed inset-0 z-[120] flex items-center justify-center overflow-hidden bg-[#FFFFFF] dark:bg-[#0B0D11] transition-opacity duration-500 ease-out ${
        visible ? 'opacity-100 pointer-events-auto' : 'opacity-0 pointer-events-none'
      }`}
    >
      {/* Subtle, slow-breathing concentric radial halos */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute w-[360px] h-[360px] sm:w-[440px] sm:h-[440px] rounded-full blur-3xl rs-splash-halo-outer"
        style={{
          background:
            'radial-gradient(circle, rgba(129,113,217,0.22) 0%, rgba(57,201,173,0.10) 48%, transparent 74%)',
        }}
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute w-[220px] h-[220px] sm:w-[270px] sm:h-[270px] rounded-full blur-2xl rs-splash-halo-inner"
        style={{
          background:
            'radial-gradient(circle, rgba(57,201,173,0.30) 0%, rgba(129,113,217,0.14) 50%, transparent 76%)',
        }}
      />

      {/* Borderless transparent logo with slow gentle pulse, no text */}
      <img
        src="/radiosali-logo.png"
        alt=""
        className="relative z-10 w-28 h-28 sm:w-32 sm:h-32 object-contain bg-transparent border-0 rs-splash-logo select-none"
      />
    </div>
  );
};
