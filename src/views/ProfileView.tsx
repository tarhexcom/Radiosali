import React, { useMemo, useRef, useState } from 'react';
import {
  Download,
  ExternalLink,
  Globe,
  HardDrive,
  Moon,
  Radio,
  ShieldCheck,
  Sliders,
  Sun,
  Trash2,
  Upload,
  User,
} from 'lucide-react';
import { PWAInstallButton } from '../components/PWAInstallButton';
import { usePlayer } from '../context/PlayerContext';
import { formatBytes } from '../services/offlineCache';
import type { AppLanguage } from '../types/radio';
import {
  createLibraryBackupPayload,
  downloadLibraryBackupFile,
  parseLibraryBackupJson,
} from '../utils/libraryBackup';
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
    recentItems,
    resumeItems,
    userPlaylists,
    downloads,
    sleepSecondsLeft,
    sleepAtEndOfTrack,
    setSleepTimer,
    setSleepAtEndOfTrack,
    clearAllDownloads,
    importLibraryData,
  } = usePlayer();

  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [backupMessage, setBackupMessage] = useState<{ kind: 'ok' | 'err'; text: string } | null>(null);
  const [confirmClearCache, setConfirmClearCache] = useState(false);

  const isFa = language === 'fa';

  const handleExportBackup = () => {
    try {
      const payload = createLibraryBackupPayload({
        likedItems,
        userPlaylists,
        recentItems,
        resumeItems,
      });
      downloadLibraryBackupFile(payload);
      setBackupMessage({
        kind: 'ok',
        text: isFa ? 'فایل پشتیبان کتابخانه ذخیره شد.' : 'Library backup downloaded.',
      });
    } catch {
      setBackupMessage({
        kind: 'err',
        text: isFa ? 'خطا در ساخت فایل پشتیبان.' : 'Failed to create backup.',
      });
    }
  };

  const handleImportFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = parseLibraryBackupJson(text);
      const summary = importLibraryData(parsed);
      setBackupMessage({
        kind: 'ok',
        text: isFa
          ? `بازیابی انجام شد: ${formatPersianCount(summary.likedAdded)} علاقه‌مندی و ${formatPersianCount(summary.playlistsAdded)} پلی‌لیست جدید اضافه شد.`
          : `Imported ${summary.likedAdded} favorites and ${summary.playlistsAdded} playlists.`,
      });
    } catch (err) {
      setBackupMessage({
        kind: 'err',
        text:
          err instanceof Error
            ? err.message
            : isFa
            ? 'فایل پشتیبان نامعتبر است.'
            : 'Invalid backup file.',
      });
    }
  };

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
            {sleepAtEndOfTrack ? (
              <span className="text-xs font-bold text-[#8171D9] shrink-0">
                {isFa ? 'پایان قطعه' : 'End'}
              </span>
            ) : sleepSecondsLeft !== null ? (
              <span className="text-xs font-mono-num font-bold text-[#39C9AD] shrink-0">
                {formatDuration(sleepSecondsLeft)}
              </span>
            ) : null}
          </div>

          <div className="space-y-2">
            <div className="grid grid-cols-5 gap-1.5">
              {SLEEP_OPTIONS.map((opt) => (
                <button
                  key={opt.labelEn}
                  type="button"
                  onClick={() => setSleepTimer(opt.value)}
                  className={`min-h-[40px] rounded-full text-[11px] font-bold transition-colors cursor-pointer whitespace-nowrap ${
                    opt.value === null && sleepSecondsLeft === null && !sleepAtEndOfTrack
                      ? 'bg-[#39C9AD] text-white'
                      : 'bg-[#F7F8FA] dark:bg-zinc-800 text-[#22242B] dark:text-zinc-200 hover:bg-[#39C9AD] hover:text-white'
                  }`}
                >
                  {isFa ? opt.labelFa : opt.labelEn}
                </button>
              ))}
            </div>
            <button
              type="button"
              onClick={() => setSleepAtEndOfTrack(!sleepAtEndOfTrack)}
              className={`min-h-[38px] w-full rounded-full text-xs font-bold transition-colors cursor-pointer ${
                sleepAtEndOfTrack
                  ? 'bg-[#8171D9] text-white'
                  : 'bg-[#F0EDFC] dark:bg-[#8171D9]/18 text-[#8171D9] hover:bg-[#8171D9] hover:text-white'
              }`}
            >
              {isFa ? 'توقف پس از پایان این قطعه' : 'Stop after current track'}
            </button>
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
            onClick={() => {
              if (confirmClearCache) {
                void clearAllDownloads();
                setConfirmClearCache(false);
              } else {
                setConfirmClearCache(true);
              }
            }}
            className={`min-h-[44px] w-full rounded-full disabled:opacity-45 text-xs font-bold flex items-center justify-center gap-2 transition-colors cursor-pointer ${
              confirmClearCache
                ? 'bg-red-500 text-white hover:bg-red-600'
                : 'bg-[#F7F8FA] dark:bg-zinc-800 hover:text-red-500 text-[#22242B] dark:text-zinc-200'
            }`}
          >
            <Trash2 className="w-4 h-4" />
            <span>
              {confirmClearCache
                ? isFa
                  ? 'تأیید پاک‌سازی همه فایل‌ها'
                  : 'Confirm Clear All'
                : isFa
                ? 'پاک‌سازی حافظه آفلاین'
                : 'Clear Offline Cache'}
            </span>
          </button>
        </div>

        {/* Library Backup & Restore (Cross-platform JSON) */}
        <div className="md:col-span-2 rounded-3xl rs-card p-5 space-y-4">
          <div className="flex items-start gap-3">
            <span className="w-10 h-10 rounded-2xl bg-[#E5F8F3] dark:bg-[#39C9AD]/18 text-[#39C9AD] flex items-center justify-center shrink-0">
              <Download className="w-5 h-5" />
            </span>
            <div>
              <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'پشتیبان‌گیری و بازیابی کتابخانه' : 'Library Backup & Restore'}
              </h2>
              <p className="text-xs text-[#9297A3] mt-0.5 leading-relaxed">
                {isFa
                  ? 'علاقه‌مندی‌ها، پلی‌لیست‌های شخصی و نقطه توقف پادکست‌ها را به‌صورت فایل JSON ذخیره کنید و بین وب و اندروید منتقل نمایید.'
                  : 'Export or import your favorites, personal playlists, and podcast progress as JSON across Web and Android.'}
              </p>
            </div>
          </div>

          <input
            ref={fileInputRef}
            type="file"
            accept="application/json,.json"
            onChange={handleImportFile}
            className="hidden"
          />

          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={handleExportBackup}
              className="min-h-[42px] px-5 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] text-white text-xs font-bold inline-flex items-center gap-2 transition-colors cursor-pointer"
            >
              <Download className="w-4 h-4" />
              <span>{isFa ? 'دانلود فایل پشتیبان' : 'Export Backup'}</span>
            </button>

            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="min-h-[42px] px-5 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#F0EDFC] dark:hover:bg-[#8171D9]/20 text-[#22242B] dark:text-zinc-100 text-xs font-bold inline-flex items-center gap-2 transition-colors cursor-pointer"
            >
              <Upload className="w-4 h-4 text-[#8171D9]" />
              <span>{isFa ? 'بازیابی از فایل پشتیبان' : 'Import Backup'}</span>
            </button>
          </div>

          {backupMessage && (
            <p
              className={`text-xs font-bold ${
                backupMessage.kind === 'ok'
                  ? 'text-[#28A88F] dark:text-[#54D5BD]'
                  : 'text-red-500'
              }`}
            >
              {backupMessage.text}
            </p>
          )}
        </div>
      </div>

      {/* Ad-Free Subscription Notice (Cafe Bazaar Android) */}
      <section className="rounded-3xl rs-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <span className="w-10 h-10 rounded-2xl bg-[#F0EDFC] dark:bg-[#8171D9]/20 text-[#8171D9] flex items-center justify-center shrink-0">
            <ShieldCheck className="w-5 h-5" />
          </span>
          <div>
            <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
              {isFa ? 'اشتراک بدون آگهی (کافه بازار)' : 'Ad-Free Subscription (Cafe Bazaar)'}
            </h2>
            <p className="text-xs text-[#9297A3] mt-0.5 leading-relaxed">
              {isFa
                ? 'خرید و تأیید اشتراک بدون تبلیغات از طریق پرداخت درون‌برنامه‌ای کافه بازار در نسخه اندروید رادیوسالی انجام می‌شود. پس از فعال‌سازی، تمامی آگهی‌های صوتی و بنرهای تبلیغاتی حذف خواهند شد.'
                : 'Ad-free subscriptions are purchased and verified via Cafe Bazaar inside the Radiosali Android app to remove all audio ads and banner slots.'}
            </p>
          </div>
        </div>
      </section>

      {/* About Radiosali */}
      <section className="rounded-3xl rs-card p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <img
            src="/radiosali-logo.png"
            alt="radiosali"
            className="w-11 h-11 rounded-2xl object-contain bg-[#F7F8FA] dark:bg-zinc-800/80 p-1.5 shrink-0"
          />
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
