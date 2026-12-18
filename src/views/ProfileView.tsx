import React, { useMemo } from 'react';
import {
  ExternalLink,
  Globe,
  HardDrive,
  Info,
  Moon,
  Radio,
  Sliders,
  Sun,
  Trash2,
  User,
} from 'lucide-react';
import { PWAInstallButton } from '../components/PWAInstallButton';
import { usePlayer } from '../context/PlayerContext';
import { formatBytes } from '../services/offlineCache';
import type { AppLanguage } from '../types/radio';
import { formatDuration, formatPersianCount } from '../utils/lyrics';

interface ProfileViewProps {
  theme: 'dark' | 'light';
  onToggleTheme: () => void;
  language: AppLanguage;
  onToggleLanguage: () => void;
}

const SLEEP_OPTIONS = [
  { labelFa: 'خاموش', labelEn: 'Off', value: null },
  { labelFa: '۱۵ دقیقه', labelEn: '15m', value: 15 },
  { labelFa: '۳۰ دقیقه', labelEn: '30m', value: 30 },
  { labelFa: '۴۵ دقیقه', labelEn: '45m', value: 45 },
  { labelFa: '۶۰ دقیقه', labelEn: '60m', value: 60 },
];

export const ProfileView: React.FC<ProfileViewProps> = ({
  theme,
  onToggleTheme,
  language,
  onToggleLanguage,
}) => {
  const {
    likedItems,
    userPlaylists,
    downloads,
    sleepSecondsLeft,
    setSleepTimer,
    clearAllDownloads,
  } = usePlayer();

  const isFa = language === 'fa';
  const completedCount = useMemo(
    () => downloads.filter((d) => d.status === 'completed').length,
    [downloads]
  );
  const totalBytes = useMemo(
    () =>
      downloads
        .filter((d) => d.status === 'completed')
        .reduce((sum, d) => sum + (d.bytes || 0), 0),
    [downloads]
  );

  return (
    <div className="space-y-6">
      {/* Profile Hero Card */}
      <section className="rounded-3xl rs-card p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-5">
        <div className="flex items-center gap-4">
          <span className="w-16 h-16 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/18 text-[#39C9AD] flex items-center justify-center shrink-0">
            <User className="w-8 h-8" />
          </span>
          <div className="space-y-1">
            <h1 className="text-xl sm:text-2xl font-extrabold text-[#22242B] dark:text-zinc-50">
              {isFa ? 'پروفایل و تنظیمات radiosali' : 'radiosali Profile & Settings'}
            </h1>
            <p className="text-xs sm:text-sm text-[#9297A3]">
              {isFa
                ? `${formatPersianCount(likedItems.length)} علاقه‌مندی · ${formatPersianCount(
                    userPlaylists.length
                  )} پلی‌لیست شخصی · ${formatPersianCount(completedCount)} فایل آفلاین`
                : `${likedItems.length} favorites · ${userPlaylists.length} personal playlists · ${completedCount} offline files`}
            </p>
          </div>
        </div>

        <div className="shrink-0">
          <PWAInstallButton variant="full" />
        </div>
      </section>

      {/* Settings Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {/* Appearance Theme */}
        <div className="rounded-3xl rs-card p-5 flex flex-col justify-between gap-4">
          <div className="flex items-start gap-3">
            <span className="w-10 h-10 rounded-2xl bg-[#E5F8F3] dark:bg-[#39C9AD]/18 text-[#39C9AD] flex items-center justify-center shrink-0">
              {theme === 'light' ? <Sun className="w-5 h-5" /> : <Moon className="w-5 h-5" />}
            </span>
            <div>
              <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'تم ظاهری اپلیکیشن' : 'Appearance Theme'}
              </h2>
              <p className="text-xs text-[#9297A3] mt-0.5">
                {isFa
                  ? 'حالت روشن پیش‌فرض (سفید و نعنایی) یا حالت تاریک.'
                  : 'Default clean light theme (White & Mint) or Dark Mode.'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onToggleTheme}
            className="min-h-[44px] w-full rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#E5F8F3] dark:hover:bg-[#39C9AD]/18 text-xs font-bold text-[#22242B] dark:text-zinc-100 flex items-center justify-center gap-2 transition-colors cursor-pointer"
          >
            {theme === 'dark' ? (
              <>
                <Sun className="w-4 h-4 text-[#39C9AD]" />
                <span>{isFa ? 'تغییر به تم روشن (پیش‌فرض)' : 'Switch to Light Mode'}</span>
              </>
            ) : (
              <>
                <Moon className="w-4 h-4 text-[#8171D9]" />
                <span>{isFa ? 'تغییر به تم تاریک' : 'Switch to Dark Mode'}</span>
              </>
            )}
          </button>
        </div>

        {/* Language Selector */}
        <div className="rounded-3xl rs-card p-5 flex flex-col justify-between gap-4">
          <div className="flex items-start gap-3">
            <span className="w-10 h-10 rounded-2xl bg-[#F0EDFC] dark:bg-[#8171D9]/20 text-[#8171D9] flex items-center justify-center shrink-0">
              <Globe className="w-5 h-5" />
            </span>
            <div>
              <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'زبان رابط کاربری' : 'Application Language'}
              </h2>
              <p className="text-xs text-[#9297A3] mt-0.5">
                {isFa
                  ? 'پشتیبانی از فارسی (راست‌به‌چپ) و انگلیسی.'
                  : 'Switch between Persian (RTL) and English (LTR).'}
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onToggleLanguage}
            className="min-h-[44px] w-full rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#F0EDFC] dark:hover:bg-[#8171D9]/20 text-xs font-bold text-[#22242B] dark:text-zinc-100 flex items-center justify-center gap-2 transition-colors cursor-pointer"
          >
            <span>{isFa ? 'تغییر به English (LTR)' : 'تغییر به فارسی (RTL)'}</span>
          </button>
        </div>

        {/* Sleep Timer */}
        <div className="rounded-3xl rs-card p-5 flex flex-col justify-between gap-4">
          <div className="flex items-start justify-between gap-3">
            <div className="flex items-start gap-3">
              <span className="w-10 h-10 rounded-2xl bg-[#E5F8F3] dark:bg-[#39C9AD]/18 text-[#39C9AD] flex items-center justify-center shrink-0">
                <Sliders className="w-5 h-5" />
              </span>
              <div>
                <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                  {isFa ? 'تایمر خواب و پخش' : 'Sleep Timer'}
                </h2>
                <p className="text-xs text-[#9297A3] mt-0.5">
                  {isFa
                    ? 'توقف خودکار پخش موسیقی یا رادیو پس از زمان انتخابی.'
                    : 'Automatically pause playback after selected duration.'}
                </p>
              </div>
            </div>
            {sleepSecondsLeft !== null && (
              <span className="text-xs font-mono-num font-bold text-[#39C9AD]">
                {formatDuration(sleepSecondsLeft)}
              </span>
            )}
          </div>

          <div className="grid grid-cols-5 gap-1.5">
            {SLEEP_OPTIONS.map((opt) => (
              <button
                key={opt.labelEn}
                type="button"
                onClick={() => setSleepTimer(opt.value)}
                className="min-h-[40px] rounded-full text-[11px] font-bold bg-[#F7F8FA] dark:bg-zinc-800 text-[#22242B] dark:text-zinc-200 hover:bg-[#39C9AD] hover:text-white transition-colors cursor-pointer whitespace-nowrap"
              >
                {isFa ? opt.labelFa : opt.labelEn}
              </button>
            ))}
          </div>
        </div>

        {/* Storage & Offline Management */}
        <div className="rounded-3xl rs-card p-5 flex flex-col justify-between gap-4">
          <div className="flex items-start gap-3">
            <span className="w-10 h-10 rounded-2xl bg-[#F0EDFC] dark:bg-[#8171D9]/20 text-[#8171D9] flex items-center justify-center shrink-0">
              <HardDrive className="w-5 h-5" />
            </span>
            <div>
              <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'حافظه دانلودها و کش آفلاین' : 'Offline Storage'}
              </h2>
              <p className="text-xs text-[#9297A3] mt-0.5">
                {isFa
                  ? `${formatPersianCount(completedCount)} قطعه ذخیره شده · ${formatBytes(totalBytes)}`
                  : `${completedCount} cached tracks · ${formatBytes(totalBytes)}`}
              </p>
            </div>
          </div>

          <button
            type="button"
            disabled={downloads.length === 0}
            onClick={clearAllDownloads}
            className="min-h-[44px] w-full rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:text-red-500 disabled:opacity-45 text-xs font-bold text-[#22242B] dark:text-zinc-200 flex items-center justify-center gap-2 transition-colors cursor-pointer"
          >
            <Trash2 className="w-4 h-4" />
            <span>{isFa ? 'پاک‌سازی حافظه آفلاین' : 'Clear Offline Cache'}</span>
          </button>
        </div>
      </div>

      {/* About Radiosali */}
      <section className="rounded-3xl rs-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <span className="w-10 h-10 rounded-2xl bg-[#E5F8F3] dark:bg-[#39C9AD]/18 text-[#39C9AD] flex items-center justify-center shrink-0">
            <Info className="w-5 h-5" />
          </span>
          <div>
            <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
              {isFa ? 'درباره radiosali' : 'About radiosali'}
            </h2>
            <p className="text-xs text-[#9297A3] mt-0.5 leading-relaxed">
              {isFa
                ? 'پلتفرم پخش زنده رادیو آنلاین، آرشیو موسیقی، آلبوم‌ها، پادکست و کتاب صوتی متصل به radio.salehbazar.com.'
                : 'Live online radio, music catalog, playlists, podcasts, and audiobooks connected to radio.salehbazar.com.'}
            </p>
          </div>
        </div>

        <a
          href="https://radio.salehbazar.com/public"
          target="_blank"
          rel="noopener noreferrer"
          className="min-h-[42px] px-4 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#28A88F] dark:text-[#54D5BD] text-xs font-bold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0"
        >
          <Radio className="w-4 h-4" />
          <span>radio.salehbazar.com</span>
          <ExternalLink className="w-3.5 h-3.5" />
        </a>
      </section>
    </div>
  );
};
