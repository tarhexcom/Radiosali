import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import {
  browserLocalPersistence,
  onAuthStateChanged,
  setPersistence,
  signInWithPopup,
  signOut,
  updateProfile,
  type User,
} from 'firebase/auth';
import { doc, getDoc, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import {
  auth,
  createGoogleProvider,
  db,
  handleFirestoreError,
  OperationType,
} from '../services/firebase';
import {
  isGmailAddress,
  normalizeEmail,
  sanitizeDisplayName,
  sanitizePhotoUrl,
  UID_MAX_LENGTH,
  UID_PATTERN,
} from '../utils/gmail';

const REMEMBERED_EMAIL_KEY = 'radiosali_remembered_gmail_v1';

export interface UserAccountInfo {
  uid: string;
  email: string;
  isGmail: boolean;
  emailVerified: boolean;
  displayName: string;
  photoUrl: string;
}

interface AuthContextValue {
  user: UserAccountInfo | null;
  authReady: boolean;
  signingIn: boolean;
  savingName: boolean;
  rememberedEmail: string;
  authError: string | null;
  setRememberedEmail: (email: string) => void;
  clearAuthError: () => void;
  signInWithGoogle: (emailHint?: string) => Promise<boolean>;
  updateDisplayName: (name: string) => Promise<boolean>;
  signOutUser: () => Promise<void>;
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

function toAccountInfo(fbUser: User, overrideDisplayName?: string): UserAccountInfo {
  const email = normalizeEmail(fbUser.email);
  return {
    uid: fbUser.uid,
    email,
    isGmail: isGmailAddress(email),
    emailVerified: Boolean(fbUser.emailVerified),
    displayName: sanitizeDisplayName(overrideDisplayName ?? fbUser.displayName, email),
    photoUrl: sanitizePhotoUrl(fbUser.photoURL),
  };
}

function mapAuthErrorToPersian(error: unknown): string {
  const code =
    typeof error === 'object' && error !== null && 'code' in error
      ? String((error as { code?: unknown }).code)
      : '';
  switch (code) {
    case 'auth/popup-closed-by-user':
    case 'auth/cancelled-popup-request':
      return 'پنجره ورود با گوگل بسته شد. هر زمان آماده بودید دوباره تلاش کنید.';
    case 'auth/popup-blocked':
      return 'مرورگر پنجره ورود را مسدود کرد. اجازه باز شدن پاپ‌آپ را بدهید و دوباره بزنید.';
    case 'auth/network-request-failed':
      return 'خطا در اتصال اینترنت برای ورود با جیمیل. اتصال را بررسی کنید.';
    case 'auth/unauthorized-domain':
      return 'این دامنه هنوز در تنظیمات ورود گوگل مجاز نشده است.';
    case 'auth/operation-not-allowed':
      return 'ورود با گوگل در تنظیمات پروژه فعال نیست.';
    default:
      return 'ورود با حساب گوگل انجام نشد. لطفاً دوباره تلاش کنید.';
  }
}

async function syncProfileToFirestore(fbUser: User): Promise<string | undefined> {
  const uid = fbUser.uid;
  const email = fbUser.email?.trim() ?? '';
  if (!uid || uid.length > UID_MAX_LENGTH || !UID_PATTERN.test(uid)) return undefined;
  if (!email || !fbUser.emailVerified) return undefined;

  const docPath = `users/${uid}`;
  const docRef = doc(db, 'users', uid);
  const existingSnap = await getDoc(docRef).catch((err) =>
    handleFirestoreError(err, OperationType.GET, docPath)
  );

  const safeName = sanitizeDisplayName(fbUser.displayName, email);
  const safePhoto = sanitizePhotoUrl(fbUser.photoURL);
  const isGmail = isGmailAddress(email);

  if (!existingSnap.exists()) {
    await setDoc(docRef, {
      uid,
      email,
      isGmail,
      displayName: safeName,
      photoUrl: safePhoto,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
      lastSignInAt: serverTimestamp(),
    }).catch((err) => handleFirestoreError(err, OperationType.CREATE, docPath));
    return safeName;
  }

  const data = existingSnap.data();
  const keptName =
    typeof data?.displayName === 'string' && data.displayName.trim().length > 0
      ? sanitizeDisplayName(data.displayName, email)
      : safeName;

  await updateDoc(docRef, {
    displayName: keptName,
    photoUrl: safePhoto,
    isGmail,
    updatedAt: serverTimestamp(),
    lastSignInAt: serverTimestamp(),
  }).catch((err) => handleFirestoreError(err, OperationType.UPDATE, docPath));

  return keptName;
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<UserAccountInfo | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [signingIn, setSigningIn] = useState(false);
  const [savingName, setSavingName] = useState(false);
  const [rememberedEmail, setRememberedEmailState] = useState<string>(() => loadRememberedEmail());
  const [authError, setAuthError] = useState<string | null>(null);
  const syncedUidRef = useRef<string | null>(null);

  const setRememberedEmail = useCallback((email: string) => {
    const clean = email.trim().toLowerCase();
    setRememberedEmailState(clean);
    saveRememberedEmail(clean);
  }, []);

  useEffect(() => {
    let active = true;
    void setPersistence(auth, browserLocalPersistence).catch(() => {});

    const unsubscribe = onAuthStateChanged(auth, async (fbUser) => {
      if (!active) return;
      if (!fbUser) {
        setUser(null);
        syncedUidRef.current = null;
        setAuthReady(true);
        return;
      }

      const initialInfo = toAccountInfo(fbUser);
      setUser(initialInfo);
      if (initialInfo.email) {
        setRememberedEmailState(initialInfo.email);
        saveRememberedEmail(initialInfo.email);
      }
      setAuthReady(true);

      // Load saved display name once per signed-in session without redundant writes
      if (syncedUidRef.current !== fbUser.uid && fbUser.emailVerified) {
        syncedUidRef.current = fbUser.uid;
        try {
          const docRef = doc(db, 'users', fbUser.uid);
          const snap = await getDoc(docRef).catch((err) =>
            handleFirestoreError(err, OperationType.GET, `users/${fbUser.uid}`)
          );
          if (!active) return;
          if (snap.exists()) {
            const savedName = snap.data()?.displayName;
            if (typeof savedName === 'string' && savedName.trim().length > 0) {
              setUser(toAccountInfo(fbUser, savedName));
            }
          }
        } catch {
          // Keep auth session usable even if Firestore profile fetch is temporarily unavailable
        }
      }
    });

    return () => {
      active = false;
      unsubscribe();
    };
  }, []);

  const signInWithGoogle = useCallback(
    async (emailHint?: string): Promise<boolean> => {
      setAuthError(null);
      setSigningIn(true);
      try {
        await setPersistence(auth, browserLocalPersistence).catch(() => {});
        const hint = (emailHint ?? rememberedEmail).trim().toLowerCase();
        const provider = createGoogleProvider(hint || undefined);
        const cred = await signInWithPopup(auth, provider);
        const fbUser = cred.user;
        const email = normalizeEmail(fbUser.email);
        if (email) {
          setRememberedEmailState(email);
          saveRememberedEmail(email);
        }
        let syncedName: string | undefined;
        try {
          syncedUidRef.current = fbUser.uid;
          syncedName = await syncProfileToFirestore(fbUser);
        } catch {
          // Auth succeeded; don't block login if Firestore sync encounters a transient error
        }
        setUser(toAccountInfo(fbUser, syncedName));
        return true;
      } catch (err) {
        setAuthError(mapAuthErrorToPersian(err));
        return false;
      } finally {
        setSigningIn(false);
      }
    },
    [rememberedEmail]
  );

  const updateDisplayName = useCallback(async (name: string): Promise<boolean> => {
    const fbUser = auth.currentUser;
    if (!fbUser) return false;
    const clean = sanitizeDisplayName(name, fbUser.email);
    setSavingName(true);
    setAuthError(null);
    try {
      await updateProfile(fbUser, { displayName: clean }).catch(() => {});
      if (fbUser.emailVerified) {
        const docPath = `users/${fbUser.uid}`;
        const docRef = doc(db, 'users', fbUser.uid);
        const snap = await getDoc(docRef).catch((err) =>
          handleFirestoreError(err, OperationType.GET, docPath)
        );
        if (snap.exists()) {
          await updateDoc(docRef, {
            displayName: clean,
            updatedAt: serverTimestamp(),
          }).catch((err) => handleFirestoreError(err, OperationType.UPDATE, docPath));
        } else {
          await setDoc(docRef, {
            uid: fbUser.uid,
            email: fbUser.email?.trim() ?? '',
            isGmail: isGmailAddress(fbUser.email),
            displayName: clean,
            photoUrl: sanitizePhotoUrl(fbUser.photoURL),
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
            lastSignInAt: serverTimestamp(),
          }).catch((err) => handleFirestoreError(err, OperationType.CREATE, docPath));
        }
      }
      setUser(toAccountInfo(fbUser, clean));
      return true;
    } catch {
      setAuthError('ذخیره نام نمایشی انجام نشد. دوباره تلاش کنید.');
      return false;
    } finally {
      setSavingName(false);
    }
  }, []);

  const signOutUser = useCallback(async (): Promise<void> => {
    setAuthError(null);
    try {
      await signOut(auth);
      setUser(null);
      syncedUidRef.current = null;
    } catch {
      setAuthError('خروج از حساب انجام نشد. دوباره تلاش کنید.');
    }
  }, []);

  const clearAuthError = useCallback(() => setAuthError(null), []);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      authReady,
      signingIn,
      savingName,
      rememberedEmail,
      authError,
      setRememberedEmail,
      clearAuthError,
      signInWithGoogle,
      updateDisplayName,
      signOutUser,
    }),
    [
      user,
      authReady,
      signingIn,
      savingName,
      rememberedEmail,
      authError,
      setRememberedEmail,
      clearAuthError,
      signInWithGoogle,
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
