import React, { useState } from 'react';
import { Clock, ExternalLink, Heart, Moon, Sun, Trash2 } from 'lucide-react';
import { PWAInstallButton } from '../components/PWAInstallButton';
import { TrackRow } from '../components/TrackRow';
import { usePlayer } from '../context/PlayerContext';
import type { DetailView } from '../types/radio';
import { formatDuration, formatPersianCount } from '../utils/lyrics';

interface LibraryViewProps {
  theme: 'dark' | 'light';
  onToggleTheme: () => void;
  onOpenDetail: (detail: DetailView) => void;
}

const SLEEP_OPTIONS = [
  { label: 'خاموش', value: null },
  { label: '۱۵ دقیقه', value: 15 },
  { label: '۳۰ دقیقه', value: 30 },
  { label: '۴۵ دقیقه', value: 45 },
  { label: '۶۰ دقیقه', value: 60 },
];

export const LibraryView: React.FC<LibraryViewProps> = ({
  theme,
  onToggleTheme,
  onOpenDetail,
}) => {
  const { likedItems, recentItems, sleepSecondsLeft, setSleepTimer, clearRecent } = usePlayer();
  const [subTab, setSubTab] = useState<'liked' | 'recent'>('liked');

  return (
    <div className="space-y-8">
      <header className="space-y-1.5">
        <h1 className="text-2xl sm:text-3xl font-extrabold text-zinc-900 dark:text-zinc-50">
          کتابخانه و تنظیمات
        </h1>
        <p className="text-sm text-zinc-500 dark:text-zinc-400">
          علاقه‌مندی‌ها، تاریخچه پخش و تنظیمات اپلیکیشن رادیو صالح‌بازار.
        </p>
      </header>

      {/* Settings & App Controls Row */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        {/* Theme Setting */}
        <div className="rounded-2xl p-5 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 flex flex-col justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-sm font-bold text-zinc-900 dark:text-zinc-100">نمای ظاهری</h2>
            <p className="text-xs text-zinc-500 dark:text-zinc-400">
              جابه‌جایی میان تم تاریک استودیویی و تم روشن.
            </p>
          </div>
          <button
            type="button"
            onClick={onToggleTheme}
            className="min-h-[44px] w-full flex items-center justify-center gap-2 rounded-xl bg-zinc-100 dark:bg-zinc-800 text-xs font-semibold text-zinc-900 dark:text-zinc-100 hover:bg-zinc-200 dark:hover:bg-zinc-700 transition-colors cursor-pointer"
          >
            {theme === 'dark' ? (
              <>
                <Sun className="w-4 h-4 text-amber-500" />
                <span>تغییر به حالت روشن</span>
              </>
            ) : (
              <>
                <Moon className="w-4 h-4 text-amber-500" />
                <span>تغییر به حالت تاریک</span>
              </>
            )}
          </button>
        </div>

        {/* Sleep Timer */}
        <div className="rounded-2xl p-5 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 flex flex-col justify-between gap-4">
          <div className="flex items-center justify-between">
            <div className="space-y-1">
              <h2 className="text-sm font-bold text-zinc-900 dark:text-zinc-100">تایمر خواب</h2>
              <p className="text-xs text-zinc-500 dark:text-zinc-400">
                توقف خودکار پخش پس از زمان انتخابی.
              </p>
            </div>
            {sleepSecondsLeft !== null && (
              <span className="text-xs font-mono-num font-bold text-amber-500">
                {formatDuration(sleepSecondsLeft)}
              </span>
            )}
          </div>
          <div className="grid grid-cols-5 gap-1">
            {SLEEP_OPTIONS.map((opt) => (
              <button
                key={opt.label}
                type="button"
                onClick={() => setSleepTimer(opt.value)}
                className="min-h-[38px] rounded-lg text-[11px] font-semibold bg-zinc-100 dark:bg-zinc-800 text-zinc-800 dark:text-zinc-200 hover:bg-amber-500 hover:text-zinc-950 transition-colors cursor-pointer whitespace-nowrap"
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>

        {/* PWA Install & Source */}
        <div className="rounded-2xl p-5 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 flex flex-col justify-between gap-4">
          <div className="space-y-1">
            <h2 className="text-sm font-bold text-zinc-900 dark:text-zinc-100">
              نصب روی گوشی و دسکتاپ
            </h2>
            <p className="text-xs text-zinc-500 dark:text-zinc-400">
              دسترسی سریع از صفحه اصلی بدون نیاز به مرورگر.
            </p>
          </div>
          <div className="flex flex-col gap-2">
            <PWAInstallButton variant="full" />
            <a
              href="https://radio.salehbazar.com/public"
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center justify-center gap-1.5 text-xs text-zinc-500 dark:text-zinc-400 hover:text-amber-500 transition-colors py-1"
            >
              <span>radio.salehbazar.com</span>
              <ExternalLink className="w-3.5 h-3.5" />
            </a>
          </div>
        </div>
      </div>

      {/* Liked / Recent Segmented List */}
      <section className="space-y-4">
        <div className="flex items-center justify-between gap-4 flex-wrap">
          <div className="inline-flex items-center gap-1 p-1 rounded-xl bg-zinc-200/80 dark:bg-[#141820]">
            <button
              type="button"
              onClick={() => setSubTab('liked')}
              className={`min-h-[40px] px-4 py-1.5 rounded-lg text-xs font-bold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                subTab === 'liked'
                  ? 'bg-white dark:bg-[#1E2430] text-zinc-900 dark:text-zinc-100 shadow-xs'
                  : 'text-zinc-600 dark:text-zinc-400'
              }`}
            >
              <Heart className="w-4 h-4" />
              <span>علاقه‌مندی‌ها ({formatPersianCount(likedItems.length)})</span>
            </button>
            <button
              type="button"
              onClick={() => setSubTab('recent')}
              className={`min-h-[40px] px-4 py-1.5 rounded-lg text-xs font-bold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                subTab === 'recent'
                  ? 'bg-white dark:bg-[#1E2430] text-zinc-900 dark:text-zinc-100 shadow-xs'
                  : 'text-zinc-600 dark:text-zinc-400'
              }`}
            >
              <Clock className="w-4 h-4" />
              <span>پخش‌های اخیر ({formatPersianCount(recentItems.length)})</span>
            </button>
          </div>

          {subTab === 'recent' && recentItems.length > 0 && (
            <button
              type="button"
              onClick={clearRecent}
              className="min-h-[40px] px-3 rounded-xl text-xs font-semibold text-zinc-500 hover:text-red-500 flex items-center gap-1.5 transition-colors cursor-pointer"
            >
              <Trash2 className="w-3.5 h-3.5" />
              <span>پاک‌سازی تاریخچه</span>
            </button>
          )}
        </div>

        {subTab === 'liked' ? (
          likedItems.length === 0 ? (
            <div className="rounded-2xl bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 p-12 text-center space-y-2">
              <Heart className="w-8 h-8 mx-auto text-zinc-400" />
              <p className="text-sm font-bold text-zinc-800 dark:text-zinc-200">
                هنوز قطعه‌ای را به علاقه‌مندی‌ها اضافه نکرده‌اید.
              </p>
              <p className="text-xs text-zinc-500 dark:text-zinc-400">
                با لمس آیکون قلب کنار هر آهنگ، کانال زنده یا اپیزود، آن را اینجا ذخیره کنید.
              </p>
            </div>
          ) : (
            <div className="space-y-1">
              {likedItems.map((item, idx) => (
                <TrackRow
                  key={item.uid}
                  item={item}
                  index={idx}
                  queue={likedItems}
                  onArtistClick={(slug, name) =>
                    onOpenDetail({ type: 'artist', slug, title: name })
                  }
                />
              ))}
            </div>
          )
        ) : recentItems.length === 0 ? (
          <div className="rounded-2xl bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 p-12 text-center space-y-2">
            <Clock className="w-8 h-8 mx-auto text-zinc-400" />
            <p className="text-sm font-bold text-zinc-800 dark:text-zinc-200">
              تاریخچه پخش شما خالی است.
            </p>
            <p className="text-xs text-zinc-500 dark:text-zinc-400">
              آهنگ‌ها و کانال‌هایی که گوش می‌دهید به‌صورت خودکار اینجا ثبت می‌شوند.
            </p>
          </div>
        ) : (
          <div className="space-y-1">
            {recentItems.map((item, idx) => (
              <TrackRow
                key={`${item.uid}-${idx}`}
                item={item}
                index={idx}
                queue={recentItems}
                onArtistClick={(slug, name) =>
                  onOpenDetail({ type: 'artist', slug, title: name })
                }
              />
            ))}
          </div>
        )}
      </section>
    </div>
  );
};
