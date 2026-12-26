import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
} from 'react';
import {
  isGmailAddress,
  isValidEmail,
  normalizeEmail,
  sanitizeDisplayName,
  sanitizePhotoUrl,
} from '../utils/gmail';

const REMEMBERED_EMAIL_KEY = 'radiosali_remembered_gmail_v1';
const GIS_SCRIPT_SRC = 'https://accounts.google.com/gsi/client';

export interface UserAccountInfo {
  uid: string;
  email: string;
  isGmail: boolean;
  emailVerified: boolean;
  displayName: string;
  photoUrl: string;
}

export interface AuthConfigInfo {
  provider: string;
  googleEnabled: boolean;
  otpEnabled: boolean;
  externalAuthConfigured: boolean;
  googleClientId: string | null;
}

interface AuthContextValue {
  user: UserAccountInfo | null;
  authReady: boolean;
  authConfig: AuthConfigInfo;
  signingIn: boolean;
  savingName: boolean;
  rememberedEmail: string;
  authError: string | null;
  authNotice: string | null;
  otpSent: boolean;
  otpEmail: string;
  otpCooldownSeconds: number;
  setRememberedEmail: (email: string) => void;
  clearAuthError: () => void;
  requestEmailOtp: (email: string) => Promise<boolean>;
  verifyEmailOtp: (code: string) => Promise<boolean>;
  resetOtpFlow: () => void;
  signInWithGoogle: (emailHint?: string) => Promise<boolean>;
  signInWithGoogleIdToken: (idToken: string) => Promise<boolean>;
  updateDisplayName: (name: string) => Promise<boolean>;
  signOutUser: () => Promise<void>;
}

const DEFAULT_CONFIG: AuthConfigInfo = {
  provider: 'direct-non-firebase',
  googleEnabled: Boolean(import.meta.env.VITE_GOOGLE_CLIENT_ID?.trim()),
  otpEnabled: false,
  externalAuthConfigured: false,
  googleClientId: import.meta.env.VITE_GOOGLE_CLIENT_ID?.trim() || null,
};

interface GoogleIdCredentialResponse {
  credential?: string;
}

interface GoogleIdPromptNotification {
  isNotDisplayed?: () => boolean;
  isSkippedMoment?: () => boolean;
  isDismissedMoment?: () => boolean;
}

declare global {
  interface Window {
    google?: {
      accounts?: {
        id?: {
          initialize: (opts: {
            client_id: string;
            callback: (resp: GoogleIdCredentialResponse) => void;
            auto_select?: boolean;
            cancel_on_tap_outside?: boolean;
            login_hint?: string;
          }) => void;
          prompt: (cb?: (notification: GoogleIdPromptNotification) => void) => void;
          cancel?: () => void;
        };
      };
    };
  }
}

const AuthContext = createContext<AuthContextValue | null>(null);

function loadRememberedEmail(): string {
  try {
    const val = localStorage.getItem(REMEMBERED_EMAIL_KEY) ?? '';
    return val.trim().toLowerCase();
  } catch {
    return '';
  }
}

function saveRememberedEmail(email: string): void {
  try {
    const clean = email.trim().toLowerCase();
    if (clean) {
      localStorage.setItem(REMEMBERED_EMAIL_KEY, clean);
    } else {
      localStorage.removeItem(REMEMBERED_EMAIL_KEY);
    }
  } catch {
    // ignore storage quota / privacy mode errors
  }
}

function normalizeServerUser(raw: Partial<UserAccountInfo> | null | undefined): UserAccountInfo | null {
  if (!raw || typeof raw.email !== 'string') return null;
  const email = normalizeEmail(raw.email);
  if (!isValidEmail(email)) return null;
  const uid = typeof raw.uid === 'string' && raw.uid.trim() ? raw.uid.trim() : email;
  return {
    uid,
    email,
    isGmail: typeof raw.isGmail === 'boolean' ? raw.isGmail : isGmailAddress(email),
    emailVerified: Boolean(raw.emailVerified ?? true),
    displayName: sanitizeDisplayName(raw.displayName, email),
    photoUrl: sanitizePhotoUrl(raw.photoUrl),
  };
}

let gisLoadPromise: Promise<boolean> | null = null;

function loadGoogleIdentityScript(): Promise<boolean> {
  if (typeof window === 'undefined') return Promise.resolve(false);
  if (window.google?.accounts?.id) return Promise.resolve(true);
  if (gisLoadPromise) return gisLoadPromise;

  gisLoadPromise = new Promise<boolean>((resolve) => {
    const existing = document.querySelector<HTMLScriptElement>(`script[src="${GIS_SCRIPT_SRC}"]`);
    if (existing) {
      const done = () => resolve(Boolean(window.google?.accounts?.id));
      existing.addEventListener('load', done, { once: true });
      existing.addEventListener('error', () => resolve(false), { once: true });
      window.setTimeout(done, 4000);
      return;
    }

    const script = document.createElement('script');
    script.src = GIS_SCRIPT_SRC;
    script.async = true;
    script.defer = true;
    const timeoutId = window.setTimeout(() => resolve(false), 6000);
    script.onload = () => {
      window.clearTimeout(timeoutId);
      resolve(Boolean(window.google?.accounts?.id));
    };
    script.onerror = () => {
      window.clearTimeout(timeoutId);
      gisLoadPromise = null;
      resolve(false);
    };
    document.head.appendChild(script);
  });

  return gisLoadPromise;
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserAccountInfo | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [authConfig, setAuthConfig] = useState<AuthConfigInfo>(DEFAULT_CONFIG);
  const [signingIn, setSigningIn] = useState(false);
  const [savingName, setSavingName] = useState(false);
  const [rememberedEmail, setRememberedEmailState] = useState<string>(() => loadRememberedEmail());
  const [authError, setAuthError] = useState<string | null>(null);
  const [authNotice, setAuthNotice] = useState<string | null>(null);
  const [otpSent, setOtpSent] = useState(false);
  const [otpEmail, setOtpEmail] = useState('');
  const [otpCooldownSeconds, setOtpCooldownSeconds] = useState(0);

  // Session Bearer token kept strictly in memory (never written to localStorage/sessionStorage)
  const sessionTokenRef = useRef<string | null>(null);

  const setRememberedEmail = useCallback((email: string) => {
    const clean = normalizeEmail(email);
    setRememberedEmailState(clean);
    saveRememberedEmail(clean);
  }, []);

  const clearAuthError = useCallback(() => {
    setAuthError(null);
    setAuthNotice(null);
  }, []);

  const resetOtpFlow = useCallback(() => {
    setOtpSent(false);
    setOtpEmail('');
    setOtpCooldownSeconds(0);
    setAuthError(null);
    setAuthNotice(null);
  }, []);

  // Countdown timer for OTP resend
  useEffect(() => {
    if (otpCooldownSeconds <= 0) return;
    const id = window.setInterval(() => {
      setOtpCooldownSeconds((prev) => (prev > 1 ? prev - 1 : 0));
    }, 1000);
    return () => window.clearInterval(id);
  }, [otpCooldownSeconds]);

  // Load auth engine capabilities from /api/auth/config (no Firebase network calls)
  useEffect(() => {
    let active = true;
    fetch('/api/auth/config', { headers: { Accept: 'application/json' } })
      .then(async (res) => {
        if (!res.ok) return null;
        return (await res.json()) as Partial<AuthConfigInfo>;
      })
      .then((cfg) => {
        if (!active || !cfg) return;
        const envGoogleId = import.meta.env.VITE_GOOGLE_CLIENT_ID?.trim() || null;
        const clientId =
          typeof cfg.googleClientId === 'string' && cfg.googleClientId.trim()
            ? cfg.googleClientId.trim()
            : envGoogleId;
        setAuthConfig({
          provider: typeof cfg.provider === 'string' ? cfg.provider : 'direct-non-firebase',
          googleEnabled: Boolean(cfg.googleEnabled || clientId),
          otpEnabled: Boolean(cfg.otpEnabled),
          externalAuthConfigured: Boolean(cfg.externalAuthConfigured),
          googleClientId: clientId,
        });
      })
      .catch(() => {
        // Keep safe defaults offline / static preview
      })
      .finally(() => {
        if (active) setAuthReady(true);
      });

    return () => {
      active = false;
    };
  }, []);

  const requestEmailOtp = useCallback(
    async (rawEmail: string): Promise<boolean> => {
      const email = normalizeEmail(rawEmail);
      setAuthError(null);
      setAuthNotice(null);

      if (!isValidEmail(email)) {
        setAuthError('لطفاً یک آدرس جیمیل یا ایمیل معتبر وارد کنید.');
        return false;
      }

      setSigningIn(true);
      try {
        const res = await fetch('/api/auth/email/request', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
          body: JSON.stringify({ email }),
        });
        const data = (await res.json().catch(() => ({}))) as {
          error?: string;
          cooldownSeconds?: number;
        };
        if (!res.ok) {
          setAuthError(
            data.error || 'ارسال کد تأیید انجام نشد. لطفاً لحظاتی دیگر دوباره تلاش کنید.'
          );
          return false;
        }
        setRememberedEmail(email);
        setOtpEmail(email);
        setOtpSent(true);
        setOtpCooldownSeconds(
          typeof data.cooldownSeconds === 'number' && data.cooldownSeconds > 0
            ? Math.min(data.cooldownSeconds, 300)
            : 60
        );
        setAuthNotice('کد تأیید ۶ رقمی به جیمیل شما ارسال شد.');
        return true;
      } catch {
        setAuthError('ارتباط با سرور ارسال کد برقرار نشد. اتصال اینترنت را بررسی کنید.');
        return false;
      } finally {
        setSigningIn(false);
      }
    },
    [setRememberedEmail]
  );

  const verifyEmailOtp = useCallback(
    async (rawCode: string): Promise<boolean> => {
      const email = normalizeEmail(otpEmail || rememberedEmail);
      const code = rawCode.trim();
      setAuthError(null);
      setAuthNotice(null);

      if (!isValidEmail(email)) {
        setAuthError('آدرس ایمیل مشخص نیست. دوباره درخواست کد دهید.');
        return false;
      }
      if (!/^\d{6}$/.test(code)) {
        setAuthError('کد تأیید ۶ رقمی را کامل وارد کنید.');
        return false;
      }

      setSigningIn(true);
      try {
        const res = await fetch('/api/auth/email/verify', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
          body: JSON.stringify({ email, code }),
        });
        const data = (await res.json().catch(() => ({}))) as {
          token?: string;
          user?: Partial<UserAccountInfo>;
          error?: string;
        };
        if (!res.ok) {
          setAuthError(data.error || 'کد تأیید واردشده معتبر نیست.');
          return false;
        }
        const parsedUser = normalizeServerUser(data.user);
        if (!parsedUser || typeof data.token !== 'string' || !data.token) {
          setAuthError('پاسخ سرور ورود ناقص بود. دوباره تلاش کنید.');
          return false;
        }
        sessionTokenRef.current = data.token;
        setUser(parsedUser);
        setRememberedEmail(parsedUser.email);
        setOtpSent(false);
        setOtpEmail('');
        setOtpCooldownSeconds(0);
        return true;
      } catch {
        setAuthError('ارتباط با سرور تأیید کد برقرار نشد.');
        return false;
      } finally {
        setSigningIn(false);
      }
    },
    [otpEmail, rememberedEmail, setRememberedEmail]
  );

  const signInWithGoogleIdToken = useCallback(
    async (idToken: string): Promise<boolean> => {
      const cleanToken = idToken.trim();
      if (!cleanToken) {
        setAuthError('توکن ورود گوگل دریافت نشد.');
        return false;
      }
      setAuthError(null);
      setAuthNotice(null);
      setSigningIn(true);
      try {
        const res = await fetch('/api/auth/google', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
          body: JSON.stringify({ idToken: cleanToken }),
        });
        const data = (await res.json().catch(() => ({}))) as {
          token?: string;
          user?: Partial<UserAccountInfo>;
          error?: string;
        };
        if (!res.ok) {
          setAuthError(data.error || 'ورود مستقیم با حساب گوگل ناموفق بود.');
          return false;
        }
        const parsedUser = normalizeServerUser(data.user);
        if (!parsedUser || typeof data.token !== 'string' || !data.token) {
          setAuthError('پاسخ سرور ورود گوگل ناقص بود.');
          return false;
        }
        sessionTokenRef.current = data.token;
        setUser(parsedUser);
        setRememberedEmail(parsedUser.email);
        setOtpSent(false);
        setOtpEmail('');
        setOtpCooldownSeconds(0);
        return true;
      } catch {
        setAuthError('ارتباط با سرور برای تأیید حساب گوگل برقرار نشد.');
        return false;
      } finally {
        setSigningIn(false);
      }
    },
    [setRememberedEmail]
  );

  const signInWithGoogle = useCallback(
    async (emailHint?: string): Promise<boolean> => {
      setAuthError(null);
      setAuthNotice(null);

      const clientId = authConfig.googleClientId;
      if (!clientId) {
        setAuthError(
          'ورود مستقیم با گوگل روی این سرور پیکربندی نشده است؛ از ورود با کد ۶ رقمی جیمیل استفاده کنید.'
        );
        return false;
      }

      const hint = normalizeEmail(emailHint ?? rememberedEmail);
      if (hint && isValidEmail(hint)) {
        setRememberedEmail(hint);
      }

      setSigningIn(true);
      const loaded = await loadGoogleIdentityScript();
      const gsi = window.google?.accounts?.id;
      if (!loaded || !gsi) {
        setSigningIn(false);
        setAuthError(
          'سرویس ورود گوگل در دسترس نیست (ممکن است روی این اینترنت مسدود باشد). از روش ارسال کد جیمیل استفاده کنید.'
        );
        return false;
      }

      return new Promise<boolean>((resolve) => {
        let settled = false;
        const finish = (ok: boolean) => {
          if (settled) return;
          settled = true;
          resolve(ok);
        };

        try {
          gsi.initialize({
            client_id: clientId,
            auto_select: false,
            cancel_on_tap_outside: true,
            login_hint: isValidEmail(hint) ? hint : undefined,
            callback: (resp) => {
              if (!resp?.credential) {
                setSigningIn(false);
                setAuthError('پاسخ معتبری از گوگل دریافت نشد.');
                finish(false);
                return;
              }
              void signInWithGoogleIdToken(resp.credential).then(finish);
            },
          });

          gsi.prompt((notification) => {
            if (notification.isNotDisplayed?.() || notification.isSkippedMoment?.()) {
              setSigningIn(false);
              setAuthError(
                'پنجره انتخاب حساب گوگل توسط مرورگر نمایش داده نشد. از ورود با کد جیمیل استفاده کنید.'
              );
              finish(false);
            } else if (notification.isDismissedMoment?.() && !settled) {
              setSigningIn(false);
              finish(false);
            }
          });
        } catch {
          setSigningIn(false);
          setAuthError('خطا در راه‌اندازی ورود گوگل. از کد تأیید جیمیل استفاده کنید.');
          finish(false);
        }
      });
    },
    [authConfig.googleClientId, rememberedEmail, setRememberedEmail, signInWithGoogleIdToken]
  );

  const updateDisplayName = useCallback(
    async (name: string): Promise<boolean> => {
      if (!user) return false;
      const clean = sanitizeDisplayName(name, user.email);
      setSavingName(true);
      setAuthError(null);
      try {
        const token = sessionTokenRef.current;
        if (token) {
          const res = await fetch('/api/auth/profile', {
            method: 'PATCH',
            headers: {
              'Content-Type': 'application/json',
              Accept: 'application/json',
              Authorization: `Bearer ${token}`,
            },
            body: JSON.stringify({ displayName: clean }),
          });
          if (!res.ok) {
            const errData = (await res.json().catch(() => ({}))) as { error?: string };
            setAuthError(errData.error || 'ذخیره نام نمایشی انجام نشد.');
            return false;
          }
          const data = (await res.json().catch(() => ({}))) as { user?: Partial<UserAccountInfo> };
          const updated = normalizeServerUser(data.user) ?? { ...user, displayName: clean };
          setUser(updated);
          return true;
        }
        setUser({ ...user, displayName: clean });
        return true;
      } catch {
        setAuthError('ذخیره نام نمایشی انجام نشد. دوباره تلاش کنید.');
        return false;
      } finally {
        setSavingName(false);
      }
    },
    [user]
  );

  const signOutUser = useCallback(async (): Promise<void> => {
    setAuthError(null);
    setAuthNotice(null);
    const token = sessionTokenRef.current;
    sessionTokenRef.current = null;
    try {
      window.google?.accounts?.id?.cancel?.();
    } catch {
      // ignore GIS cancel errors
    }
    if (token) {
      await fetch('/api/auth/logout', {
        method: 'POST',
        headers: {
          Accept: 'application/json',
          Authorization: `Bearer ${token}`,
        },
      }).catch(() => {
        // clear client state regardless of network status
      });
    }
    setUser(null);
    setOtpSent(false);
    setOtpEmail('');
    setOtpCooldownSeconds(0);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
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
      signInWithGoogleIdToken,
      updateDisplayName,
      signOutUser,
    }),
    [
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
      signInWithGoogleIdToken,
      updateDisplayName,
      signOutUser,
    ]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
