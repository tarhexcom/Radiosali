import React, { useMemo, useRef, useState } from 'react';
import {
  Check,
  CheckCircle2,
  Download,
  ExternalLink,
  Globe,
  HardDrive,
  Loader2,
  LogOut,
  Mail,
  Moon,
  Pencil,
  Radio,
  ShieldCheck,
  Sliders,
  Sun,
  Trash2,
  Upload,
  User,
  X,
} from 'lucide-react';
import { PWAInstallButton } from '../components/PWAInstallButton';
import { useAuth } from '../context/AuthContext';
import { usePlayer } from '../context/PlayerContext';
import { formatBytes } from '../services/offlineCache';
import type { AppLanguage } from '../types/radio';
import {
  DISPLAY_NAME_MAX_LENGTH,
  isGmailAddress,
  isValidEmail,
  normalizeEmail,
} from '../utils/gmail';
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

  const {
    user,
    authReady,
    authConfig,
    signingIn,
    savingName,
    rememberedEmail,
    authError,
    authNotice,
    otpSent,
    otpEmail,
    otpCooldownSeconds,
    setRememberedEmail,
    clearAuthError,
    requestEmailOtp,
    verifyEmailOtp,
    resetOtpFlow,
    signInWithGoogle,
    updateDisplayName,
    signOutUser,
  } = useAuth();

  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [backupMessage, setBackupMessage] = useState<{ kind: 'ok' | 'err'; text: string } | null>(null);
  const [confirmClearCache, setConfirmClearCache] = useState(false);
  const [emailInput, setEmailInput] = useState(rememberedEmail);
  const [otpInput, setOtpInput] = useState('');
  const [avatarFailed, setAvatarFailed] = useState(false);
  const [editingName, setEditingName] = useState(false);
  const [nameDraft, setNameDraft] = useState('');

  const isFa = language === 'fa';
  const normalizedInput = normalizeEmail(emailInput);
  const inputIsValidEmail = isValidEmail(normalizedInput);
  const inputIsGmail = isGmailAddress(normalizedInput);

  const handleRequestOtp = async (e?: React.FormEvent) => {
    e?.preventDefault();
    setAvatarFailed(false);
    const ok = await requestEmailOtp(normalizedInput);
    if (ok) {
      setOtpInput('');
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setAvatarFailed(false);
    const ok = await verifyEmailOtp(otpInput);
    if (ok) {
      setOtpInput('');
    }
  };

  const handleGoogleLogin = async (hint?: string) => {
    setAvatarFailed(false);
    const chosenHint = (hint ?? normalizedInput).trim();
    if (chosenHint && isValidEmail(chosenHint)) {
      setRememberedEmail(chosenHint);
    }
    await signInWithGoogle(chosenHint || undefined);
  };

  const handleSaveName = async (e: React.FormEvent) => {
    e.preventDefault();
    const clean = nameDraft.trim();
    if (!clean) return;
    const ok = await updateDisplayName(clean);
    if (ok) setEditingName(false);
  };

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
      {/* Profile & Simple Google/Gmail Account Card */}
      <section className="rounded-3xl rs-card p-6 space-y-5">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-5">
          <div className="flex items-center gap-4 min-w-0">
            <span className="w-16 h-16 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/18 text-[#39C9AD] flex items-center justify-center shrink-0 overflow-hidden border border-[#39C9AD]/25">
              {user?.photoUrl && !avatarFailed ? (
                <img
                  src={user.photoUrl}
                  alt={user.displayName}
                  referrerPolicy="no-referrer"
                  onError={() => setAvatarFailed(true)}
                  className="w-full h-full object-cover"
                />
              ) : user ? (
                <span className="text-xl font-extrabold text-[#28A88F] dark:text-[#54D5BD]">
                  {user.displayName.charAt(0).toUpperCase()}
                </span>
              ) : (
                <User className="w-8 h-8" />
              )}
            </span>

            <div className="space-y-1 min-w-0">
              {user ? (
                editingName ? (
                  <form onSubmit={handleSaveName} className="flex items-center gap-2">
                    <input
                      type="text"
                      value={nameDraft}
                      maxLength={DISPLAY_NAME_MAX_LENGTH}
                      onChange={(e) => setNameDraft(e.target.value)}
                      autoFocus
                      placeholder={isFa ? 'نام نمایشی' : 'Display name'}
                      className="min-h-[36px] px-3 rounded-full bg-[#F7F8FA] dark:bg-[#161A23] border border-[#39C9AD] text-sm font-bold text-[#22242B] dark:text-zinc-100 focus:outline-none w-44 sm:w-56"
                    />
                    <button
                      type="submit"
                      disabled={savingName}
                      aria-label={isFa ? 'ذخیره نام' : 'Save name'}
                      className="w-8 h-8 rounded-full bg-[#39C9AD] text-white flex items-center justify-center shrink-0 cursor-pointer disabled:opacity-60"
                    >
                      {savingName ? <Loader2 className="w-4 h-4 animate-spin" /> : <Check className="w-4 h-4" />}
                    </button>
                    <button
                      type="button"
                      onClick={() => setEditingName(false)}
                      aria-label={isFa ? 'انصراف' : 'Cancel'}
                      className="w-8 h-8 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 text-[#9297A3] flex items-center justify-center shrink-0 cursor-pointer"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  </form>
                ) : (
                  <div className="flex items-center gap-2">
                    <h1 className="text-xl sm:text-2xl font-extrabold text-[#22242B] dark:text-zinc-50 truncate">
                      {user.displayName}
                    </h1>
                    <button
                      type="button"
                      onClick={() => {
                        setNameDraft(user.displayName);
                        setEditingName(true);
                      }}
                      aria-label={isFa ? 'ویرایش نام' : 'Edit name'}
                      className="w-7 h-7 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 text-[#9297A3] hover:text-[#39C9AD] flex items-center justify-center shrink-0 cursor-pointer"
                    >
                      <Pencil className="w-3.5 h-3.5" />
                    </button>
                  </div>
                )
              ) : (
                <h1 className="text-xl sm:text-2xl font-extrabold text-[#22242B] dark:text-zinc-50">
                  {isFa ? 'حساب کاربری و تنظیمات' : 'Account & Settings'}
                </h1>
              )}

              {user ? (
                <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs">
                  <span dir="ltr" className="font-mono-num font-bold text-[#22242B] dark:text-zinc-200 truncate">
                    {user.email}
                  </span>
                  {user.emailVerified && (
                    <span className="inline-flex items-center gap-1 text-[#28A88F] dark:text-[#54D5BD] font-bold">
                      <CheckCircle2 className="w-3.5 h-3.5" />
                      <span>
                        {user.isGmail
                          ? isFa
                            ? 'جیمیل شناسایی و تأیید شد'
                            : 'Gmail verified'
                          : isFa
                          ? 'ایمیل تأیید شد'
                          : 'Email verified'}
                      </span>
                    </span>
                  )}
                </div>
              ) : (
                <p className="text-xs sm:text-sm text-[#9297A3]">
                  {isFa
                    ? 'ورود سریع با کد ۶ رقمی جیمیل یا حساب گوگل — بدون نیاز به فایربیس و رمز عبور.'
                    : 'Fast sign in with a 6-digit Gmail code or Google ID — no Firebase or password required.'}
                </p>
              )}

              <p className="text-xs text-[#9297A3]">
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
        </div>

        {/* Auth Action Bar */}
        <div className="pt-4 border-t border-[#EEEEF2] dark:border-zinc-800/80 space-y-3">
          {!authReady ? (
            <div className="flex items-center gap-2 text-xs text-[#9297A3]">
              <Loader2 className="w-4 h-4 animate-spin text-[#39C9AD]" />
              <span>{isFa ? 'در حال بررسی وضعیت حساب...' : 'Checking account...'}</span>
            </div>
          ) : user ? (
            <div className="flex flex-wrap items-center gap-2.5">
              <button
                type="button"
                disabled={signingIn}
                onClick={() => void handleGoogleLogin('')}
                className="min-h-[42px] px-5 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#E5F8F3] dark:hover:bg-[#39C9AD]/18 text-[#22242B] dark:text-zinc-100 text-xs font-bold inline-flex items-center gap-2 transition-colors cursor-pointer disabled:opacity-60"
              >
                <Mail className="w-4 h-4 text-[#39C9AD]" />
                <span>{isFa ? 'تغییر حساب جیمیل' : 'Switch Google account'}</span>
              </button>
              <button
                type="button"
                onClick={() => void signOutUser()}
                className="min-h-[42px] px-5 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-red-50 dark:hover:bg-red-500/15 hover:text-red-500 text-[#9297A3] text-xs font-bold inline-flex items-center gap-2 transition-colors cursor-pointer"
              >
                <LogOut className="w-4 h-4" />
                <span>{isFa ? 'خروج از حساب' : 'Sign out'}</span>
              </button>
            </div>
          ) : otpSent ? (
            <form onSubmit={handleVerifyOtp} className="space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                <span className="text-[#9297A3]">
                  {isFa ? (
                    <>
                      کد تأیید ۶ رقمی ارسال‌شده به{' '}
                      <span dir="ltr" className="font-mono-num font-bold text-[#22242B] dark:text-zinc-100">
                        {otpEmail}
                      </span>{' '}
                      را وارد کنید.
                    </>
                  ) : (
                    <>
                      Enter the 6-digit code sent to{' '}
                      <span dir="ltr" className="font-mono-num font-bold text-[#22242B] dark:text-zinc-100">
                        {otpEmail}
                      </span>
                      .
                    </>
                  )}
                </span>
                <button
                  type="button"
                  onClick={() => {
                    setOtpInput('');
                    resetOtpFlow();
                  }}
                  className="text-[#8171D9] hover:underline font-bold cursor-pointer"
                >
                  {isFa ? 'تغییر آدرس جیمیل' : 'Change email'}
                </button>
              </div>

              <div className="flex flex-col sm:flex-row sm:items-center gap-2.5">
                <input
                  type="text"
                  inputMode="numeric"
                  dir="ltr"
                  maxLength={6}
                  autoComplete="one-time-code"
                  autoFocus
                  value={otpInput}
                  onChange={(e) => {
                    const digits = e.target.value.replace(/\D/g, '').slice(0, 6);
                    setOtpInput(digits);
                    if (authError) clearAuthError();
                  }}
                  placeholder="123456"
                  aria-label={isFa ? 'کد تأیید ۶ رقمی' : '6-digit verification code'}
                  className="flex-1 min-h-[44px] px-5 rounded-full bg-[#F7F8FA] dark:bg-[#161A23] border border-[#EEEEF2] dark:border-zinc-800 text-center font-mono-num tracking-[0.4em] text-base font-extrabold text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD] transition-colors"
                />

                <button
                  type="submit"
                  disabled={signingIn || otpInput.length !== 6}
                  className="min-h-[44px] px-6 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] disabled:opacity-60 text-white text-xs sm:text-sm font-extrabold inline-flex items-center justify-center gap-2 transition-colors cursor-pointer shrink-0"
                >
                  {signingIn ? (
                    <Loader2 className="w-4 h-4 animate-spin" />
                  ) : (
                    <CheckCircle2 className="w-4 h-4" />
                  )}
                  <span>{isFa ? 'تأیید و ورود' : 'Verify & Sign in'}</span>
                </button>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                <button
                  type="button"
                  disabled={signingIn || otpCooldownSeconds > 0}
                  onClick={() => void requestEmailOtp(otpEmail)}
                  className="font-bold text-[#28A88F] dark:text-[#54D5BD] disabled:text-[#9297A3] cursor-pointer disabled:cursor-default"
                >
                  {otpCooldownSeconds > 0
                    ? isFa
                      ? `ارسال مجدد کد (${formatPersianCount(otpCooldownSeconds)} ثانیه)`
                      : `Resend code (${otpCooldownSeconds}s)`
                    : isFa
                    ? 'ارسال مجدد کد تأیید'
                    : 'Resend verification code'}
                </button>
              </div>

              {authNotice && (
                <p className="text-xs font-bold text-[#28A88F] dark:text-[#54D5BD]">{authNotice}</p>
              )}
              {authError && (
                <p className="text-xs font-bold text-red-500">{authError}</p>
              )}
            </form>
          ) : (
            <div className="space-y-3">
              <form onSubmit={handleRequestOtp} className="flex flex-col sm:flex-row sm:items-center gap-2.5">
                <div className="relative flex-1">
                  <Mail
                    className={`w-4 h-4 text-[#9297A3] absolute top-1/2 -translate-y-1/2 pointer-events-none ${
                      isFa ? 'right-4' : 'left-4'
                    }`}
                  />
                  <input
                    type="email"
                    dir="ltr"
                    autoComplete="email"
                    value={emailInput}
                    onChange={(e) => {
                      setEmailInput(e.target.value);
                      if (authError || authNotice) clearAuthError();
                    }}
                    placeholder="you@gmail.com"
                    aria-label={isFa ? 'آدرس جیمیل' : 'Gmail address'}
                    className={`w-full min-h-[44px] rounded-full bg-[#F7F8FA] dark:bg-[#161A23] border border-[#EEEEF2] dark:border-zinc-800 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD] transition-colors ${
                      isFa ? 'pr-11 pl-4' : 'pl-11 pr-4'
                    }`}
                  />
                </div>

                <button
                  type="submit"
                  disabled={signingIn || !inputIsValidEmail}
                  className="min-h-[44px] px-6 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] disabled:opacity-60 text-white text-xs sm:text-sm font-extrabold inline-flex items-center justify-center gap-2 transition-colors cursor-pointer shrink-0"
                >
                  {signingIn ? (
                    <Loader2 className="w-4 h-4 animate-spin" />
                  ) : (
                    <Mail className="w-4 h-4" />
                  )}
                  <span>
                    {isFa ? 'دریافت کد تأیید جیمیل' : 'Send Gmail Code'}
                  </span>
                </button>
              </form>

              <div className="flex flex-wrap items-center gap-2.5">
                <button
                  type="button"
                  disabled={signingIn}
                  onClick={() => void handleGoogleLogin()}
                  className="min-h-[42px] px-5 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#E5F8F3] dark:hover:bg-[#39C9AD]/18 border border-[#EEEEF2] dark:border-zinc-700 disabled:opacity-60 text-[#22242B] dark:text-zinc-100 text-xs font-bold inline-flex items-center justify-center gap-2 transition-colors cursor-pointer"
                >
                  <span className="w-5 h-5 rounded-full bg-white flex items-center justify-center shrink-0">
                    <svg viewBox="0 0 24 24" className="w-3.5 h-3.5" aria-hidden="true">
                      <path
                        fill="#4285F4"
                        d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z"
                      />
                      <path
                        fill="#34A853"
                        d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.11-6.72-4.96H1.29v3.14C3.26 21.3 7.31 24 12 24Z"
                      />
                      <path
                        fill="#FBBC05"
                        d="M5.28 14.24c-.24-.72-.38-1.49-.38-2.24s.14-1.52.38-2.24V6.62H1.29C.47 8.24 0 10.06 0 12s.47 3.76 1.29 5.38l3.99-3.14Z"
                      />
                      <path
                        fill="#EA4335"
                        d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.31 0 3.26 2.7 1.29 6.62l3.99 3.14c.95-2.85 3.6-4.96 6.72-4.96Z"
                      />
                    </svg>
                  </span>
                  <span>
                    {isFa ? 'ورود مستقیم با حساب گوگل' : 'Continue with Google ID'}
                  </span>
                </button>

                {!authConfig.otpEnabled && (
                  <span className="text-[11px] text-[#9297A3]">
                    {isFa
                      ? 'ارسال کد ایمیل در سرور به کلید ایمیل یا اتصال موتور رادیوسالی نیاز دارد.'
                      : 'Email OTP delivery requires server email config or Radiosali engine auth.'}
                  </span>
                )}
              </div>

              {normalizedInput.length > 0 && (
                <p
                  className={`text-xs font-bold flex items-center gap-1.5 ${
                    inputIsGmail
                      ? 'text-[#28A88F] dark:text-[#54D5BD]'
                      : inputIsValidEmail
                      ? 'text-[#8171D9]'
                      : 'text-[#9297A3]'
                  }`}
                >
                  {inputIsGmail ? (
                    <>
                      <CheckCircle2 className="w-3.5 h-3.5 shrink-0" />
                      <span>
                        {isFa
                          ? 'آدرس جیمیل شناسایی شد — کد ۶ رقمی مستقیم به صندوق شما ارسال می‌شود.'
                          : 'Gmail detected — a 6-digit code will be sent to your inbox.'}
                      </span>
                    </>
                  ) : inputIsValidEmail ? (
                    <span>
                      {isFa
                        ? 'ایمیل معتبر است؛ می‌توانید با کد تأیید ۶ رقمی وارد شوید.'
                        : 'Valid email — sign in with a 6-digit verification code.'}
                    </span>
                  ) : (
                    <span>
                      {isFa
                        ? 'آدرس کامل جیمیل مانند you@gmail.com را وارد کنید.'
                        : 'Enter a valid Gmail address such as you@gmail.com.'}
                    </span>
                  )}
                </p>
              )}

              {authNotice && (
                <p className="text-xs font-bold text-[#28A88F] dark:text-[#54D5BD]">{authNotice}</p>
              )}
              {authError && (
                <p className="text-xs font-bold text-red-500">{authError}</p>
              )}
            </div>
          )}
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
