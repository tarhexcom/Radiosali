import React from 'react';
import type { RadioChannel } from '../types/radio';
import retroAramsh from '../assets/images/retro_aramsh_swirl_1797894116012.jpg';
import retroForeign from '../assets/images/retro_foreign_swirl_1797894116794.jpg';
import retroKdymy from '../assets/images/retro_kdymy_sunburst_1797894118569.jpg';
import retroMhmony from '../assets/images/retro_mhmony_sunburst_1797894118676.jpg';
import retroPap from '../assets/images/retro_pap_sunburst_1797894114251.jpg';
import retroSnty from '../assets/images/retro_snty_sunburst_1797894119545.jpg';
import liveAramesh from '../assets/images/live_aramesh_swirl_1797895311134.jpg';
import liveAvang from '../assets/images/live_avang_swirl_1797895309850.jpg';
import liveHarmoni from '../assets/images/live_harmoni_sunburst_1797895310797.jpg';
import liveOwj from '../assets/images/live_owj_sunburst_1797895312813.jpg';
import liveRangarang from '../assets/images/live_rangarang_sunburst_1797895307922.jpg';
import liveSarkhoshane from '../assets/images/live_sarkhoshane_sunburst_1797895312505.jpg';

export type RetroArtVariant =
  | 'turkey'
  | 'newest-foreign'
  | 'podcast'
  | 'newest-iranian'
  | 'cinema'
  | 'popular'
  | 'arabic'
  | 'rock'
  | 'mix'
  | 'aparat'
  | 'energy'
  | 'focus'
  | 'love'
  | 'food'
  | 'kids'
  | 'golchin'
  | 'occasion'
  | 'mood'
  | 'hiphop'
  | 'sarzamin';

export interface RetroBannerSpec {
  accentText: string;
  accentHex: string;
  paperHex: string;
  scrimHex: string;
  image?: string;
  variant?: RetroArtVariant;
  tagline: string;
}

const PAPER_CREAM = '#F8F0DC';
const PAPER_SAGE = '#E6ECE4';
const PAPER_PEACH = '#F8E9D8';
const INK = '#261C15';
const STICKER_CREAM = '#FBF4E4';

const RETRO_SPECS: Record<string, RetroBannerSpec> = {
  // 6 Bespoke Generated Vintage Screenprint Sunburst & Swirl Sticker Posters
  foreign: {
    image: retroForeign,
    accentText: '#23595D',
    accentHex: '#3B7F80',
    paperHex: PAPER_SAGE,
    scrimHex: '#DAE6DE',
    tagline: 'گلچین آثار بین‌المللی و ژانرهای جهانی',
  },
  pap: {
    image: retroPap,
    accentText: '#B8432E',
    accentHex: '#DF6B52',
    paperHex: PAPER_CREAM,
    scrimHex: '#F7EFE0',
    tagline: 'پاپ فارسی، هیت‌های روز و آثار پرمخاطب',
  },
  pop: {
    image: retroPap,
    accentText: '#B8432E',
    accentHex: '#DF6B52',
    paperHex: PAPER_CREAM,
    scrimHex: '#F7EFE0',
    tagline: 'پاپ ایرانی و قطعات پرشنونده',
  },
  aramsh: {
    image: retroAramsh,
    accentText: '#2D6B62',
    accentHex: '#48A596',
    paperHex: PAPER_SAGE,
    scrimHex: '#E9EFE4',
    tagline: 'ملودی‌های بی‌کلام و لحظه‌های آرام',
  },
  aramesh: {
    image: retroAramsh,
    accentText: '#2D6B62',
    accentHex: '#48A596',
    paperHex: PAPER_SAGE,
    scrimHex: '#E9EFE4',
    tagline: 'ملودی‌های بی‌کلام و لحظه‌های آرام',
  },
  kdymy: {
    image: retroKdymy,
    accentText: '#9A441A',
    accentHex: '#D97434',
    paperHex: PAPER_CREAM,
    scrimHex: '#F6EBD4',
    tagline: 'خاطره‌انگیزهای دهه‌های طلایی موسیقی',
  },
  classic: {
    image: retroKdymy,
    accentText: '#9A441A',
    accentHex: '#D97434',
    paperHex: PAPER_CREAM,
    scrimHex: '#F6EBD4',
    tagline: 'آثار ماندگار و موسیقی کلاسیک',
  },
  mhmony: {
    image: retroMhmony,
    accentText: '#B03224',
    accentHex: '#D9533B',
    paperHex: PAPER_PEACH,
    scrimHex: '#F5E4C8',
    tagline: 'قطعات شاد و ریتمیک برای دورهمی‌ها',
  },
  'snty-o-mhly': {
    image: retroSnty,
    accentText: '#1F6A64',
    accentHex: '#3B9A90',
    paperHex: PAPER_CREAM,
    scrimHex: '#F7F0DE',
    tagline: 'دستگاه‌های موسیقی اصیل و نواهای محلی',
  },
  sarzamin: {
    image: retroSnty,
    accentText: '#1F6A64',
    accentHex: '#3B9A90',
    paperHex: PAPER_CREAM,
    scrimHex: '#F7F0DE',
    tagline: 'موسیقی نواحی و اقوام ایران‌زمین',
  },
  'sarkhoshane-mast': {
    image: retroSnty,
    accentText: '#8C2D2B',
    accentHex: '#B8433B',
    paperHex: PAPER_CREAM,
    scrimHex: '#F7F0DE',
    tagline: 'نغمه‌های اصیل و سنتی ایرانی',
  },

  // 19 Matching Vintage Sunburst & Swirl Die-Cut Sticker Vector Posters
  'bhtryn-hay-trkyh': {
    variant: 'turkey',
    accentText: '#A83226',
    accentHex: '#D14B3A',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'محبوب‌ترین قطعات و ستاره‌های ترکیه',
  },
  'newest-foreign': {
    variant: 'newest-foreign',
    accentText: '#23595D',
    accentHex: '#3B7F80',
    paperHex: PAPER_SAGE,
    scrimHex: PAPER_SAGE,
    tagline: 'تازه‌ترین انتشارهای موسیقی جهان',
  },
  podcast: {
    variant: 'podcast',
    accentText: '#A64B1C',
    accentHex: '#DF7A35',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'گفت‌وگوها، داستان‌ها و پادکست‌های منتخب',
  },
  'newest-iranian-rs': {
    variant: 'newest-iranian',
    accentText: '#1F6A64',
    accentHex: '#3B9A90',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'جدیدترین آثار موسیقی روز ایران',
  },
  'fylm-o-sryal': {
    variant: 'cinema',
    accentText: '#8E3E22',
    accentHex: '#C95A36',
    paperHex: PAPER_PEACH,
    scrimHex: PAPER_PEACH,
    tagline: 'موسیقی متن ماندگار فیلم‌ها و سریال‌ها',
  },
  prtrfdar: {
    variant: 'popular',
    accentText: '#9C5C14',
    accentHex: '#E09B2F',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'پربازدیدترین و محبوب‌ترین پلی‌لیست‌ها',
  },
  arabi: {
    variant: 'arabic',
    accentText: '#8C4D16',
    accentHex: '#CC7E2B',
    paperHex: PAPER_PEACH,
    scrimHex: PAPER_PEACH,
    tagline: 'منتخب موسیقی عربی، کلاسیک و معاصر',
  },
  rak: {
    variant: 'rock',
    accentText: '#9E2A22',
    accentHex: '#CE4232',
    paperHex: PAPER_PEACH,
    scrimHex: PAPER_PEACH,
    tagline: 'انرژی گیتار الکتریک و راک ماندگار',
  },
  trkyby: {
    variant: 'mix',
    accentText: '#236661',
    accentHex: '#439E92',
    paperHex: PAPER_SAGE,
    scrimHex: PAPER_SAGE,
    tagline: 'ترکیب شنیدنی سبک‌ها و حس‌وحال‌های متنوع',
  },
  'aparat-music-hub': {
    variant: 'aparat',
    accentText: '#A62D33',
    accentHex: '#D84E4A',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'برگزیده ویدیوآهنگ‌ها و پلی‌لیست‌های آپارات',
  },
  anrzhy: {
    variant: 'energy',
    accentText: '#B0411E',
    accentHex: '#E06832',
    paperHex: PAPER_PEACH,
    scrimHex: PAPER_PEACH,
    tagline: 'قطعات پرشور برای ورزش و حرکت',
  },
  owj: {
    variant: 'energy',
    accentText: '#B0411E',
    accentHex: '#E06832',
    paperHex: PAPER_PEACH,
    scrimHex: PAPER_PEACH,
    tagline: 'ریتم‌های پرانرژی و ضرباهنگ بالا',
  },
  tmrkz: {
    variant: 'focus',
    accentText: '#265E5E',
    accentHex: '#468C8A',
    paperHex: PAPER_SAGE,
    scrimHex: PAPER_SAGE,
    tagline: 'مناسب مطالعه، کار عمیق و تمرکز روزانه',
  },
  aashk: {
    variant: 'love',
    accentText: '#9E2B3E',
    accentHex: '#CF4F5F',
    paperHex: PAPER_PEACH,
    scrimHex: PAPER_PEACH,
    tagline: 'ترانه‌های احساسی و عاشقانه ماندگار',
  },
  ghtha: {
    variant: 'food',
    accentText: '#A63A24',
    accentHex: '#D65C3A',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'موسیقی دلنشین برای آشپزی و کافه',
  },
  'kodk-o-khrdsal': {
    variant: 'kids',
    accentText: '#2B6A75',
    accentHex: '#4EA0AA',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'قصه‌ها، ترانه‌ها و دنیای شنیداری کودک',
  },
  'گلچین': {
    variant: 'golchin',
    accentText: '#2C694B',
    accentHex: '#4F9E74',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'گلچین دست‌چین‌شده بهترین آثار شنیداری',
  },
  mnasbty: {
    variant: 'occasion',
    accentText: '#6B3B6E',
    accentHex: '#9A5F94',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'ویژه‌برنامه‌ها و نواهای مناسبتی سال',
  },
  mood: {
    variant: 'mood',
    accentText: '#4F4975',
    accentHex: '#7A72A8',
    paperHex: PAPER_SAGE,
    scrimHex: PAPER_SAGE,
    tagline: 'موسیقی هماهنگ با حال‌وهوای لحظه شما',
  },
  hiphop: {
    variant: 'hiphop',
    accentText: '#5F3769',
    accentHex: '#8E5A94',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'بیت، ریتم و مجموعه منتخب هیپ‌هاپ',
  },
  avang: {
    variant: 'mix',
    accentText: '#23595D',
    accentHex: '#489E94',
    paperHex: PAPER_SAGE,
    scrimHex: PAPER_SAGE,
    tagline: 'تلفیقی، آلترناتیو و صداهای مدرن',
  },
};

const FALLBACK_VARIANTS: RetroArtVariant[] = [
  'mix',
  'popular',
  'mood',
  'newest-iranian',
  'focus',
  'golchin',
  'energy',
];

const FALLBACK_ACCENTS = ['#236661', '#A64B1C', '#9E2B3E', '#9C5C14', '#5F3769', '#23595D'];

function hashSlug(str: string): number {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return Math.abs(h);
}

const RETRO_LIVE_SPECS: Record<string, RetroBannerSpec> = {
  pop: {
    image: liveRangarang,
    accentText: '#B8432E',
    accentHex: '#DF6B52',
    paperHex: PAPER_CREAM,
    scrimHex: '#F7EFE0',
    tagline: 'آثار پاپ و موسیقی‌هایی که همه دوست داریم',
  },
  avang: {
    image: liveAvang,
    accentText: '#23595D',
    accentHex: '#3B7F80',
    paperHex: PAPER_SAGE,
    scrimHex: '#CBE0DA',
    tagline: 'آثار تلفیقی، راک، بلوز و جاز ایرانی',
  },
  classic: {
    image: liveHarmoni,
    accentText: '#9A441A',
    accentHex: '#D97434',
    paperHex: PAPER_CREAM,
    scrimHex: '#F6EBD4',
    tagline: 'موسیقی کلاسیک ایرانی و غربی',
  },
  aramesh: {
    image: liveAramesh,
    accentText: '#2D6B62',
    accentHex: '#48A596',
    paperHex: PAPER_SAGE,
    scrimHex: '#E0ECE4',
    tagline: 'ملودی‌های آرام و تک‌نوازی',
  },
  owj: {
    image: liveOwj,
    accentText: '#B03224',
    accentHex: '#D9533B',
    paperHex: PAPER_PEACH,
    scrimHex: '#F6EBD0',
    tagline: 'آهنگ‌های پرانرژی و ریتمیک',
  },
  'sarkhoshane-mast': {
    image: liveSarkhoshane,
    accentText: '#8C2D2B',
    accentHex: '#B8433B',
    paperHex: PAPER_CREAM,
    scrimHex: '#F5EEDB',
    tagline: 'موسیقی سنتی و فاخر ایرانی',
  },
  sarzamin: {
    variant: 'sarzamin',
    accentText: '#9E4224',
    accentHex: '#CC6235',
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: 'موسیقی نواحی و قومیت‌های ایران',
  },
};

export function isParentPlaylist(channel: Partial<RadioChannel>): boolean {
  return !channel.parent_id && !channel.parent_slug;
}

export function getRetroBannerSpec(
  channel: Partial<RadioChannel>,
  isLive = false
): RetroBannerSpec {
  const slug = (channel.slug || '').trim().toLowerCase();
  const rawSlug = (channel.slug || '').trim();
  if (isLive && RETRO_LIVE_SPECS[slug]) return RETRO_LIVE_SPECS[slug];
  if (RETRO_SPECS[slug]) return RETRO_SPECS[slug];
  if (RETRO_SPECS[rawSlug]) return RETRO_SPECS[rawSlug];

  const parentSlug = (channel.parent_slug || '').trim().toLowerCase();
  if (parentSlug && RETRO_SPECS[parentSlug]) {
    return {
      ...RETRO_SPECS[parentSlug],
      tagline: channel.description || channel.style || RETRO_SPECS[parentSlug].tagline,
    };
  }

  const seed = hashSlug(`${rawSlug}-${channel.name || ''}`);
  const accent = FALLBACK_ACCENTS[seed % FALLBACK_ACCENTS.length];
  return {
    variant: FALLBACK_VARIANTS[seed % FALLBACK_VARIANTS.length],
    accentText: accent,
    accentHex: accent,
    paperHex: PAPER_CREAM,
    scrimHex: PAPER_CREAM,
    tagline: channel.description || channel.style || 'پلی‌لیست اختصاصی radiosali',
  };
}

/** Build radial sunburst wedge paths emanating from (cx, cy) */
function buildSunburstWedges(cx: number, cy: number, rayCount: number, radius = 780) {
  const step = (Math.PI * 2) / rayCount;
  const wedges: string[] = [];
  for (let i = 0; i < rayCount; i++) {
    const a1 = i * step;
    const a2 = a1 + step * 0.5;
    const x1 = cx + Math.cos(a1) * radius;
    const y1 = cy + Math.sin(a1) * radius;
    const x2 = cx + Math.cos(a2) * radius;
    const y2 = cy + Math.sin(a2) * radius;
    wedges.push(`M ${cx.toFixed(1)} ${cy.toFixed(1)} L ${x1.toFixed(1)} ${y1.toFixed(1)} L ${x2.toFixed(1)} ${y2.toFixed(1)} Z`);
  }
  return wedges;
}

/** Build smooth curved retro swirling spiral ray paths emanating from (cx, cy) */
function buildSwirlRays(cx: number, cy: number, rayCount: number, radius = 760, twist = 1.05) {
  const step = (Math.PI * 2) / rayCount;
  const wedges: string[] = [];
  const segs = 10;
  for (let i = 0; i < rayCount; i++) {
    const baseA = i * step;
    const half = step * 0.48;
    const ptsOut: string[] = [];
    const ptsBack: string[] = [];
    for (let s = 0; s <= segs; s++) {
      const t = s / segs;
      const r = t * radius;
      const ang1 = baseA + t * t * twist;
      const ang2 = baseA + half + t * t * twist;
      ptsOut.push(`${(cx + Math.cos(ang1) * r).toFixed(1)},${(cy + Math.sin(ang1) * r).toFixed(1)}`);
      ptsBack.unshift(`${(cx + Math.cos(ang2) * r).toFixed(1)},${(cy + Math.sin(ang2) * r).toFixed(1)}`);
    }
    wedges.push(`M ${ptsOut.join(' L ')} L ${ptsBack.join(' L ')} Z`);
  }
  return wedges;
}

const RetroBackdrop: React.FC<{
  base: string;
  colors: string[];
  mode?: 'sunburst' | 'swirl';
  cx?: number;
  cy?: number;
  rays?: number;
}> = ({ base, colors, mode = 'sunburst', cx = 165, cy = 180, rays = 18 }) => {
  const paths =
    mode === 'swirl'
      ? buildSwirlRays(cx, cy, rays, 760, 0.95)
      : buildSunburstWedges(cx, cy, rays, 780);

  return (
    <g>
      <rect width="640" height="360" fill={base} />
      {paths.map((d, i) => (
        <path key={i} d={d} fill={colors[i % colors.length]} opacity={mode === 'swirl' ? 0.52 : 0.46} />
      ))}
      {/* Subtle vintage print grain & worn distress specks */}
      <g fill={INK} opacity="0.065">
        <circle cx="38" cy="44" r="1.4" />
        <circle cx="96" cy="24" r="1.1" />
        <circle cx="192" cy="36" r="1.3" />
        <circle cx="288" cy="72" r="1.2" />
        <circle cx="368" cy="48" r="1.4" />
        <circle cx="446" cy="94" r="1.1" />
        <circle cx="534" cy="64" r="1.5" />
        <circle cx="602" cy="128" r="1.2" />
        <circle cx="54" cy="304" r="1.5" />
        <circle cx="148" cy="332" r="1.2" />
        <circle cx="242" cy="296" r="1.3" />
        <circle cx="326" cy="318" r="1.4" />
        <circle cx="418" cy="274" r="1.1" />
        <circle cx="508" cy="306" r="1.3" />
        <circle cx="586" cy="264" r="1.4" />
      </g>
      <g fill={STICKER_CREAM} opacity="0.45">
        <circle cx="72" cy="92" r="1.8" />
        <circle cx="218" cy="126" r="1.5" />
        <circle cx="312" cy="184" r="1.6" />
        <circle cx="404" cy="152" r="1.4" />
        <circle cx="492" cy="212" r="1.8" />
        <circle cx="136" cy="268" r="1.5" />
        <circle cx="272" cy="236" r="1.7" />
        <circle cx="562" cy="176" r="1.4" />
      </g>
    </g>
  );
};

/** 4-point vintage retro sparkle star */
const Sparkle: React.FC<{ cx: number; cy: number; r: number; fill: string }> = ({ cx, cy, r, fill }) => {
  const ir = r * 0.28;
  const d = `M ${cx} ${cy - r} Q ${cx + ir} ${cy - ir} ${cx + r} ${cy} Q ${cx + ir} ${cy + ir} ${cx} ${cy + r} Q ${cx - ir} ${cy + ir} ${cx - r} ${cy} Q ${cx - ir} ${cy - ir} ${cx} ${cy - r} Z`;
  return (
    <path
      d={d}
      fill={fill}
      stroke={INK}
      strokeWidth="3.5"
      strokeLinejoin="round"
    />
  );
};

/** Reusable die-cut sticker wrapper: draws espresso shadow, thick cream cutout, then crisp inked artwork */
const StickerBadge: React.FC<{
  children: React.ReactNode;
  transform?: string;
}> = ({ children, transform }) => (
  <g transform={transform}>
    {/* Hard vintage screenprint shadow */}
    <g
      transform="translate(9, 10)"
      fill={INK}
      stroke={INK}
      strokeWidth="20"
      strokeLinejoin="round"
      strokeLinecap="round"
      opacity="0.92"
    >
      {children}
    </g>
    {/* Thick off-white die-cut sticker border */}
    <g
      fill={STICKER_CREAM}
      stroke={STICKER_CREAM}
      strokeWidth="20"
      strokeLinejoin="round"
      strokeLinecap="round"
    >
      {children}
    </g>
    {/* Crisp inked illustration */}
    <g strokeLinejoin="round" strokeLinecap="round">
      {children}
    </g>
  </g>
);

const RetroSvgArtwork: React.FC<{ variant: RetroArtVariant }> = ({ variant }) => {
  const backdrop = (() => {
    switch (variant) {
      case 'turkey':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#E27C5E', '#EBB85B', '#72ABA2']} mode="sunburst" rays={16} />;
      case 'newest-foreign':
        return <RetroBackdrop base={PAPER_SAGE} colors={['#5B9695', '#82B3AB']} mode="swirl" rays={16} />;
      case 'podcast':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#EBA44D', '#DF7B57', '#6CA9A0']} mode="sunburst" rays={18} />;
      case 'newest-iranian':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#5CA89C', '#E8AE4C', '#DF785A']} mode="sunburst" rays={18} />;
      case 'cinema':
        return <RetroBackdrop base={PAPER_PEACH} colors={['#DF714B', '#E8A847']} mode="sunburst" rays={20} />;
      case 'popular':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#EEB647', '#E27E5B', '#73ABA2']} mode="sunburst" rays={18} />;
      case 'arabic':
        return <RetroBackdrop base={PAPER_PEACH} colors={['#DE963B', '#CA6B3E']} mode="sunburst" rays={16} />;
      case 'rock':
        return <RetroBackdrop base={PAPER_PEACH} colors={['#D84E3B', '#E58A3C']} mode="sunburst" rays={22} />;
      case 'mix':
        return <RetroBackdrop base={PAPER_SAGE} colors={['#5AA59A', '#E6AD4F', '#DD745C']} mode="swirl" rays={18} />;
      case 'aparat':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#DE6358', '#EBB24F', '#72ABA2']} mode="sunburst" rays={16} />;
      case 'energy':
        return <RetroBackdrop base={PAPER_PEACH} colors={['#E36835', '#F0B642']} mode="sunburst" rays={20} />;
      case 'focus':
        return <RetroBackdrop base={PAPER_SAGE} colors={['#5C9B97', '#94BCB0']} mode="swirl" rays={14} />;
      case 'love':
        return <RetroBackdrop base={PAPER_PEACH} colors={['#DF6B72', '#ECA25D']} mode="sunburst" rays={16} />;
      case 'food':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#DF734B', '#EAB552', '#7DB08D']} mode="sunburst" rays={16} />;
      case 'kids':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#6BB4BF', '#F0BD4C', '#E6837A']} mode="sunburst" rays={16} />;
      case 'golchin':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#68AD89', '#EAB74E', '#E07B68']} mode="sunburst" rays={16} />;
      case 'occasion':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#9D78AD', '#EBB24E', '#DF7569']} mode="swirl" rays={16} />;
      case 'mood':
        return <RetroBackdrop base={PAPER_SAGE} colors={['#7C76AD', '#5AA8A3']} mode="swirl" rays={16} />;
      case 'hiphop':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#916199', '#E8A543', '#5AA69D']} mode="sunburst" rays={18} />;
      case 'sarzamin':
        return <RetroBackdrop base={PAPER_CREAM} colors={['#D46F43', '#EBB34E', '#4CA398']} mode="sunburst" rays={16} />;
    }
  })();

  return (
    <svg
      viewBox="0 0 640 360"
      preserveAspectRatio="xMinYMid slice"
      className="w-full h-full block overflow-hidden select-none pointer-events-none"
      aria-hidden="true"
    >
      {backdrop}

      {variant === 'turkey' && (
        <g>
          <StickerBadge transform="translate(8, -2)">
            {/* Stylized Turkish tea tulip glass + crescent & star */}
            <path
              d="M112 96 C92 146 116 184 102 246 C98 266 116 280 156 280 C196 280 214 266 210 246 C196 184 220 146 200 96 Z"
              fill="#D14B3A"
              stroke={INK}
              strokeWidth="6"
            />
            <path
              d="M116 112 L196 112 L192 134 L120 134 Z"
              fill={STICKER_CREAM}
              stroke={INK}
              strokeWidth="5"
            />
            <ellipse cx="156" cy="278" rx="76" ry="20" fill="#4BA89B" stroke={INK} strokeWidth="6" />
            <path
              d="M226 118 A42 42 0 1 0 226 186 A33 33 0 1 1 226 118 Z"
              fill="#F0B642"
              stroke={INK}
              strokeWidth="5"
            />
            <path
              d="M156 170 C142 188 148 214 156 226 C164 214 170 188 156 170 Z"
              fill="#F0B642"
              stroke={INK}
              strokeWidth="4"
            />
          </StickerBadge>
          <Sparkle cx={72} cy={126} r={16} fill="#F0B642" />
          <Sparkle cx={264} cy={88} r={13} fill="#D14B3A" />
        </g>
      )}

      {variant === 'newest-foreign' && (
        <g>
          <StickerBadge transform="rotate(-6 164 180)">
            {/* Classic retro turntable globe with musical wing */}
            <circle cx="156" cy="176" r="88" fill="#469A96" stroke={INK} strokeWidth="6" />
            <ellipse cx="156" cy="176" rx="38" ry="88" fill="none" stroke={INK} strokeWidth="5" />
            <line x1="68" y1="176" x2="244" y2="176" stroke={INK} strokeWidth="5" />
            <path d="M52 214 C96 144 214 114 274 148" fill="none" stroke="#F0B642" strokeWidth="18" />
            <path d="M52 214 C96 144 214 114 274 148" fill="none" stroke={INK} strokeWidth="5" />
            <circle cx="242" cy="108" r="30" fill="#DF6B52" stroke={INK} strokeWidth="6" />
            <circle cx="242" cy="108" r="10" fill={STICKER_CREAM} stroke={INK} strokeWidth="4" />
          </StickerBadge>
          <Sparkle cx={66} cy={92} r={17} fill="#F0B642" />
          <Sparkle cx={278} cy={246} r={14} fill="#DF6B52" />
        </g>
      )}

      {variant === 'podcast' && (
        <g>
          <StickerBadge>
            {/* Vintage chrome studio condenser microphone */}
            <path
              d="M98 166 C98 232 222 232 222 166"
              fill="none"
              stroke="#DF6B52"
              strokeWidth="16"
            />
            <path
              d="M98 166 C98 232 222 232 222 166"
              fill="none"
              stroke={INK}
              strokeWidth="5"
            />
            <rect x="150" y="218" width="20" height="58" rx="6" fill="#4FA89A" stroke={INK} strokeWidth="6" />
            <ellipse cx="160" cy="278" rx="54" ry="18" fill="#E8A838" stroke={INK} strokeWidth="6" />
            <rect x="118" y="64" width="84" height="128" rx="42" fill={STICKER_CREAM} stroke={INK} strokeWidth="6" />
            <path d="M126 98 L194 98 M124 118 L196 118 M124 138 L196 138 M126 158 L194 158" stroke={INK} strokeWidth="5" />
            <circle cx="160" cy="172" r="9" fill="#DF6B52" stroke={INK} strokeWidth="4" />
          </StickerBadge>
          <Sparkle cx={72} cy={112} r={15} fill="#4FA89A" />
          <Sparkle cx={256} cy={104} r={18} fill="#F0B642" />
        </g>
      )}

      {variant === 'newest-iranian' && (
        <g>
          <StickerBadge transform="rotate(-4 162 184)">
            {/* Rising retro sun behind vinyl disc & equalizer bars */}
            <circle cx="162" cy="196" r="88" fill="#E8A838" stroke={INK} strokeWidth="6" />
            <circle cx="162" cy="196" r="56" fill="#DF6B52" stroke={INK} strokeWidth="5" />
            <rect x="88" y="132" width="24" height="114" rx="10" fill="#4FA89A" stroke={INK} strokeWidth="5" />
            <rect x="124" y="88" width="24" height="158" rx="10" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <rect x="160" y="114" width="24" height="132" rx="10" fill="#4FA89A" stroke={INK} strokeWidth="5" />
            <rect x="196" y="148" width="24" height="98" rx="10" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <path d="M58 248 L266 248" stroke={INK} strokeWidth="8" />
          </StickerBadge>
          <Sparkle cx={258} cy={88} r={18} fill="#F0B642" />
          <Sparkle cx={66} cy={106} r={13} fill="#DF6B52" />
        </g>
      )}

      {variant === 'cinema' && (
        <g>
          <StickerBadge transform="rotate(-8 164 180)">
            {/* Vintage movie clapperboard & film reel */}
            <circle cx="218" cy="116" r="56" fill="#E8A838" stroke={INK} strokeWidth="6" />
            <circle cx="218" cy="116" r="14" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <circle cx="218" cy="86" r="10" fill={INK} />
            <circle cx="218" cy="146" r="10" fill={INK} />
            <circle cx="188" cy="116" r="10" fill={INK} />
            <circle cx="248" cy="116" r="10" fill={INK} />
            <rect x="66" y="138" width="176" height="132" rx="14" fill="#3B6E8C" stroke={INK} strokeWidth="6" />
            <rect x="66" y="138" width="176" height="36" rx="8" fill={STICKER_CREAM} stroke={INK} strokeWidth="6" />
            <polygon points="88,138 112,138 98,174 74,174" fill={INK} />
            <polygon points="134,138 158,138 144,174 120,174" fill={INK} />
            <polygon points="180,138 204,138 190,174 166,174" fill={INK} />
            <polygon points="134,196 184,222 134,248" fill="#F0B642" stroke={INK} strokeWidth="5" />
          </StickerBadge>
          <Sparkle cx={74} cy={88} r={16} fill="#F0B642" />
        </g>
      )}

      {variant === 'popular' && (
        <g>
          <StickerBadge>
            {/* Retro golden vinyl jukebox star & trophy starburst */}
            <circle cx="158" cy="182" r="88" fill="#DF6B52" stroke={INK} strokeWidth="6" />
            <polygon
              points="158,76 184,142 254,146 200,192 218,260 158,222 98,260 116,192 62,146 132,142"
              fill="#F0B642"
              stroke={INK}
              strokeWidth="6"
            />
            <circle cx="158" cy="176" r="28" fill="#4FA89A" stroke={INK} strokeWidth="5" />
            <circle cx="158" cy="176" r="9" fill={STICKER_CREAM} stroke={INK} strokeWidth="4" />
          </StickerBadge>
          <Sparkle cx={66} cy={92} r={15} fill="#4FA89A" />
          <Sparkle cx={268} cy={96} r={17} fill="#F0B642" />
        </g>
      )}

      {variant === 'arabic' && (
        <g>
          <StickerBadge transform="rotate(-14 162 182)">
            {/* Classic retro Oud pear-shaped lute & crescent sun */}
            <circle cx="158" cy="178" r="84" fill="#E8A838" stroke={INK} strokeWidth="6" />
            <ellipse cx="144" cy="204" rx="56" ry="66" fill="#C95A36" stroke={INK} strokeWidth="6" />
            <rect x="134" y="64" width="20" height="90" rx="6" fill={STICKER_CREAM} stroke={INK} strokeWidth="6" />
            <path d="M134 64 L112 48 L112 72 L134 80 Z" fill="#4FA89A" stroke={INK} strokeWidth="5" />
            <circle cx="144" cy="196" r="18" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <circle cx="144" cy="196" r="7" fill={INK} />
            <rect x="122" y="232" width="44" height="12" rx="4" fill={INK} />
          </StickerBadge>
          <Sparkle cx={256} cy={104} r={17} fill="#4FA89A" />
          <Sparkle cx={64} cy={126} r={14} fill="#F0B642" />
        </g>
      )}

      {variant === 'rock' && (
        <g>
          <StickerBadge transform="rotate(-8 162 180)">
            {/* Vintage electric guitar body + comic lightning bolt */}
            <path
              d="M98 110 C68 134 74 176 92 198 C72 228 84 278 136 278 C188 278 206 232 182 196 C198 174 200 132 170 112 L154 148 L118 148 Z"
              fill="#CE4232"
              stroke={INK}
              strokeWidth="6"
            />
            <rect x="126" y="42" width="22" height="126" rx="6" fill={STICKER_CREAM} stroke={INK} strokeWidth="6" />
            <circle cx="137" cy="212" r="22" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <polygon
              points="212,48 158,176 208,176 172,292 278,150 226,150 274,48"
              fill="#F0B642"
              stroke={INK}
              strokeWidth="6"
            />
          </StickerBadge>
          <Sparkle cx={62} cy={88} r={15} fill="#F0B642" />
        </g>
      )}

      {variant === 'mix' && (
        <g>
          <StickerBadge transform="rotate(-6 164 180)">
            {/* Retro stacked colorful vinyl discs & musical note emblem */}
            <circle cx="126" cy="184" r="68" fill="#4FA89A" stroke={INK} strokeWidth="6" />
            <circle cx="126" cy="184" r="24" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <circle cx="198" cy="166" r="72" fill="#DF6B52" stroke={INK} strokeWidth="6" />
            <circle cx="198" cy="166" r="26" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <circle cx="198" cy="166" r="9" fill={INK} />
            <path d="M168 118 L168 206 C158 200 144 206 144 218 C144 230 162 234 176 226 L176 138 L224 126 L224 196 C214 190 200 196 200 208 C200 220 218 224 232 216 L232 104 Z" fill="#F0B642" stroke={INK} strokeWidth="5" />
          </StickerBadge>
          <Sparkle cx={66} cy={96} r={16} fill="#F0B642" />
          <Sparkle cx={274} cy={92} r={14} fill="#4FA89A" />
        </g>
      )}

      {variant === 'aparat' && (
        <g>
          <StickerBadge transform="rotate(-5 162 182)">
            {/* Classic 1960s retro TV set with bunny-ear antennas & play triangle */}
            <line x1="126" y1="96" x2="88" y2="42" stroke={INK} strokeWidth="7" />
            <line x1="194" y1="96" x2="234" y2="42" stroke={INK} strokeWidth="7" />
            <circle cx="88" cy="42" r="9" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <circle cx="234" cy="42" r="9" fill="#DF6B52" stroke={INK} strokeWidth="5" />
            <rect x="64" y="96" width="196" height="156" rx="28" fill="#4FA89A" stroke={INK} strokeWidth="6" />
            <rect x="84" y="116" width="122" height="116" rx="18" fill={STICKER_CREAM} stroke={INK} strokeWidth="6" />
            <polygon points="126,144 178,174 126,204" fill="#D84E4A" stroke={INK} strokeWidth="5" />
            <circle cx="232" cy="146" r="14" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <circle cx="232" cy="192" r="14" fill="#DF6B52" stroke={INK} strokeWidth="5" />
          </StickerBadge>
          <Sparkle cx={276} cy={88} r={16} fill="#F0B642" />
        </g>
      )}

      {variant === 'energy' && (
        <g>
          <StickerBadge transform="rotate(-6 160 180)">
            {/* Bold retro sneaker/wing lightning burst */}
            <circle cx="158" cy="180" r="88" fill="#4FA89A" stroke={INK} strokeWidth="6" />
            <polygon
              points="182,56 96,192 158,192 126,304 242,158 176,158"
              fill="#F0B642"
              stroke={INK}
              strokeWidth="6"
            />
            <circle cx="90" cy="116" r="20" fill="#DF6B52" stroke={INK} strokeWidth="5" />
          </StickerBadge>
          <Sparkle cx={264} cy={104} r={19} fill="#F0B642" />
          <Sparkle cx={64} cy={246} r={15} fill="#DF6B52" />
        </g>
      )}

      {variant === 'focus' && (
        <g>
          <StickerBadge>
            {/* Vintage studio headphones around a glowing warm compass/target sun */}
            <circle cx="160" cy="184" r="82" fill="#E8A838" stroke={INK} strokeWidth="6" />
            <circle cx="160" cy="184" r="46" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <circle cx="160" cy="184" r="18" fill="#468C8A" stroke={INK} strokeWidth="5" />
            <path d="M78 184 A82 82 0 0 1 242 184" fill="none" stroke="#365D66" strokeWidth="18" />
            <path d="M78 184 A82 82 0 0 1 242 184" fill="none" stroke={INK} strokeWidth="5" />
            <rect x="58" y="160" width="32" height="66" rx="14" fill="#DF6B52" stroke={INK} strokeWidth="6" />
            <rect x="230" y="160" width="32" height="66" rx="14" fill="#DF6B52" stroke={INK} strokeWidth="6" />
          </StickerBadge>
          <Sparkle cx={68} cy={88} r={14} fill="#F0B642" />
          <Sparkle cx={262} cy={92} r={16} fill="#4FA89A" />
        </g>
      )}

      {variant === 'love' && (
        <g>
          <StickerBadge transform="rotate(-7 162 182)">
            {/* Classic retro inked heart with golden arrow & sparkling bloom */}
            <path
              d="M162 274 C76 220 56 156 84 114 C104 82 146 86 162 122 C178 86 220 82 240 114 C268 156 248 220 162 274 Z"
              fill="#CF4F5F"
              stroke={INK}
              strokeWidth="6"
            />
            <line x1="68" y1="226" x2="254" y2="122" stroke="#F0B642" strokeWidth="14" />
            <line x1="68" y1="226" x2="254" y2="122" stroke={INK} strokeWidth="4" />
            <polygon points="264,116 232,118 248,144" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <circle cx="122" cy="144" r="14" fill={STICKER_CREAM} stroke="none" opacity="0.72" />
          </StickerBadge>
          <Sparkle cx={258} cy={84} r={16} fill="#F0B642" />
          <Sparkle cx={66} cy={96} r={14} fill="#4FA89A" />
        </g>
      )}

      {variant === 'food' && (
        <g>
          <StickerBadge>
            {/* Retro diner steaming coffee cup & vinyl saucer */}
            <path d="M126 112 Q142 84 126 60" fill="none" stroke="#4FA89A" strokeWidth="10" />
            <path d="M164 104 Q180 76 164 52" fill="none" stroke="#DF6B52" strokeWidth="10" />
            <path d="M202 112 Q218 84 202 60" fill="none" stroke="#E8A838" strokeWidth="10" />
            <path d="M222 152 C264 152 264 214 218 214" fill="none" stroke="#E8A838" strokeWidth="16" />
            <path d="M222 152 C264 152 264 214 218 214" fill="none" stroke={INK} strokeWidth="5" />
            <path d="M96 132 L226 132 L212 246 C210 260 196 268 161 268 C126 268 112 260 110 246 Z" fill="#D65C3A" stroke={INK} strokeWidth="6" />
            <rect x="106" y="168" width="110" height="32" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <ellipse cx="161" cy="272" rx="88" ry="20" fill="#4FA89A" stroke={INK} strokeWidth="6" />
          </StickerBadge>
          <Sparkle cx={72} cy={126} r={14} fill="#F0B642" />
        </g>
      )}

      {variant === 'kids' && (
        <g>
          <StickerBadge>
            {/* Cheerful retro rainbow & floating balloon stars */}
            <path d="M62 248 A98 98 0 0 1 258 248" fill="none" stroke="#DF6B52" strokeWidth="26" />
            <path d="M88 248 A72 72 0 0 1 232 248" fill="none" stroke="#F0B642" strokeWidth="24" />
            <path d="M114 248 A46 46 0 0 1 206 248" fill="none" stroke="#4FA89A" strokeWidth="22" />
            <path d="M62 248 A98 98 0 0 1 258 248" fill="none" stroke={INK} strokeWidth="5" />
            <circle cx="88" cy="252" r="30" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <circle cx="232" cy="252" r="30" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <circle cx="114" cy="108" r="24" fill="#F0B642" stroke={INK} strokeWidth="5" />
          </StickerBadge>
          <Sparkle cx={244} cy={92} r={18} fill="#DF6B52" />
          <Sparkle cx={66} cy={112} r={14} fill="#4FA89A" />
        </g>
      )}

      {variant === 'golchin' && (
        <g>
          <StickerBadge>
            {/* Retro botanical flower bouquet in coral, mustard & turquoise */}
            <line x1="160" y1="286" x2="160" y2="128" stroke="#2C694B" strokeWidth="14" />
            <line x1="160" y1="242" x2="98" y2="168" stroke="#2C694B" strokeWidth="12" />
            <line x1="160" y1="234" x2="226" y2="162" stroke="#2C694B" strokeWidth="12" />
            <circle cx="160" cy="108" r="44" fill="#DF6B52" stroke={INK} strokeWidth="6" />
            <circle cx="160" cy="108" r="17" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <circle cx="96" cy="158" r="36" fill="#4FA89A" stroke={INK} strokeWidth="6" />
            <circle cx="96" cy="158" r="14" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <circle cx="226" cy="154" r="38" fill="#F0B642" stroke={INK} strokeWidth="6" />
            <circle cx="226" cy="154" r="14" fill="#DF6B52" stroke={INK} strokeWidth="5" />
            <ellipse cx="122" cy="264" rx="34" ry="15" transform="rotate(-24 122 264)" fill="#4F9E74" stroke={INK} strokeWidth="5" />
            <ellipse cx="198" cy="266" rx="34" ry="15" transform="rotate(24 198 266)" fill="#4F9E74" stroke={INK} strokeWidth="5" />
          </StickerBadge>
          <Sparkle cx={268} cy={88} r={14} fill="#F0B642" />
        </g>
      )}

      {variant === 'occasion' && (
        <g>
          <StickerBadge transform="rotate(-6 162 182)">
            {/* Festive vintage lantern & pennant celebration badge */}
            <polygon points="160,64 234,174 160,286 86,174" fill="#8E5A94" stroke={INK} strokeWidth="6" />
            <polygon points="160,96 208,174 160,254 112,174" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <circle cx="160" cy="174" r="28" fill="#DF6B52" stroke={INK} strokeWidth="5" />
            <circle cx="160" cy="174" r="10" fill={STICKER_CREAM} stroke={INK} strokeWidth="4" />
            <line x1="160" y1="36" x2="160" y2="66" stroke={INK} strokeWidth="7" />
          </StickerBadge>
          <Sparkle cx={72} cy={112} r={17} fill="#F0B642" />
          <Sparkle cx={260} cy={104} r={15} fill="#4FA89A" />
          <Sparkle cx={246} cy={258} r={14} fill="#DF6B52" />
        </g>
      )}

      {variant === 'mood' && (
        <g>
          <StickerBadge>
            {/* Dreamy retro crescent moon, wavy clouds & golden sun */}
            <circle cx="176" cy="166" r="82" fill="#E8A838" stroke={INK} strokeWidth="6" />
            <path
              d="M196 98 A68 68 0 1 0 196 234 A50 50 0 1 1 196 98 Z"
              fill="#7A72A8"
              stroke={INK}
              strokeWidth="6"
            />
            <path
              d="M66 244 C66 220 96 210 112 224 C126 196 176 196 192 226 C214 218 242 232 236 254 C232 268 74 268 66 244 Z"
              fill={STICKER_CREAM}
              stroke={INK}
              strokeWidth="6"
            />
          </StickerBadge>
          <Sparkle cx={256} cy={98} r={18} fill="#F0B642" />
          <Sparkle cx={78} cy={102} r={14} fill="#4FA89A" />
        </g>
      )}

      {variant === 'hiphop' && (
        <g>
          <StickerBadge transform="rotate(-6 162 184)">
            {/* Classic 1980s retro boombox stereo */}
            <path d="M112 112 L112 76 L212 76 L212 112" fill="none" stroke="#8E5A94" strokeWidth="14" />
            <path d="M112 112 L112 76 L212 76 L212 112" fill="none" stroke={INK} strokeWidth="5" />
            <rect x="46" y="114" width="232" height="148" rx="18" fill="#469A96" stroke={INK} strokeWidth="6" />
            <circle cx="102" cy="194" r="42" fill={STICKER_CREAM} stroke={INK} strokeWidth="6" />
            <circle cx="102" cy="194" r="22" fill="#E8A838" stroke={INK} strokeWidth="5" />
            <circle cx="102" cy="194" r="8" fill={INK} />
            <circle cx="222" cy="194" r="42" fill={STICKER_CREAM} stroke={INK} strokeWidth="6" />
            <circle cx="222" cy="194" r="22" fill="#DF6B52" stroke={INK} strokeWidth="5" />
            <circle cx="222" cy="194" r="8" fill={INK} />
            <rect x="148" y="132" width="28" height="24" rx="4" fill="#F0B642" stroke={INK} strokeWidth="4" />
            <rect x="142" y="182" width="40" height="44" rx="6" fill={INK} />
            <rect x="150" y="192" width="24" height="12" rx="3" fill={STICKER_CREAM} />
          </StickerBadge>
          <Sparkle cx={66} cy={78} r={16} fill="#F0B642" />
          <Sparkle cx={268} cy={84} r={14} fill="#DF6B52" />
        </g>
      )}

      {variant === 'sarzamin' && (
        <g>
          <StickerBadge transform="rotate(-6 162 182)">
            {/* Traditional Iranian daf frame drum + colorful kilim diamond motif */}
            <circle cx="162" cy="182" r="96" fill="#CC6235" stroke={INK} strokeWidth="6" />
            <circle cx="162" cy="182" r="76" fill={STICKER_CREAM} stroke={INK} strokeWidth="5" />
            <polygon points="162,118 220,182 162,246 104,182" fill="#4CA398" stroke={INK} strokeWidth="5" />
            <polygon points="162,140 198,182 162,224 126,182" fill="#F0B642" stroke={INK} strokeWidth="5" />
            <polygon points="162,162 178,182 162,202 146,182" fill="#B83B33" stroke={INK} strokeWidth="4" />
            {/* Small bronze jingle rings around the daf rim */}
            <circle cx="162" cy="96" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
            <circle cx="222" cy="122" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
            <circle cx="248" cy="182" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
            <circle cx="222" cy="242" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
            <circle cx="162" cy="268" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
            <circle cx="102" cy="242" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
            <circle cx="76" cy="182" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
            <circle cx="102" cy="122" r="8" fill="#F0B642" stroke={INK} strokeWidth="3.5" />
          </StickerBadge>
          <Sparkle cx={66} cy={88} r={16} fill="#F0B642" />
          <Sparkle cx={268} cy={92} r={15} fill="#4CA398" />
        </g>
      )}
    </svg>
  );
};

export const RetroBannerVisual: React.FC<{
  channel: Partial<RadioChannel>;
  isLive?: boolean;
  className?: string;
}> = ({ channel, isLive = false, className = '' }) => {
  const spec = getRetroBannerSpec(channel, isLive);
  if (spec.image) {
    return (
      <img
        src={spec.image}
        alt=""
        loading="lazy"
        decoding="async"
        className={`w-full h-full object-cover object-left select-none pointer-events-none ${className}`}
      />
    );
  }
  return <RetroSvgArtwork variant={spec.variant || 'mix'} />;
};
