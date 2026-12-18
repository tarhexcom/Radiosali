import type { BannerSlotId, CentralBannerSlot } from '../types/radio';

export type CentralBannerMap = Partial<Record<BannerSlotId, CentralBannerSlot>>;

interface CentralBannerPayload {
  slots?: CentralBannerMap | CentralBannerSlot[];
  data?: CentralBannerMap | CentralBannerSlot[];
}

declare global {
  interface Window {
    RADIOSALI_BANNER_CORE?: {
      endpoint?: string;
      slots?: CentralBannerMap;
    };
  }
}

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
    subtitle: 'نمایش بنر اختصاصی در صفحه نخست و صفحات کشف موسیقی از طریق موتور مرکزی تبلیغات',
    ctaText: 'اطلاعات بیشتر',
    linkUrl: 'https://salehbazar.com',
    imageUrl: null,
    variant: 'mint',
    dimensions: '1200x160',
  },
};

function normalizeBannerUrl(url: string | null | undefined): string | null {
  if (!url || !url.trim()) return null;
  return url.trim().replace(/^http:\/\//i, 'https://');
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
      if (entry && entry.slotId) {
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

/**
 * Fetches visual homepage banner slot definitions from the central banner engine.
 * Priority:
 * 1) Runtime central engine injection (`window.RADIOSALI_BANNER_CORE.slots`)
 * 2) Configured central API endpoint (`VITE_CENTRAL_BANNERS_URL` or `window.RADIOSALI_BANNER_CORE.endpoint`)
 * 3) Local central banner manifest (`/central-banners.json`) merged with fallback defaults
 *
 * Completely separated from audio voileh / ad-break streams (`/channels/{slug}/ad-break`).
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
  const endpoint = runtimeUrl || envUrl || '/central-banners.json';

  try {
    const res = await fetch(endpoint, { headers: { Accept: 'application/json' } });
    if (res.ok) {
      const json = (await res.json()) as CentralBannerPayload | CentralBannerMap;
      const parsed = normalizeSlotsPayload(json);
      for (const key of Object.keys(parsed) as BannerSlotId[]) {
        if (parsed[key]) {
          merged[key] = parsed[key]!;
        }
      }
    }
  } catch {
    // Keep default central slot registry if external banner feed is unreachable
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
