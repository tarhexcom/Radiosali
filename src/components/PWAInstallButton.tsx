import React, { useState } from 'react';
import { Download, Share, Smartphone, X } from 'lucide-react';
import { usePWAInstall } from '../hooks/usePWAInstall';

interface PWAInstallButtonProps {
  variant?: 'compact' | 'full';
}

export const PWAInstallButton: React.FC<PWAInstallButtonProps> = ({ variant = 'compact' }) => {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showGuide, setShowGuide] = useState(false);

  if (isInstalled) {
    return null;
  }

  const handleClick = async () => {
    if (isInstallable) {
      await install();
    } else {
      setShowGuide(true);
    }
  };

  return (
    <>
      <button
        type="button"
        onClick={handleClick}
        className={
          variant === 'full'
            ? 'w-full min-h-[44px] flex items-center justify-center gap-2 rounded-full bg-[#39C9AD] px-5 py-2.5 text-sm font-bold text-white hover:bg-[#54D5BD] active:scale-[0.98] transition-all whitespace-nowrap shrink-0 cursor-pointer shadow-sm shadow-[#39C9AD]/25'
            : 'min-h-[38px] flex items-center gap-1.5 rounded-full bg-[#39C9AD] px-3.5 py-1.5 text-xs font-bold text-white hover:bg-[#54D5BD] active:scale-[0.98] transition-all whitespace-nowrap shrink-0 cursor-pointer shadow-sm shadow-[#39C9AD]/25'
        }
      >
        <Download className="w-4 h-4 shrink-0" />
        <span>نصب اپلیکیشن</span>
      </button>

      {showGuide && (
        <div
          className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/50 backdrop-blur-sm p-4"
          onClick={() => setShowGuide(false)}
        >
          <div
            className="w-full max-w-md rounded-3xl bg-white dark:bg-[#141820] border border-[#EEEEF2] dark:border-zinc-800 p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-4 mb-4">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/18 text-[#39C9AD] flex items-center justify-center shrink-0">
                  <Smartphone className="w-5 h-5" />
                </div>
                <h3 className="text-base font-extrabold text-[#22242B] dark:text-zinc-100">
                  نصب اپلیکیشن radiosali
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setShowGuide(false)}
                aria-label="بستن"
                className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-full text-[#9297A3] hover:bg-[#F7F8FA] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {isIOS ? (
              <ol className="space-y-3 text-sm text-[#22242B] dark:text-zinc-300 leading-relaxed">
                <li className="flex items-start gap-2.5">
                  <span className="font-mono-num text-[#39C9AD] font-bold">1.</span>
                  <span>
                    در مرورگر Safari دکمه اشتراک‌گذاری (<Share className="inline w-4 h-4 mx-0.5 text-[#39C9AD]" />) را در نوار پایین لمس کنید.
                  </span>
                </li>
                <li className="flex items-start gap-2.5">
                  <span className="font-mono-num text-[#39C9AD] font-bold">2.</span>
                  <span>
                    گزینه <strong>Add to Home Screen</strong> (افزودن به صفحه اصلی) را انتخاب کنید.
                  </span>
                </li>
                <li className="flex items-start gap-2.5">
                  <span className="font-mono-num text-[#39C9AD] font-bold">3.</span>
                  <span>
                    دکمه <strong>Add</strong> را بزنید تا آیکون radiosali روی گوشی شما نصب شود.
                  </span>
                </li>
              </ol>
            ) : (
              <ol className="space-y-3 text-sm text-[#22242B] dark:text-zinc-300 leading-relaxed">
                <li className="flex items-start gap-2.5">
                  <span className="font-mono-num text-[#39C9AD] font-bold">1.</span>
                  <span>
                    منوی مرورگر (سه نقطه در گوشه بالا یا نوار آدرس) را باز کنید.
                  </span>
                </li>
                <li className="flex items-start gap-2.5">
                  <span className="font-mono-num text-[#39C9AD] font-bold">2.</span>
                  <span>
                    گزینه <strong>Install app</strong> یا <strong>نصب برنامه / افزودن به صفحه اصلی</strong> را بزنید.
                  </span>
                </li>
                <li className="flex items-start gap-2.5">
                  <span className="font-mono-num text-[#39C9AD] font-bold">3.</span>
                  <span>
                    پس از نصب، radiosali با ظاهر تمام‌صفحه و کنترل قفل صفحه اجرا می‌شود.
                  </span>
                </li>
              </ol>
            )}

            <button
              type="button"
              onClick={() => setShowGuide(false)}
              className="mt-6 w-full min-h-[44px] rounded-full bg-[#39C9AD] text-white text-sm font-bold hover:bg-[#54D5BD] transition-colors cursor-pointer"
            >
              متوجه شدم
            </button>
          </div>
        </div>
      )}
    </>
  );
};
