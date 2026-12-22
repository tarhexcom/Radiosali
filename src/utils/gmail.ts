// Validation constants synchronized verbatim with firebase-blueprint.json
export const UID_MAX_LENGTH = 128;
export const UID_PATTERN = /^[a-zA-Z0-9_\-]+$/;

export const EMAIL_MIN_LENGTH = 3;
export const EMAIL_MAX_LENGTH = 254;
export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export const DISPLAY_NAME_MAX_LENGTH = 100;
export const PHOTO_URL_MAX_LENGTH = 500;

export const GMAIL_DOMAIN_PATTERN = /^[^\s@]+@(gmail|googlemail)\.com$/i;

export function normalizeEmail(email: string | null | undefined): string {
  return (email ?? '').trim().toLowerCase();
}

export function isValidEmail(email: string | null | undefined): boolean {
  const clean = normalizeEmail(email);
  return clean.length >= EMAIL_MIN_LENGTH && clean.length <= EMAIL_MAX_LENGTH && EMAIL_PATTERN.test(clean);
}

export function isGmailAddress(email: string | null | undefined): boolean {
  const clean = normalizeEmail(email);
  return isValidEmail(clean) && GMAIL_DOMAIN_PATTERN.test(clean);
}

export function sanitizeDisplayName(name: string | null | undefined, fallbackEmail?: string | null): string {
  const raw = (name ?? '').trim();
  if (raw.length > 0) return raw.slice(0, DISPLAY_NAME_MAX_LENGTH);
  const cleanEmail = normalizeEmail(fallbackEmail);
  if (cleanEmail.includes('@')) {
    return cleanEmail.split('@')[0].slice(0, DISPLAY_NAME_MAX_LENGTH);
  }
  return 'کاربر رادیوسالی';
}

export function sanitizePhotoUrl(url: string | null | undefined): string {
  const clean = (url ?? '').trim();
  if (clean.length === 0 || clean.length > PHOTO_URL_MAX_LENGTH) return '';
  return clean.startsWith('https://') ? clean : '';
}

export function isRememberedGmailSafe(email: string | null | undefined): boolean {
  return isValidEmail(email);
}
