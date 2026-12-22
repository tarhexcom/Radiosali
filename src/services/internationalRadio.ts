import type { InternationalRadioStation, PlayableItem } from '../types/radio';

let cachedStations: InternationalRadioStation[] | null = null;
let inflightPromise: Promise<InternationalRadioStation[]> | null = null;

export async function loadInternationalRadios(): Promise<InternationalRadioStation[]> {
  if (cachedStations) return cachedStations;
  if (inflightPromise) return inflightPromise;

  inflightPromise = fetch('/international-radios.json?v=7')
    .then(async (res) => {
      if (!res.ok) {
        throw new Error('خطا در دریافت فهرست رادیوهای بین‌المللی.');
      }
      const data = (await res.json()) as InternationalRadioStation[];
      if (!Array.isArray(data)) {
        throw new Error('ساختار فهرست رادیوهای بین‌المللی نامعتبر است.');
      }
      cachedStations = data;
      return data;
    })
    .finally(() => {
      inflightPromise = null;
    });

  return inflightPromise;
}

export const INTL_GENRE_LABELS: Record<string, string> = {
  pop: 'پاپ',
  rock: 'راک',
  jazz: 'جاز',
  classical: 'کلاسیک',
  electronic: 'الکترونیک',
  ambient: 'آرامش و لانج',
  hiphop: 'هیپ‌هاپ و آراندبی',
  oldies: 'قدیمی و رترو',
  news: 'اخبار و گفتگو',
  folk: 'فولک و سنتی',
};

export const INTL_LANGUAGE_LABELS: Record<string, string> = {
  fa: 'فارسی',
  en: 'انگلیسی',
  de: 'آلمانی',
  fr: 'فرانسوی',
  es: 'اسپانیایی',
  it: 'ایتالیایی',
  tr: 'ترکی',
  ar: 'عربی',
  ru: 'روسی',
  pt: 'پرتغالی',
  nl: 'هلندی',
  ja: 'ژاپنی',
  pl: 'لهستانی',
  sv: 'سوئدی',
  el: 'یونانی',
  ko: 'کره‌ای',
  hi: 'هندی',
  zh: 'چینی',
  uk: 'اوکراینی',
  ro: 'رومانیایی',
  cs: 'چکی',
  no: 'نروژی',
  da: 'دانمارکی',
  fi: 'فنلاندی',
  hu: 'مجاری',
  other: 'سایر زبان‌ها',
};

export const INTL_COUNTRY_LABELS: Record<string, string> = {
  IR: 'ایران',
  US: 'آمریکا',
  GB: 'بریتانیا',
  DE: 'آلمان',
  FR: 'فرانسه',
  IT: 'ایتالیا',
  ES: 'اسپانیا',
  TR: 'ترکیه',
  CA: 'کانادا',
  AU: 'استرالیا',
  NL: 'هلند',
  CH: 'سوئیس',
  AT: 'اتریش',
  SE: 'سوئد',
  NO: 'نروژ',
  DK: 'دانمارک',
  FI: 'فنلاند',
  BE: 'بلژیک',
  PT: 'پرتغال',
  PL: 'لهستان',
  RU: 'روسیه',
  UA: 'اوکراین',
  GR: 'یونان',
  JP: 'ژاپن',
  KR: 'کره جنوبی',
  CN: 'چین',
  IN: 'هند',
  BR: 'برزیل',
  MX: 'مکزیک',
  AR: 'آرژانتین',
  CO: 'کلمبیا',
  CL: 'شیلی',
  AE: 'امارات',
  SA: 'عربستان',
  EG: 'مصر',
  LB: 'لبنان',
  JO: 'اردن',
  KW: 'کویت',
  QA: 'قطر',
  TN: 'تونس',
  MA: 'مراکش',
  DZ: 'الجزایر',
  IQ: 'عراق',
  AF: 'افغانستان',
  HU: 'مجارستان',
  CZ: 'چک',
  RO: 'رومانی',
  BG: 'بلغارستان',
  IE: 'ایرلند',
  NZ: 'نیوزیلند',
  SG: 'سنگاپور',
  TH: 'تایلند',
  ID: 'اندونزی',
  PH: 'فیلیپین',
  ZA: 'آفریقای جنوبی',
  PE: 'پرو',
  VE: 'ونزوئلا',
  EC: 'اکوادور',
  UY: 'اروگوئه',
  CU: 'کوبا',
  DO: 'دومینیکن',
  RS: 'صربستان',
  HR: 'کرواسی',
  SK: 'اسلواکی',
  CY: 'قبرس',
  AZ: 'آذربایجان',
  AM: 'ارمنستان',
  GE: 'گرجستان',
  KZ: 'قزاقستان',
  PK: 'پاکستان',
  SY: 'سوریه',
  OM: 'عمان',
  BH: 'بحرین',
  MY: 'مالزی',
  VN: 'ویتنام',
  TW: 'تایوان',
  ET: 'اتیوپی',
  NG: 'نیجریه',
  KE: 'کنیا',
  LY: 'لیبی',
  XX: 'بین‌المللی',
};

export function getGenreLabel(code: string): string {
  return INTL_GENRE_LABELS[code] || code;
}

export function getLanguageLabel(code: string): string {
  return INTL_LANGUAGE_LABELS[code] || code;
}

export function getCountryLabel(code: string, fallbackName?: string): string {
  if (INTL_COUNTRY_LABELS[code]) return INTL_COUNTRY_LABELS[code];
  return fallbackName && fallbackName.trim() ? fallbackName.trim() : code;
}

export function getCountryFlag(code: string): string {
  const cc = (code || '').toUpperCase().trim();
  if (!/^[A-Z]{2}$/.test(cc) || cc === 'XX') return '🌐';
  const offset = 0x1f1e6 - 65;
  return String.fromCodePoint(cc.charCodeAt(0) + offset, cc.charCodeAt(1) + offset);
}

const MONOGRAM_PALETTES = [
  ['#2A9D8F', '#E6F6F3'],
  ['#6D5BD0', '#EFECFC'],
  ['#D97706', '#FEF3C7'],
  ['#0284C7', '#E0F2FE'],
  ['#BE123C', '#FFE4E6'],
  ['#4F46E5', '#E0E7FF'],
  ['#0F766E', '#CCFBF1'],
  ['#9A3412', '#FFEDD5'],
];

export function getMonogramStyle(seed: string): { fg: string; bg: string } {
  let hash = 0;
  for (let i = 0; i < seed.length; i++) {
    hash = (hash * 31 + seed.charCodeAt(i)) | 0;
  }
  const idx = Math.abs(hash) % MONOGRAM_PALETTES.length;
  const [fg, bg] = MONOGRAM_PALETTES[idx];
  return { fg, bg };
}

export function getStationInitials(name: string): string {
  const cleaned = name.replace(/[^\p{L}\p{N}\s]/gu, ' ').trim();
  const words = cleaned.split(/\s+/).filter(Boolean);
  if (words.length === 0) return 'FM';
  if (words.length === 1) return words[0].slice(0, 2).toUpperCase();
  return (words[0][0] + words[1][0]).toUpperCase();
}

export function stationToPlayable(station: InternationalRadioStation): PlayableItem {
  const country = getCountryLabel(station.c, station.cn);
  const genre = getGenreLabel(station.g);
  const lang = getLanguageLabel(station.l);
  const subtitle = `${country} · ${genre}`;
  return {
    uid: `intl:${station.id}`,
    id: station.id,
    kind: 'live',
    title: station.n,
    artist: subtitle,
    subtitle: `${country} · ${genre} · ${lang} · ${station.b} kbps`,
    coverUrl: station.f || null,
    url: station.u,
    directUrl: station.u,
    mirrors: station.a ? [station.a] : undefined,
    channelSlug: null,
    channelName: country,
    style: genre,
    description: `${country} · ${genre} · ${lang} · ${station.k} ${station.b} kbps`,
  };
}
