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
    const timer = window.setTimeout(() => setMounted(false), 520);
    return () => window.clearTimeout(timer);
  }, [visible]);

  if (!mounted) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      aria-label={isFa ? 'در حال بارگذاری radiosali' : 'Loading radiosali'}
      className={`fixed inset-0 z-[120] flex flex-col items-center justify-center overflow-hidden bg-[#F7F8FA] dark:bg-[#0B0D11] transition-all duration-500 ease-out ${
        visible
          ? 'opacity-100 scale-100 pointer-events-auto'
          : 'opacity-0 scale-[1.03] pointer-events-none'
      }`}
    >
      {/* Ambient layered mint & purple background glow */}
      <div
        className="pointer-events-none absolute w-[420px] h-[420px] rounded-full blur-3xl rs-splash-glow"
        style={{
          background:
            'radial-gradient(circle, rgba(57,201,173,0.28) 0%, rgba(129,113,217,0.18) 45%, transparent 72%)',
        }}
      />

      <div className="relative flex flex-col items-center gap-7 px-6 text-center">
        {/* Logo emblem with dual expanding ripple rings */}
        <div className="relative flex items-center justify-center w-36 h-36 sm:w-40 sm:h-40">
          <span
            aria-hidden="true"
            className="absolute inset-0 rounded-full border-2 border-[#39C9AD]/45 rs-splash-ripple"
          />
          <span
            aria-hidden="true"
            className="absolute inset-0 rounded-full border-2 border-[#8171D9]/40 rs-splash-ripple-delay"
          />
          <div className="relative z-10 w-28 h-28 sm:w-32 sm:h-32 rounded-[32px] bg-white/95 dark:bg-[#13161D]/95 border border-[#EEEEF2] dark:border-white/10 shadow-[0_18px_50px_rgba(34,36,43,0.10)] dark:shadow-[0_18px_55px_rgba(0,0,0,0.45)] flex items-center justify-center p-5 backdrop-blur-md">
            <img
              src="/radiosali-logo.png"
              alt="radiosali"
              className="w-full h-full object-contain rs-splash-logo drop-shadow-[0_6px_18px_rgba(57,201,173,0.28)]"
            />
          </div>
        </div>

        {/* Brand wordmark & subtitle */}
        <div className="space-y-2">
          <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight text-[#22242B] dark:text-zinc-50">
            radiosali
          </h1>
          <p className="text-xs sm:text-sm font-medium text-[#9297A3] dark:text-zinc-400">
            {isFa
              ? 'در حال آماده‌سازی دنیای شنیداری شما...'
              : 'Preparing your listening experience...'}
          </p>
        </div>

        {/* Sleek indeterminate loading bar */}
        <div className="w-44 h-1.5 rounded-full bg-[#EEEEF2] dark:bg-zinc-800 overflow-hidden">
          <div className="h-full w-2/5 rounded-full bg-gradient-to-r from-[#39C9AD] via-[#54D5BD] to-[#8171D9] rs-splash-bar" />
        </div>
      </div>
    </div>
  );
};
