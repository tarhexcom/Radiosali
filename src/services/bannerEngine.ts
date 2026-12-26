import type { BannerSlotId, CentralAdPolicy, CentralBannerSlot } from '../types/radio';

export type CentralBannerMap = Partial<Record<BannerSlotId, CentralBannerSlot>>;

interface CentralBannerPayload {
  slots?: CentralBannerMap | CentralBannerSlot[];
  data?: CentralBannerMap | CentralBannerSlot[];
  source?: string;
}

declare global {
  interface Window {
    RADIOSALI_BANNER_CORE?: {
      endpoint?: string;
      slots?: CentralBannerMap;
    };
  }
}

export const RADIOSALI_ENGINE_API_BASE = 'https://radio.salehbazar.com/public/api/v1';

const DEFAULT_SLOTS: Record<BannerSlotId, CentralBannerSlot> = {
  home_pair_1: {
    slotId: 'home_pair_1',
    enabled: true,
    label: 'جایگاه تبلیغاتی ۰۱',
    title: 'فروشگاه اینترنتی صالح بازار',
    subtitle: 'خرید مطمئن کالاهای برگزیده با ارسال سریع و تخفیف‌های روزانه',
    ctaText: 'مشاهده فروشگاه',
    linkUrl: 'https://salehbazar.com',
    imageUrl: null,
    variant: 'mint',
    dimensions: '600x200',
  },
  home_pair_2: {
    slotId: 'home_pair_2',
    enabled: true,
    label: 'جایگاه تبلیغاتی ۰۲',
    title: 'رادیو زنده ۲۴ ساعته سالی',
    subtitle: 'همراه همیشگی لحظه‌های شما با پخش زنده کانال‌های اختصاصی',
    ctaText: 'شنیدن رادیو زنده',
    linkUrl: null,
    targetTab: 'live',
    imageUrl: null,
    variant: 'purple',
    dimensions: '600x200',
  },
  home_sidebar: {
    slotId: 'home_sidebar',
    enabled: true,
    label: 'جایگاه بنر ستونی',
    title: 'پادکست‌ها و کتاب‌های صوتی',
    subtitle: 'مجموعه شنیدنی‌های برگزیده فارسی',
    ctaText: 'مرور کتابخانه صوتی',
    linkUrl: null,
    targetTab: 'spoken',
    imageUrl: null,
    variant: 'purple',
    dimensions: '360x260',
  },
  home_mid_wide: {
    slotId: 'home_mid_wide',
    enabled: true,
    label: 'جایگاه بنر عریض میانی',
    title: 'معرفی برند و کمپین شما در رادیوسالی',
    subtitle: 'نمایش بنر اختصاصی در صفحه نخست و صفحات کشف موسیقی از طریق موتور مرکزی رادیوسالی',
    ctaText: 'اطلاعات بیشتر',
    linkUrl: 'https://salehbazar.com',
    imageUrl: null,
    variant: 'mint',
    dimensions: '1200x160',
  },
};

function normalizeBannerUrl(url: string | null | undefined): string | null {
  if (!url || !url.trim()) return null;
  const clean = url.trim().replace(/^http:\/\//i, 'https://');
  return clean.startsWith('https://') ? clean : null;
}

function normalizeSlotsPayload(raw: CentralBannerPayload | CentralBannerMap): CentralBannerMap {
  const result: CentralBannerMap = {};
  const source =
    'slots' in raw && raw.slots
      ? raw.slots
      : 'data' in raw && raw.data
      ? raw.data
      : (raw as CentralBannerMap);

  if (Array.isArray(source)) {
    for (const entry of source) {
      if (entry && entry.slotId && entry.slotId in DEFAULT_SLOTS) {
        result[entry.slotId] = {
          ...DEFAULT_SLOTS[entry.slotId],
          ...entry,
          imageUrl: normalizeBannerUrl(entry.imageUrl),
          linkUrl: normalizeBannerUrl(entry.linkUrl),
        };
      }
    }
    return result;
  }

  if (source && typeof source === 'object') {
    for (const key of Object.keys(DEFAULT_SLOTS) as BannerSlotId[]) {
      const entry = (source as CentralBannerMap)[key];
      if (entry) {
        result[key] = {
          ...DEFAULT_SLOTS[key],
          ...entry,
          slotId: key,
          imageUrl: normalizeBannerUrl(entry.imageUrl),
          linkUrl: normalizeBannerUrl(entry.linkUrl),
        };
      }
    }
  }

  return result;
}

async function tryFetchBannerJson(url: string): Promise<CentralBannerMap | null> {
  try {
    const res = await fetch(url, { headers: { Accept: 'application/json' } });
    if (!res.ok) return null;
    const json = (await res.json()) as CentralBannerPayload | CentralBannerMap;
    const parsed = normalizeSlotsPayload(json);
    return Object.keys(parsed).length > 0 ? parsed : null;
  } catch {
    return null;
  }
}

/**
 * Fetches visual homepage banner slots directly from the Radiosali Engine.
 * Priority:
 * 1) Configured override (`window.RADIOSALI_BANNER_CORE.endpoint` or `VITE_CENTRAL_BANNERS_URL`)
 * 2) Server proxy `/api/banners` (forwards to `https://radio.salehbazar.com/public/api/v1/banners`)
 * 3) Direct Radiosali engine `https://radio.salehbazar.com/public/api/v1/banners`
 * 4) Local bundled manifest `/central-banners.json` merged with default slots
 *
 * Audio ad-breaks & policies live alongside it on the same Radiosali engine:
 * `GET /channels/{slug}/now` -> `ads` policy
 * `GET /channels/{slug}/ad-break` -> companion ad item
 * `POST /ads/track-{quartile|complete|click}` -> telemetry
 */
export async function fetchCentralBannerSlots(): Promise<Record<BannerSlotId, CentralBannerSlot>> {
  const merged: Record<BannerSlotId, CentralBannerSlot> = {
    home_pair_1: { ...DEFAULT_SLOTS.home_pair_1 },
    home_pair_2: { ...DEFAULT_SLOTS.home_pair_2 },
    home_sidebar: { ...DEFAULT_SLOTS.home_sidebar },
    home_mid_wide: { ...DEFAULT_SLOTS.home_mid_wide },
  };

  const envUrl = import.meta.env.VITE_CENTRAL_BANNERS_URL?.trim();
  const runtimeUrl = window.RADIOSALI_BANNER_CORE?.endpoint?.trim();

  const candidates = [
    runtimeUrl,
    envUrl,
    '/api/banners',
    `${RADIOSALI_ENGINE_API_BASE}/banners`,
    '/central-banners.json',
  ].filter((u): u is string => Boolean(u));

  for (const url of candidates) {
    const parsed = await tryFetchBannerJson(url);
    if (parsed) {
      for (const key of Object.keys(parsed) as BannerSlotId[]) {
        if (parsed[key]) {
          merged[key] = parsed[key]!;
        }
      }
      break;
    }
  }

  if (window.RADIOSALI_BANNER_CORE?.slots) {
    const runtimeSlots = normalizeSlotsPayload(window.RADIOSALI_BANNER_CORE.slots);
    for (const key of Object.keys(runtimeSlots) as BannerSlotId[]) {
      if (runtimeSlots[key]) {
        merged[key] = runtimeSlots[key]!;
      }
    }
  }

  return merged;
}

/**
 * Fetches the active audio/campaign ad policy directly from the Radiosali Engine.
 */
export async function fetchRadiosaliAdPolicy(slug = 'pop'): Promise<CentralAdPolicy | null> {
  const safeSlug = /^[a-z0-9_-]{1,64}$/i.test(slug) ? slug : 'pop';
  try {
    const res = await fetch(`/api/ads/policy?slug=${encodeURIComponent(safeSlug)}`, {
      headers: { Accept: 'application/json' },
    });
    if (res.ok) {
      const json = (await res.json()) as { ads?: CentralAdPolicy | null };
      if (json.ads) return json.ads;
    }
  } catch {
    // fall through to direct engine call
  }

  try {
    const res = await fetch(
      `${RADIOSALI_ENGINE_API_BASE}/channels/${encodeURIComponent(safeSlug)}/now`,
      { headers: { Accept: 'application/json' } }
    );
    if (!res.ok) return null;
    const json = (await res.json()) as { ads?: CentralAdPolicy | null };
    return json.ads ?? null;
  } catch {
    return null;
  }
}
