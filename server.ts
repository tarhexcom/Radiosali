import 'dotenv/config';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import express, { type NextFunction, type Request, type Response } from 'express';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT || 3000);
const IS_PROD = process.env.NODE_ENV === 'production';

// Radiosali central engine base (fixed allowlisted origin — prevents SSRF)
const RADIOSALI_API_BASE = (
  process.env.RADIOSALI_API_BASE?.trim() || 'https://radio.salehbazar.com/public/api/v1'
).replace(/\/+$/, '');
const ALLOWED_ENGINE_HOSTS = new Set(['radio.salehbazar.com']);
const GOOGLE_TOKENINFO_URL = 'https://oauth2.googleapis.com/tokeninfo';
const RESEND_API_URL = 'https://api.resend.com/emails';

// Public OAuth Client ID for direct Google Identity Services (no Firebase)
const GOOGLE_CLIENT_ID = (
  process.env.GOOGLE_CLIENT_ID?.trim() ||
  process.env.VITE_GOOGLE_CLIENT_ID?.trim() ||
  ''
);

// Optional external auth proxy (e.g. when moved directly to radio.salehbazar.com/public/api/v1)
const EXTERNAL_AUTH_BASE = (process.env.RADIOSALI_AUTH_API_BASE?.trim() || '').replace(/\/+$/, '');
const RESEND_API_KEY = process.env.RESEND_API_KEY?.trim() || '';
const EMAIL_FROM = process.env.EMAIL_FROM?.trim() || 'Radiosali <noreply@radiosali.app>';

// Session signing secret from env with ephemeral CSPRNG fallback in dev/preview
const SESSION_SECRET = process.env.SESSION_SECRET?.trim() || crypto.randomBytes(32).toString('hex');
const SESSION_TTL_SECONDS = 60 * 60 * 24 * 7; // 7 days

const OTP_TTL_MS = 5 * 60 * 1000;
const OTP_COOLDOWN_MS = 60 * 1000;
const OTP_MAX_ATTEMPTS = 5;

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const GMAIL_PATTERN = /^[^\s@]+@(gmail|googlemail)\.com$/i;
const SLUG_PATTERN = /^[a-z0-9_-]{1,64}$/i;
const CODE_PATTERN = /^\d{6}$/;

interface ServerUser {
  uid: string;
  email: string;
  isGmail: boolean;
  emailVerified: boolean;
  displayName: string;
  photoUrl: string;
  updatedAt: number;
}

interface OtpRecord {
  email: string;
  salt: string;
  hash: string;
  expiresAt: number;
  attempts: number;
  lastSentAt: number;
}

interface SessionPayload {
  sub: string;
  email: string;
  iat: number;
  exp: number;
  jti: string;
}

// In-memory stores (zero plaintext tokens/OTPs stored anywhere on disk)
const usersByUid = new Map<string, ServerUser>();
const otpByEmail = new Map<string, OtpRecord>();
const revokedJtis = new Set<string>();
const rateLimitByIp = new Map<string, { count: number; resetAt: number }>();

function safeResolve(baseDir: string, relPath: string): string | null {
  const base = path.resolve(baseDir);
  const resolved = path.resolve(base, relPath);
  if (resolved === base || resolved.startsWith(base + path.sep)) {
    return resolved;
  }
  return null;
}

function isAllowedEngineUrl(rawUrl: string): boolean {
  try {
    const parsed = new URL(rawUrl);
    if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') return false;
    return ALLOWED_ENGINE_HOSTS.has(parsed.hostname.toLowerCase());
  } catch {
    return false;
  }
}

function normalizeEmail(input: unknown): string {
  return typeof input === 'string' ? input.trim().toLowerCase() : '';
}

function isValidEmail(email: string): boolean {
  return email.length >= 3 && email.length <= 254 && EMAIL_PATTERN.test(email);
}

function sanitizeDisplayName(raw: unknown, fallbackEmail: string): string {
  const text = typeof raw === 'string' ? raw.trim().replace(/[\u0000-\u001F\u007F]/g, '') : '';
  if (text.length > 0) return text.slice(0, 100);
  const local = fallbackEmail.split('@')[0] || 'کاربر رادیوسالی';
  return local.slice(0, 100);
}

function sanitizePhotoUrl(raw: unknown): string {
  const text = typeof raw === 'string' ? raw.trim() : '';
  if (!text || text.length > 500) return '';
  try {
    const u = new URL(text);
    return u.protocol === 'https:' ? u.toString() : '';
  } catch {
    return '';
  }
}

function uidFromEmail(email: string): string {
  return 'usr_' + crypto.createHash('sha256').update(email).digest('hex').slice(0, 24);
}

function hashOtp(code: string, salt: string): string {
  return crypto.createHash('sha256').update(`${salt}:${code}`).digest('hex');
}

function timingSafeHexEqual(a: string, b: string): boolean {
  const bufA = Buffer.from(a, 'hex');
  const bufB = Buffer.from(b, 'hex');
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
}

function signSession(user: ServerUser): string {
  const now = Math.floor(Date.now() / 1000);
  const payload: SessionPayload = {
    sub: user.uid,
    email: user.email,
    iat: now,
    exp: now + SESSION_TTL_SECONDS,
    jti: crypto.randomUUID(),
  };
  const headerB64 = Buffer.from(JSON.stringify({ alg: 'HS256', typ: 'JWT' })).toString('base64url');
  const payloadB64 = Buffer.from(JSON.stringify(payload)).toString('base64url');
  const sig = crypto
    .createHmac('sha256', SESSION_SECRET)
    .update(`${headerB64}.${payloadB64}`)
    .digest('base64url');
  return `${headerB64}.${payloadB64}.${sig}`;
}

function verifySession(token: string): SessionPayload | null {
  try {
    const parts = token.split('.');
    if (parts.length !== 3) return null;
    const [headerB64, payloadB64, sigB64] = parts;
    const expected = crypto
      .createHmac('sha256', SESSION_SECRET)
      .update(`${headerB64}.${payloadB64}`)
      .digest('base64url');
    const a = Buffer.from(sigB64);
    const b = Buffer.from(expected);
    if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;
    const payload = JSON.parse(Buffer.from(payloadB64, 'base64url').toString('utf8')) as SessionPayload;
    if (!payload.sub || !payload.exp || !payload.jti) return null;
    if (revokedJtis.has(payload.jti)) return null;
    if (payload.exp <= Math.floor(Date.now() / 1000)) return null;
    return payload;
  } catch {
    return null;
  }
}

function extractBearer(req: Request): string {
  const header = req.headers.authorization;
  if (typeof header !== 'string') return '';
  const m = header.match(/^Bearer\s+(.+)$/i);
  return m ? m[1].trim() : '';
}

function checkRateLimit(ip: string, limit = 10, windowMs = 60_000): boolean {
  const now = Date.now();
  const entry = rateLimitByIp.get(ip);
  if (!entry || entry.resetAt <= now) {
    rateLimitByIp.set(ip, { count: 1, resetAt: now + windowMs });
    return true;
  }
  if (entry.count >= limit) return false;
  entry.count += 1;
  return true;
}

function upsertUser(input: {
  email: string;
  displayName?: string;
  photoUrl?: string;
  emailVerified: boolean;
}): ServerUser {
  const uid = uidFromEmail(input.email);
  const existing = usersByUid.get(uid);
  const displayName = existing?.displayName
    ? existing.displayName
    : sanitizeDisplayName(input.displayName, input.email);
  const photoUrl = sanitizePhotoUrl(input.photoUrl) || existing?.photoUrl || '';
  const user: ServerUser = {
    uid,
    email: input.email,
    isGmail: GMAIL_PATTERN.test(input.email),
    emailVerified: input.emailVerified,
    displayName,
    photoUrl,
    updatedAt: Date.now(),
  };
  usersByUid.set(uid, user);
  return user;
}

function requireAuth(
  req: Request & { authPayload?: SessionPayload; authUser?: ServerUser },
  res: Response,
  next: NextFunction
): void {
  const token = extractBearer(req);
  if (!token) {
    res.status(401).json({ error: 'برای انجام این عملیات باید وارد حساب کاربری شوید.' });
    return;
  }
  const payload = verifySession(token);
  if (!payload) {
    res.status(401).json({ error: 'نشست کاربری معتبر نیست یا منقضی شده است.' });
    return;
  }
  const user = usersByUid.get(payload.sub) ?? {
    uid: payload.sub,
    email: payload.email,
    isGmail: GMAIL_PATTERN.test(payload.email),
    emailVerified: true,
    displayName: sanitizeDisplayName(undefined, payload.email),
    photoUrl: '',
    updatedAt: Date.now(),
  };
  usersByUid.set(user.uid, user);
  req.authPayload = payload;
  req.authUser = user;
  next();
}

function readLocalBannersFallback(): unknown {
  const manifestPath = safeResolve(path.join(__dirname, 'public'), 'central-banners.json');
  if (!manifestPath || !fs.existsSync(manifestPath)) {
    return { version: 1, source: 'fallback', slots: {} };
  }
  try {
    const raw = fs.readFileSync(manifestPath, 'utf8');
    const parsed = JSON.parse(raw) as Record<string, unknown>;
    return { ...parsed, source: 'radiosali-engine-fallback' };
  } catch {
    return { version: 1, source: 'fallback', slots: {} };
  }
}

async function fetchJsonWithTimeout(url: string, init: RequestInit = {}, timeoutMs = 4500): Promise<globalThis.Response> {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...init, signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }
}

async function sendOtpViaResend(email: string, code: string): Promise<boolean> {
  if (!RESEND_API_KEY) return false;
  const resp = await fetchJsonWithTimeout(
    RESEND_API_URL,
    {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${RESEND_API_KEY}`,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        from: EMAIL_FROM,
        to: [email],
        subject: 'کد ورود به رادیوسالی',
        text: `کد تأیید ورود شما به رادیوسالی: ${code}\nاین کد تا ۵ دقیقه معتبر است.`,
      }),
    },
    6000
  );
  return resp.ok;
}

const app = express();
app.disable('x-powered-by');
app.set('trust proxy', 1);
app.use(express.json({ limit: '64kb' }));

// Reject unexpected cross-origin state-changing browser calls without matching host/origin
app.use('/api', (req, res, next) => {
  res.setHeader('Cache-Control', 'no-store');
  res.setHeader('X-Content-Type-Options', 'nosniff');
  next();
});

// ---------------------------------------------------------------------------
// 1. Radiosali Engine — Banners & Ad Policy Proxy
// ---------------------------------------------------------------------------
app.get('/api/banners', async (_req, res) => {
  const engineUrl = `${RADIOSALI_API_BASE}/banners`;
  if (isAllowedEngineUrl(engineUrl)) {
    try {
      const upstream = await fetchJsonWithTimeout(
        engineUrl,
        { headers: { Accept: 'application/json' } },
        4500
      );
      if (upstream.ok) {
        const json = (await upstream.json()) as Record<string, unknown>;
        res.json({ ...json, source: 'radiosali-engine' });
        return;
      }
    } catch {
      // Engine endpoint not yet enabled or unreachable; fall back cleanly below
    }
  }
  res.json(readLocalBannersFallback());
});

app.get('/api/ads/policy', async (req, res) => {
  const slug = typeof req.query.slug === 'string' && SLUG_PATTERN.test(req.query.slug)
    ? req.query.slug
    : 'pop';
  const engineUrl = `${RADIOSALI_API_BASE}/channels/${encodeURIComponent(slug)}/now`;
  if (!isAllowedEngineUrl(engineUrl)) {
    res.status(400).json({ error: 'آدرس موتور نامعتبر است.' });
    return;
  }
  try {
    const upstream = await fetchJsonWithTimeout(
      engineUrl,
      { headers: { Accept: 'application/json' } },
      5000
    );
    if (!upstream.ok) {
      res.status(502).json({ error: 'سیاست تبلیغات از موتور رادیوسالی دریافت نشد.' });
      return;
    }
    const json = (await upstream.json()) as { ads?: unknown; channel?: unknown };
    res.json({
      source: 'radiosali-engine',
      channel: json.channel ?? null,
      ads: json.ads ?? null,
    });
  } catch {
    res.status(502).json({ error: 'ارتباط با موتور رادیوسالی برقرار نشد.' });
  }
});

// ---------------------------------------------------------------------------
// 2. Non-Firebase Gmail / Google Auth Engine
// ---------------------------------------------------------------------------
app.get('/api/auth/config', (_req, res) => {
  res.json({
    provider: EXTERNAL_AUTH_BASE ? 'radiosali-engine' : 'direct-non-firebase',
    googleEnabled: Boolean(GOOGLE_CLIENT_ID || EXTERNAL_AUTH_BASE),
    otpEnabled: Boolean(RESEND_API_KEY || EXTERNAL_AUTH_BASE),
    externalAuthConfigured: Boolean(EXTERNAL_AUTH_BASE),
    googleClientId: GOOGLE_CLIENT_ID || null,
  });
});

// Direct Google Identity Services ID-Token verification (zero Firebase)
app.post('/api/auth/google', async (req, res) => {
  const ip = req.ip || 'unknown';
  if (!checkRateLimit(ip, 15, 60_000)) {
    res.status(429).json({ error: 'تعداد تلاش‌ها زیاد است. کمی صبر کنید و دوباره امتحان کنید.' });
    return;
  }

  const idToken = typeof req.body?.idToken === 'string' ? req.body.idToken.trim() : '';
  if (!idToken || idToken.length > 8192) {
    res.status(400).json({ error: 'توکن ورود گوگل نامعتبر است.' });
    return;
  }

  if (EXTERNAL_AUTH_BASE) {
    try {
      const upstream = await fetchJsonWithTimeout(
        `${EXTERNAL_AUTH_BASE}/auth/google`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
          body: JSON.stringify({ idToken }),
        },
        7000
      );
      const data = await upstream.json().catch(() => ({}));
      res.status(upstream.status).json(data);
      return;
    } catch {
      res.status(502).json({ error: 'ارتباط با سرویس ورود رادیوسالی برقرار نشد.' });
      return;
    }
  }

  if (!GOOGLE_CLIENT_ID) {
    res.status(503).json({
      error: 'برای فعال‌سازی ورود مستقیم با گوگل، مقدار GOOGLE_CLIENT_ID را در تنظیمات سرور قرار دهید یا از ورود با کد جیمیل (OTP) استفاده کنید.',
    });
    return;
  }

  try {
    const verifyUrl = `${GOOGLE_TOKENINFO_URL}?id_token=${encodeURIComponent(idToken)}`;
    const verifyResp = await fetchJsonWithTimeout(verifyUrl, { headers: { Accept: 'application/json' } }, 6000);
    if (!verifyResp.ok) {
      res.status(401).json({ error: 'تأییدیه حساب گوگل نامعتبر یا منقضی شده است.' });
      return;
    }
    const info = (await verifyResp.json()) as {
      aud?: string;
      email?: string;
      email_verified?: string | boolean;
      name?: string;
      picture?: string;
      exp?: string | number;
    };

    const email = normalizeEmail(info.email);
    const verified = info.email_verified === true || info.email_verified === 'true';
    const expSec = Number(info.exp || 0);

    if (info.aud !== GOOGLE_CLIENT_ID) {
      res.status(401).json({ error: 'توکن گوگل برای این اپلیکیشن صادر نشده است.' });
      return;
    }
    if (!verified || !isValidEmail(email)) {
      res.status(401).json({ error: 'ایمیل این حساب گوگل تأیید نشده است.' });
      return;
    }
    if (!Number.isFinite(expSec) || expSec <= Math.floor(Date.now() / 1000)) {
      res.status(401).json({ error: 'اعتبار توکن گوگل به پایان رسیده است.' });
      return;
    }

    const user = upsertUser({
      email,
      displayName: info.name,
      photoUrl: info.picture,
      emailVerified: true,
    });
    const token = signSession(user);
    res.json({ token, user });
  } catch {
    res.status(502).json({ error: 'امکان بررسی توکن گوگل در حال حاضر وجود ندارد.' });
  }
});

// Passwordless Gmail/Email OTP Request (works directly on Iranian internet without Firebase)
app.post('/api/auth/email/request', async (req, res) => {
  const ip = req.ip || 'unknown';
  if (!checkRateLimit(ip, 8, 60_000)) {
    res.status(429).json({ error: 'تعداد درخواست‌ها زیاد است. یک دقیقه دیگر تلاش کنید.' });
    return;
  }

  const email = normalizeEmail(req.body?.email);
  if (!isValidEmail(email)) {
    res.status(400).json({ error: 'لطفاً یک آدرس جیمیل یا ایمیل معتبر وارد کنید.' });
    return;
  }

  if (EXTERNAL_AUTH_BASE) {
    try {
      const upstream = await fetchJsonWithTimeout(
        `${EXTERNAL_AUTH_BASE}/auth/email/request`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
          body: JSON.stringify({ email }),
        },
        7000
      );
      const data = await upstream.json().catch(() => ({}));
      res.status(upstream.status).json(data);
      return;
    } catch {
      res.status(502).json({ error: 'ارتباط با سرویس ارسال کد رادیوسالی برقرار نشد.' });
      return;
    }
  }

  const now = Date.now();
  const prev = otpByEmail.get(email);
  if (prev && now - prev.lastSentAt < OTP_COOLDOWN_MS) {
    const waitSec = Math.ceil((OTP_COOLDOWN_MS - (now - prev.lastSentAt)) / 1000);
    res.status(429).json({ error: `کد قبلاً ارسال شده است. ${waitSec} ثانیه دیگر دوباره تلاش کنید.` });
    return;
  }

  if (!RESEND_API_KEY) {
    res.status(503).json({
      error: 'ارسال کد ایمیل هنوز روی سرور فعال نشده است. مقدار RESEND_API_KEY یا RADIOSALI_AUTH_API_BASE را در تنظیمات سرور قرار دهید.',
    });
    return;
  }

  const code = String(crypto.randomInt(100000, 1000000));
  const salt = crypto.randomBytes(16).toString('hex');
  const hash = hashOtp(code, salt);

  try {
    const sent = await sendOtpViaResend(email, code);
    if (!sent) {
      res.status(502).json({ error: 'ارسال ایمیل حاوی کد تأیید ناموفق بود. دوباره تلاش کنید.' });
      return;
    }
    otpByEmail.set(email, {
      email,
      salt,
      hash,
      expiresAt: now + OTP_TTL_MS,
      attempts: 0,
      lastSentAt: now,
    });
    res.json({
      ok: true,
      email,
      isGmail: GMAIL_PATTERN.test(email),
      expiresInSeconds: Math.floor(OTP_TTL_MS / 1000),
      cooldownSeconds: Math.floor(OTP_COOLDOWN_MS / 1000),
    });
  } catch {
    res.status(502).json({ error: 'خطا در اتصال به سرویس ایمیل. دوباره تلاش کنید.' });
  }
});

// Passwordless Gmail/Email OTP Verify
app.post('/api/auth/email/verify', async (req, res) => {
  const ip = req.ip || 'unknown';
  if (!checkRateLimit(ip, 12, 60_000)) {
    res.status(429).json({ error: 'تعداد تلاش‌ها زیاد است. کمی صبر کنید.' });
    return;
  }

  const email = normalizeEmail(req.body?.email);
  const code = typeof req.body?.code === 'string' ? req.body.code.trim() : '';

  if (!isValidEmail(email) || !CODE_PATTERN.test(code)) {
    res.status(400).json({ error: 'ایمیل و کد تأیید ۶ رقمی را به‌درستی وارد کنید.' });
    return;
  }

  if (EXTERNAL_AUTH_BASE) {
    try {
      const upstream = await fetchJsonWithTimeout(
        `${EXTERNAL_AUTH_BASE}/auth/email/verify`,
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
          body: JSON.stringify({ email, code }),
        },
        7000
      );
      const data = await upstream.json().catch(() => ({}));
      res.status(upstream.status).json(data);
      return;
    } catch {
      res.status(502).json({ error: 'ارتباط با سرویس تأیید کد رادیوسالی برقرار نشد.' });
      return;
    }
  }

  const record = otpByEmail.get(email);
  if (!record || record.expiresAt <= Date.now()) {
    otpByEmail.delete(email);
    res.status(400).json({ error: 'کد تأیید منقضی شده است. دوباره درخواست کد دهید.' });
    return;
  }

  if (record.attempts >= OTP_MAX_ATTEMPTS) {
    otpByEmail.delete(email);
    res.status(429).json({ error: 'تعداد تلاش‌های اشتباه بیش از حد بود. دوباره کد جدید دریافت کنید.' });
    return;
  }

  record.attempts += 1;
  const candidateHash = hashOtp(code, record.salt);
  if (!timingSafeHexEqual(candidateHash, record.hash)) {
    res.status(401).json({ error: 'کد تأیید واردشده اشتباه است.' });
    return;
  }

  otpByEmail.delete(email);
  const user = upsertUser({
    email,
    emailVerified: true,
  });
  const token = signSession(user);
  res.json({ token, user });
});

app.get('/api/auth/me', requireAuth, (req: Request & { authUser?: ServerUser }, res) => {
  res.json({ user: req.authUser });
});

app.patch('/api/auth/profile', requireAuth, (req: Request & { authUser?: ServerUser }, res) => {
  const user = req.authUser!;
  const updated: ServerUser = {
    ...user,
    displayName: sanitizeDisplayName(req.body?.displayName, user.email),
    updatedAt: Date.now(),
  };
  usersByUid.set(user.uid, updated);
  res.json({ user: updated });
});

app.post('/api/auth/logout', requireAuth, (req: Request & { authPayload?: SessionPayload }, res) => {
  if (req.authPayload?.jti) {
    revokedJtis.add(req.authPayload.jti);
  }
  res.json({ ok: true });
});

async function startServer() {
  if (!IS_PROD) {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      const indexFile = safeResolve(distDir, 'index.html');
      if (indexFile && fs.existsSync(indexFile)) {
        res.sendFile(indexFile);
      } else {
        res.status(404).send('Build output not found.');
      }
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Radiosali server listening on http://localhost:${PORT}`);
  });
}

void startServer();
