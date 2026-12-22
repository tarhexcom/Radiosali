import React, { useEffect, useRef, useState } from 'react';
import { ChevronDown, ChevronLeft, ChevronUp, Clock3, FolderKanban, Loader2, Pause, Play, Radio, Shuffle } from 'lucide-react';
import type { RadioChannel } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';
import { Artwork } from './Artwork';
import { getRetroBannerSpec, isParentPlaylist, RetroBannerVisual } from './RetroBannerArt';

type MotifKind = 'waves' | 'vinyl' | 'horizon' | 'rosette' | 'kinetics' | 'lattice' | 'prisms';

interface ChannelTheme {
  gradient: string;
  accentHex: string;
  accentSoft: string;
  motif: MotifKind;
  tagline: string;
}

const SPECIFIC_CHANNEL_THEMES: Record<string, ChannelTheme> = {
  pop: {
    gradient: 'from-[#3A1629] via-[#1C1427] to-[#0B0D11]',
    accentHex: '#F59E0B',
    accentSoft: 'text-amber-300',
    motif: 'waves',
    tagline: 'کانال رنگارنگ · پاپ ایرانی و قطعات پرشنونده',
  },
  avang: {
    gradient: 'from-[#112A2E] via-[#121C24] to-[#0B0D11]',
    accentHex: '#2DD4BF',
    accentSoft: 'text-teal-300',
    motif: 'prisms',
    tagline: 'کانال آونگ · تلفیقی، آلترناتیو و صداهای مدرن',
  },
  classic: {
    gradient: 'from-[#2A2118] via-[#18161A] to-[#0B0D11]',
    accentHex: '#EAB308',
    accentSoft: 'text-yellow-300',
    motif: 'vinyl',
    tagline: 'کانال هارمونی · آثار ماندگار و موسیقی کلاسیک',
  },
  aramesh: {
    gradient: 'from-[#122238] via-[#101827] to-[#0B0D11]',
    accentHex: '#38BDF8',
    accentSoft: 'text-sky-300',
    motif: 'horizon',
    tagline: 'کانال آرامش · ملودی‌های بی‌کلام و لحظه‌های آرام',
  },
  owj: {
    gradient: 'from-[#3E1A11] via-[#1F1314] to-[#0B0D11]',
    accentHex: '#FB923C',
    accentSoft: 'text-orange-300',
    motif: 'kinetics',
    tagline: 'کانال اوج · ریتم‌های پرانرژی و ضرباهنگ بالا',
  },
  'sarkhoshane-mast': {
    gradient: 'from-[#2B152B] via-[#191221] to-[#0B0D11]',
    accentHex: '#FBBF24',
    accentSoft: 'text-amber-300',
    motif: 'rosette',
    tagline: 'کانال سرخوشان مست · نغمه‌های اصیل و سنتی ایرانی',
  },
  sarzamin: {
    gradient: 'from-[#122B22] via-[#121C1B] to-[#0B0D11]',
    accentHex: '#34D399',
    accentSoft: 'text-emerald-300',
    motif: 'rosette',
    tagline: 'کانال سرزمین · موسیقی نواحی و اقوام ایران‌زمین',
  },
  kdymy: {
    gradient: 'from-[#342416] via-[#1C1713] to-[#0B0D11]',
    accentHex: '#D97706',
    accentSoft: 'text-amber-300',
    motif: 'vinyl',
    tagline: 'خاطره‌انگیزهای دهه‌های طلایی موسیقی',
  },
  foreign: {
    gradient: 'from-[#161F3B] via-[#121625] to-[#0B0D11]',
    accentHex: '#60A5FA',
    accentSoft: 'text-blue-300',
    motif: 'lattice',
    tagline: 'گلچین آثار بین‌المللی و ژانرهای جهانی',
  },
  arabi: {
    gradient: 'from-[#322114] via-[#1B1512] to-[#0B0D11]',
    accentHex: '#F59E0B',
    accentSoft: 'text-amber-300',
    motif: 'rosette',
    tagline: 'منتخب موسیقی عربی، کلاسیک و معاصر',
  },
  rak: {
    gradient: 'from-[#3A1216] via-[#1D1115] to-[#0B0D11]',
    accentHex: '#F87171',
    accentSoft: 'text-red-300',
    motif: 'kinetics',
    tagline: 'انرژی گیتار الکتریک و راک ماندگار',
  },
  aramsh: {
    gradient: 'from-[#112735] via-[#101822] to-[#0B0D11]',
    accentHex: '#38BDF8',
    accentSoft: 'text-sky-300',
    motif: 'horizon',
    tagline: 'فضاسازی صوتی برای آرامش و استراحت ذهن',
  },
  tmrkz: {
    gradient: 'from-[#13262E] via-[#111920] to-[#0B0D11]',
    accentHex: '#2DD4BF',
    accentSoft: 'text-teal-300',
    motif: 'lattice',
    tagline: 'مناسب مطالعه، کار عمیق و تمرکز روزانه',
  },
  anrzhy: {
    gradient: 'from-[#3D1D10] via-[#1F1412] to-[#0B0D11]',
    accentHex: '#FB923C',
    accentSoft: 'text-orange-300',
    motif: 'kinetics',
    tagline: 'قطعات پرشور برای ورزش و حرکت',
  },
  pap: {
    gradient: 'from-[#33172D] via-[#1A1322] to-[#0B0D11]',
    accentHex: '#F472B6',
    accentSoft: 'text-pink-300',
    motif: 'waves',
    tagline: 'پاپ فارسی، هیت‌های روز و آثار پرمخاطب',
  },
  hiphop: {
    gradient: 'from-[#1D1836] via-[#141322] to-[#0B0D11]',
    accentHex: '#A78BFA',
    accentSoft: 'text-violet-300',
    motif: 'prisms',
    tagline: 'بیت، ریتم و مجموعه منتخب هیپ‌هاپ',
  },
  'snty-o-mhly': {
    gradient: 'from-[#132C24] via-[#121C1A] to-[#0B0D11]',
    accentHex: '#34D399',
    accentSoft: 'text-emerald-300',
    motif: 'rosette',
    tagline: 'دستگاه‌های موسیقی اصیل و نواهای محلی',
  },
  aashk: {
    gradient: 'from-[#3D1422] via-[#1E1218] to-[#0B0D11]',
    accentHex: '#FB7185',
    accentSoft: 'text-rose-300',
    motif: 'waves',
    tagline: 'ترانه‌های احساسی و عاشقانه ماندگار',
  },
  mhmony: {
    gradient: 'from-[#361A38] via-[#1B1322] to-[#0B0D11]',
    accentHex: '#E879F9',
    accentSoft: 'text-fuchsia-300',
    motif: 'kinetics',
    tagline: 'قطعات شاد و ریتمیک برای دورهمی‌ها',
  },
  'kodk-o-khrdsal': {
    gradient: 'from-[#1B2D3C] via-[#131C26] to-[#0B0D11]',
    accentHex: '#FBBF24',
    accentSoft: 'text-amber-300',
    motif: 'horizon',
    tagline: 'قصه‌ها، ترانه‌ها و دنیای شنیداری کودک',
  },
};

const PALETTE_POOL: Omit<ChannelTheme, 'tagline'>[] = [
  {
    gradient: 'from-[#2D1B2E] via-[#171320] to-[#0B0D11]',
    accentHex: '#F59E0B',
    accentSoft: 'text-amber-300',
    motif: 'waves',
  },
  {
    gradient: 'from-[#152836] via-[#101822] to-[#0B0D11]',
    accentHex: '#38BDF8',
    accentSoft: 'text-sky-300',
    motif: 'horizon',
  },
  {
    gradient: 'from-[#142B24] via-[#111B19] to-[#0B0D11]',
    accentHex: '#34D399',
    accentSoft: 'text-emerald-300',
    motif: 'rosette',
  },
  {
    gradient: 'from-[#362216] via-[#1B1512] to-[#0B0D11]',
    accentHex: '#FB923C',
    accentSoft: 'text-orange-300',
    motif: 'vinyl',
  },
  {
    gradient: 'from-[#241B3A] via-[#151322] to-[#0B0D11]',
    accentHex: '#A78BFA',
    accentSoft: 'text-violet-300',
    motif: 'prisms',
  },
  {
    gradient: 'from-[#341620] via-[#1B1217] to-[#0B0D11]',
    accentHex: '#FB7185',
    accentSoft: 'text-rose-300',
    motif: 'kinetics',
  },
  {
    gradient: 'from-[#1A2436] via-[#121722] to-[#0B0D11]',
    accentHex: '#60A5FA',
    accentSoft: 'text-blue-300',
    motif: 'lattice',
  },
];

function hashSeed(str: string): number {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return Math.abs(h);
}

export function getChannelTheme(channel: Partial<RadioChannel>): ChannelTheme {
  const slug = (channel.slug || '').toLowerCase();
  const parentSlug = (channel.parent_slug || '').toLowerCase();
  if (SPECIFIC_CHANNEL_THEMES[slug]) return SPECIFIC_CHANNEL_THEMES[slug];
  if (parentSlug && SPECIFIC_CHANNEL_THEMES[parentSlug]) {
    const parentTheme = SPECIFIC_CHANNEL_THEMES[parentSlug];
    return {
      ...parentTheme,
      tagline: channel.description || channel.style || parentTheme.tagline,
    };
  }

  const key = `${channel.slug || ''}-${channel.style || ''}-${channel.name || ''}`;
  const picked = PALETTE_POOL[hashSeed(key) % PALETTE_POOL.length];
  return {
    ...picked,
    tagline:
      channel.description ||
      (channel.style ? `مجموعه منتخب ${channel.style}` : 'پلی‌لیست اختصاصی radiosali'),
  };
}

export const BannerMotifSvg: React.FC<{ motif: MotifKind; color: string; className?: string }> = ({
  motif,
  color,
  className = '',
}) => {
  if (motif === 'vinyl') {
    return (
      <svg
        viewBox="0 0 400 240"
        fill="none"
        className={`pointer-events-none select-none ${className}`}
        aria-hidden="true"
      >
        <circle cx="310" cy="120" r="145" stroke={color} strokeOpacity="0.16" strokeWidth="1.5" />
        <circle cx="310" cy="120" r="115" stroke={color} strokeOpacity="0.22" strokeWidth="1.5" />
        <circle cx="310" cy="120" r="85" stroke={color} strokeOpacity="0.28" strokeWidth="1.5" />
        <circle cx="310" cy="120" r="55" stroke={color} strokeOpacity="0.35" strokeWidth="2" />
        <circle cx="310" cy="120" r="14" fill={color} fillOpacity="0.35" />
      </svg>
    );
  }
  if (motif === 'rosette') {
    return (
      <svg
        viewBox="0 0 400 240"
        fill="none"
        className={`pointer-events-none select-none ${className}`}
        aria-hidden="true"
      >
        <g transform="translate(300,120)" stroke={color} strokeOpacity="0.22" strokeWidth="1.2">
          <circle r="96" />
          <circle r="68" />
          <rect x="-68" y="-68" width="136" height="136" rx="4" />
          <rect x="-68" y="-68" width="136" height="136" rx="4" transform="rotate(45)" />
          <rect x="-46" y="-46" width="92" height="92" rx="4" transform="rotate(22.5)" />
        </g>
      </svg>
    );
  }
  if (motif === 'kinetics') {
    return (
      <svg
        viewBox="0 0 400 240"
        fill="none"
        className={`pointer-events-none select-none ${className}`}
        aria-hidden="true"
      >
        {[0, 1, 2, 3, 4, 5, 6, 7].map((i) => (
          <rect
            key={i}
            x={210 + i * 22}
            y={40 + ((i * 29) % 70)}
            width="10"
            height={140 - ((i * 23) % 75)}
            rx="5"
            fill={color}
            fillOpacity={0.12 + (i % 3) * 0.08}
          />
        ))}
      </svg>
    );
  }
  if (motif === 'horizon') {
    return (
      <svg
        viewBox="0 0 400 240"
        fill="none"
        className={`pointer-events-none select-none ${className}`}
        aria-hidden="true"
      >
        <path
          d="M0 160 Q 110 110, 220 150 T 400 130"
          stroke={color}
          strokeOpacity="0.28"
          strokeWidth="2"
        />
        <path
          d="M0 185 Q 130 135, 250 175 T 400 155"
          stroke={color}
          strokeOpacity="0.18"
          strokeWidth="1.5"
        />
        <path
          d="M0 210 Q 150 160, 270 200 T 400 180"
          stroke={color}
          strokeOpacity="0.12"
          strokeWidth="1.5"
        />
      </svg>
    );
  }
  if (motif === 'prisms') {
    return (
      <svg
        viewBox="0 0 400 240"
        fill="none"
        className={`pointer-events-none select-none ${className}`}
        aria-hidden="true"
      >
        <polygon points="280,20 385,195 175,195" stroke={color} strokeOpacity="0.22" strokeWidth="1.5" />
        <polygon points="315,55 395,210 235,210" stroke={color} strokeOpacity="0.16" strokeWidth="1.5" />
        <polygon points="245,65 335,215 155,215" stroke={color} strokeOpacity="0.12" strokeWidth="1.5" />
      </svg>
    );
  }
  if (motif === 'lattice') {
    return (
      <svg
        viewBox="0 0 400 240"
        fill="none"
        className={`pointer-events-none select-none ${className}`}
        aria-hidden="true"
      >
        {[0, 1, 2, 3, 4].map((r) => (
          <line
            key={`h-${r}`}
            x1="140"
            y1={40 + r * 40}
            x2="400"
            y2={40 + r * 40}
            stroke={color}
            strokeOpacity="0.12"
          />
        ))}
        {[0, 1, 2, 3, 4, 5].map((c) => (
          <line
            key={`v-${c}`}
            x1={180 + c * 40}
            y1="0"
            x2={180 + c * 40}
            y2="240"
            stroke={color}
            strokeOpacity="0.12"
          />
        ))}
      </svg>
    );
  }

  // waves
  return (
    <svg
      viewBox="0 0 400 240"
      fill="none"
      className={`pointer-events-none select-none ${className}`}
      aria-hidden="true"
    >
      <circle cx="330" cy="120" r="55" stroke={color} strokeOpacity="0.26" strokeWidth="1.5" />
      <circle cx="330" cy="120" r="90" stroke={color} strokeOpacity="0.18" strokeWidth="1.5" />
      <circle cx="330" cy="120" r="128" stroke={color} strokeOpacity="0.12" strokeWidth="1.5" />
    </svg>
  );
};

interface ChannelBannerCardProps {
  channel: RadioChannel;
  onClick: () => void;
  isLive?: boolean;
  isRecent?: boolean;
  isActive?: boolean;
  isPlaying?: boolean;
  isBuffering?: boolean;
  nowPlayingText?: string | null;
  layout?: 'compact' | 'wide' | 'spotlight';
}

export const ChannelBannerCard: React.FC<ChannelBannerCardProps> = ({
  channel,
  onClick,
  isLive = false,
  isRecent = false,
  isActive = false,
  isPlaying = false,
  isBuffering = false,
  nowPlayingText = null,
  layout = 'compact',
}) => {
  const theme = getChannelTheme(channel);
  const subCount = channel.children_count || channel.children?.length || 0;
  const hasRealArt = Boolean(channel.banner_url) || Boolean(channel.banner_covers && channel.banner_covers.length >= 4);

  if (layout === 'spotlight') {
    return (
      <button
        type="button"
        onClick={onClick}
        className={`group relative w-full text-right overflow-hidden rounded-3xl border transition-all cursor-pointer h-[196px] sm:h-[212px] flex items-end p-5 sm:p-6 bg-gradient-to-br ${theme.gradient} ${
          isActive
            ? 'border-[#39C9AD] ring-2 ring-[#39C9AD]/35 shadow-lg'
            : 'border-black/10 dark:border-zinc-800/80 hover:border-[#39C9AD]/60'
        }`}
      >
        {hasRealArt && (
          <div className="absolute inset-0 opacity-45 group-hover:opacity-55 transition-opacity duration-200">
            <Artwork
              src={channel.banner_url}
              mosaic={channel.banner_covers}
              alt={channel.name}
              className="w-full h-full group-hover:scale-[1.03] transition-transform duration-300"
              rounded="rounded-none"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-[#0B0D11] via-[#0B0D11]/75 to-[#0B0D11]/25" />
            <div className="absolute inset-0 bg-gradient-to-l from-[#0B0D11]/90 via-[#0B0D11]/45 to-transparent" />
          </div>
        )}

        <BannerMotifSvg
          motif={theme.motif}
          color={theme.accentHex}
          className="absolute inset-y-0 left-0 w-72 h-full opacity-95"
        />

        <div className="relative z-10 w-full flex items-end justify-between gap-4">
          <div className="flex items-end gap-4 min-w-0 flex-1">
            <Artwork
              src={channel.banner_url}
              mosaic={channel.banner_covers}
              alt={channel.name}
              className="w-20 h-20 sm:w-24 sm:h-24 shrink-0 shadow-xl ring-1 ring-white/15"
              rounded="rounded-2xl"
            />
            <div className="min-w-0 space-y-1.5">
              <div className="flex flex-wrap items-center gap-2 text-xs font-semibold">
                <span className={theme.accentSoft}>
                  {subCount > 0 ? 'مجموعه مادر' : 'پلی‌لیست ویژه'}
                </span>
                {subCount > 0 && (
                  <>
                    <span className="text-zinc-500" aria-hidden="true">·</span>
                    <span className="text-zinc-200 font-mono-num">
                      {formatPersianCount(subCount)} زیرمجموعه
                    </span>
                  </>
                )}
                {channel.style && (
                  <>
                    <span className="text-zinc-500" aria-hidden="true">·</span>
                    <span className="text-zinc-300 font-normal">{channel.style}</span>
                  </>
                )}
              </div>

              <h3 className="text-lg sm:text-2xl font-extrabold text-white truncate">
                {channel.name}
              </h3>

              <p className="text-xs sm:text-sm text-zinc-300 line-clamp-1 max-w-md">
                {channel.description || theme.tagline}
              </p>
            </div>
          </div>

          <span className="hidden sm:inline-flex items-center gap-1.5 text-xs font-semibold text-white/90 group-hover:text-[#54D5BD] transition-colors whitespace-nowrap shrink-0">
            <span>مشاهده مجموعه</span>
            <ChevronLeft className="w-4 h-4 group-hover:-translate-x-0.5 transition-transform" />
          </span>
        </div>
      </button>
    );
  }

  if (layout === 'wide') {
    const useRetroWide = isLive || isParentPlaylist(channel);
    const retroWideSpec = useRetroWide ? getRetroBannerSpec(channel, isLive) : null;

    return (
      <div
        role="button"
        tabIndex={0}
        onClick={onClick}
        onKeyDown={(e) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onClick();
          }
        }}
        className={`group relative w-full h-[176px] overflow-hidden rounded-3xl border transition-all cursor-pointer flex flex-col justify-between p-5 ${
          useRetroWide
            ? isActive
              ? 'border-[#39C9AD] ring-2 ring-[#39C9AD]/45 shadow-lg shadow-[#39C9AD]/15'
              : 'border-[#E0D6BF] dark:border-white/15 hover:border-[#39C9AD]/60 shadow-[0_6px_22px_rgba(38,28,21,0.08)]'
            : `bg-gradient-to-br ${theme.gradient} ${
                isActive
                  ? 'border-[#39C9AD] ring-2 ring-[#39C9AD]/40 shadow-lg shadow-[#39C9AD]/15'
                  : 'border-white/10 hover:border-[#39C9AD]/50'
              }`
        }`}
        style={useRetroWide && retroWideSpec ? { backgroundColor: retroWideSpec.paperHex } : undefined}
      >
        {useRetroWide ? (
          <>
            <div className="absolute inset-0">
              <RetroBannerVisual
                channel={channel}
                isLive={isLive}
                className="group-hover:scale-[1.03] transition-transform duration-300"
              />
            </div>
            <div
              className="absolute inset-0 pointer-events-none"
              style={{
                background: retroWideSpec
                  ? `linear-gradient(to left, ${retroWideSpec.scrimHex}F2 0%, ${retroWideSpec.scrimHex}D2 48%, transparent 82%)`
                  : undefined,
              }}
            />
          </>
        ) : (
          <>
            {channel.banner_url && (
              <div className="absolute inset-0 opacity-30 group-hover:opacity-40 transition-opacity">
                <img
                  src={channel.banner_url}
                  alt=""
                  loading="lazy"
                  referrerPolicy="no-referrer"
                  className="w-full h-full object-cover"
                />
                <div className="absolute inset-0 bg-gradient-to-l from-[#0B0D11]/95 via-[#0B0D11]/75 to-[#0B0D11]/45" />
              </div>
            )}

            <BannerMotifSvg
              motif={theme.motif}
              color={theme.accentHex}
              className="absolute inset-y-0 left-0 w-64 h-full opacity-90"
            />
          </>
        )}

        <div className="relative z-10 flex items-start justify-between gap-4">
          <div className="flex items-center gap-3.5 min-w-0">
            {!useRetroWide && (
              <Artwork
                src={channel.banner_url}
                mosaic={channel.banner_covers}
                alt={channel.name}
                className="w-16 h-16 shrink-0 shadow-lg ring-1 ring-white/15"
                rounded="rounded-2xl"
              />
            )}
            <div className="min-w-0">
              <div className="flex items-center gap-2 text-[11px] font-bold">
                {isLive && (
                  <span
                    className={`inline-flex items-center gap-1 ${useRetroWide ? '' : theme.accentSoft}`}
                    style={useRetroWide && retroWideSpec ? { color: retroWideSpec.accentText } : undefined}
                  >
                    <Radio className="w-3.5 h-3.5" />
                    <span>پخش زنده</span>
                  </span>
                )}
                {channel.style && (
                  <>
                    {isLive && (
                      <span className={useRetroWide ? 'text-[#261C15]/40' : 'text-zinc-500'} aria-hidden="true">
                        ·
                      </span>
                    )}
                    <span className={useRetroWide ? 'text-[#4A3D31]' : 'text-zinc-300'}>{channel.style}</span>
                  </>
                )}
              </div>
              <h2
                className={`text-lg sm:text-xl font-extrabold mt-0.5 truncate ${
                  useRetroWide ? 'text-[#261C15]' : 'text-white'
                }`}
              >
                {channel.name}
              </h2>
            </div>
          </div>

          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              onClick();
            }}
            aria-label={isPlaying ? `توقف ${channel.name}` : `پخش ${channel.name}`}
            className="min-h-[46px] min-w-[46px] rounded-full bg-[#39C9AD] text-white flex items-center justify-center hover:bg-[#54D5BD] active:scale-95 transition-all shrink-0 shadow-lg shadow-[#39C9AD]/30 cursor-pointer"
          >
            {isBuffering ? (
              <Loader2 className="w-5 h-5 animate-spin" />
            ) : isPlaying ? (
              <Pause className="w-5 h-5 fill-white" />
            ) : (
              <Play className="w-5 h-5 fill-white" />
            )}
          </button>
        </div>

        <div
          className={`relative z-10 mt-4 pt-3 border-t flex items-center justify-between gap-3 ${
            useRetroWide ? 'border-[#261C15]/12' : 'border-white/10'
          }`}
        >
          <div className="flex items-center gap-2 min-w-0">
            {isPlaying && (
              <span className="inline-flex items-end gap-[2px] h-3.5 shrink-0" aria-hidden="true">
                <span className="w-[2px] h-full bg-[#28A88F] rounded-full eq-bar" />
                <span
                  className="w-[2px] h-full bg-[#28A88F] rounded-full eq-bar"
                  style={{ animationDelay: '0.2s' }}
                />
                <span
                  className="w-[2px] h-full bg-[#28A88F] rounded-full eq-bar"
                  style={{ animationDelay: '0.4s' }}
                />
              </span>
            )}
            <p className={`text-xs truncate font-medium ${useRetroWide ? 'text-[#3B3027]' : 'text-zinc-300'}`}>
              {nowPlayingText || channel.description || theme.tagline}
            </p>
          </div>
          <span
            className={`text-[11px] font-bold shrink-0 ${
              useRetroWide ? 'text-[#261C15]/80' : 'text-zinc-300'
            }`}
          >
            {isPlaying ? 'در حال پخش' : 'شنیدن'}
          </span>
        </div>
      </div>
    );
  }

  // Compact Banner Card (unified vintage retro poster for live radio channels & parent playlists)
  const useRetroPoster = isLive || isParentPlaylist(channel);
  const retroSpec = useRetroPoster ? getRetroBannerSpec(channel, isLive) : null;

  return (
    <button
      type="button"
      onClick={onClick}
      className={`group w-full h-full text-right rounded-2xl overflow-hidden bg-white dark:bg-[#13161D] border transition-all cursor-pointer flex flex-col shadow-[0_4px_18px_rgba(34,36,43,0.04)] ${
        isActive
          ? 'border-[#39C9AD] ring-2 ring-[#39C9AD]/30'
          : 'border-[#EEEEF2] dark:border-zinc-800/80 hover:border-[#39C9AD]/50'
      }`}
    >
      {/* Bespoke 16:10 Visual Banner Header */}
      <div
        className={`relative w-full aspect-[16/10] shrink-0 overflow-hidden ${
          useRetroPoster ? '' : `bg-gradient-to-br ${theme.gradient}`
        }`}
        style={useRetroPoster && retroSpec ? { backgroundColor: retroSpec.paperHex } : undefined}
      >
        {useRetroPoster ? (
          <>
            <div className="absolute inset-0">
              <RetroBannerVisual
                channel={channel}
                isLive={isLive}
                className="group-hover:scale-[1.04] transition-transform duration-300"
              />
            </div>
            {/* Subtle color-matched vintage paper scrim on RTL text side so sunburst/swirl stays lively */}
            <div
              className="absolute inset-y-0 right-0 w-[62%] pointer-events-none"
              style={{
                background: retroSpec
                  ? `linear-gradient(to left, ${retroSpec.scrimHex}E8 0%, ${retroSpec.scrimHex}A8 48%, transparent 100%)`
                  : undefined,
              }}
            />
          </>
        ) : (
          <>
            {hasRealArt && (
              <div className="absolute inset-0">
                <Artwork
                  src={channel.banner_url}
                  mosaic={channel.banner_covers}
                  alt={channel.name}
                  className="w-full h-full group-hover:scale-[1.04] transition-transform duration-300"
                  rounded="rounded-none"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/35 to-black/15" />
              </div>
            )}

            <BannerMotifSvg
              motif={theme.motif}
              color={theme.accentHex}
              className="absolute inset-0 w-full h-full opacity-95"
            />
          </>
        )}

        {/* Banner Typography & Status inside banner */}
        <div className="relative z-10 h-full p-2.5 sm:p-3.5 flex flex-col justify-between">
          <div className="flex items-center justify-between gap-1.5 min-w-0">
            <span
              className={`text-[10px] sm:text-[11px] font-extrabold truncate ${
                useRetroPoster ? '' : theme.accentSoft
              }`}
              style={useRetroPoster && retroSpec ? { color: retroSpec.accentText } : undefined}
            >
              {isLive
                ? 'رادیو زنده'
                : subCount > 0
                ? `${formatPersianCount(subCount)} زیرمجموعه`
                : channel.style || 'پلی‌لیست'}
            </span>

            {isLive ? (
              <span className="w-7 h-7 sm:w-8 sm:h-8 rounded-full bg-[#39C9AD] text-white flex items-center justify-center shadow-md shrink-0">
                {isBuffering ? (
                  <Loader2 className="w-3.5 h-3.5 sm:w-4 sm:h-4 animate-spin" />
                ) : isPlaying ? (
                  <Pause className="w-3.5 h-3.5 sm:w-4 sm:h-4 fill-white" />
                ) : (
                  <Play className="w-3.5 h-3.5 sm:w-4 sm:h-4 fill-white" />
                )}
              </span>
            ) : isRecent ? (
              <span className="inline-flex items-center gap-0.5 sm:gap-1 px-1.5 sm:px-2 py-0.5 rounded-full bg-[#39C9AD] text-white text-[9px] sm:text-[10px] font-bold shrink-0">
                <Clock3 className="w-2.5 h-2.5 sm:w-3 sm:h-3 shrink-0" />
                <span>اخیر</span>
              </span>
            ) : subCount > 0 ? (
              <FolderKanban
                className={`w-3.5 h-3.5 sm:w-4 sm:h-4 shrink-0 ${
                  useRetroPoster ? 'text-[#1F2430]/60' : 'text-white/80'
                }`}
              />
            ) : null}
          </div>

          <p
            className={`text-[13px] sm:text-[15px] leading-snug font-extrabold truncate max-w-[78%] ${
              useRetroPoster ? 'text-[#261C15]' : 'text-white drop-shadow-sm'
            }`}
          >
            {channel.name}
          </p>
        </div>
      </div>

      {/* Fixed-height card footer metadata so every playlist card shares the exact same height */}
      <div className="relative z-10 h-[44px] px-3 bg-white dark:bg-[#13161D] flex items-center justify-between gap-2 text-xs text-[#9297A3] dark:text-zinc-400 shrink-0">
        <span className="truncate">
          {subCount > 0
            ? `مجموعه ${formatPersianCount(subCount)} پلی‌لیست`
            : channel.description || channel.style || theme.tagline}
        </span>
        {!isLive && <ChevronLeft className="w-4 h-4 shrink-0 text-[#9297A3] group-hover:text-[#39C9AD] transition-colors" />}
      </div>
    </button>
  );
};

interface ChannelBannerHeroProps {
  channel: RadioChannel;
  tracksCount?: number;
  childrenCount?: number;
  onPlayAll?: () => void;
  onShufflePlay?: () => void;
  onOpenParent?: (parent: { id: number; name: string; slug: string }) => void;
}

export const ChannelBannerHero: React.FC<ChannelBannerHeroProps> = ({
  channel,
  tracksCount = 0,
  childrenCount = 0,
  onPlayAll,
  onShufflePlay,
  onOpenParent,
}) => {
  const theme = getChannelTheme(channel);
  const hasRealArt =
    Boolean(channel.banner_url) ||
    Boolean(channel.banner_covers && channel.banner_covers.length >= 4);
  const descText = channel.description || theme.tagline;
  const [descExpanded, setDescExpanded] = useState(false);
  const [descOverflowing, setDescOverflowing] = useState(false);
  const descRef = useRef<HTMLParagraphElement | null>(null);

  useEffect(() => {
    setDescExpanded(false);
    setDescOverflowing(false);
  }, [channel.slug]);

  useEffect(() => {
    if (descExpanded) return;
    const measure = () => {
      const el = descRef.current;
      if (!el) return;
      setDescOverflowing(el.scrollHeight > el.clientHeight + 2);
    };
    measure();
    const raf = window.requestAnimationFrame(measure);
    window.addEventListener('resize', measure);
    return () => {
      window.cancelAnimationFrame(raf);
      window.removeEventListener('resize', measure);
    };
  }, [descExpanded, descText]);

  const canExpandDesc = descOverflowing || descExpanded || descText.length > 120;
  const useRetroHero = isParentPlaylist(channel);
  const retroSpec = useRetroHero ? getRetroBannerSpec(channel) : null;

  return (
    <section
      className={`relative overflow-hidden rounded-3xl min-h-[240px] sm:min-h-[270px] flex items-end shadow-lg ${
        useRetroHero
          ? 'text-[#261C15] border border-[#E0D6BF] dark:border-white/10'
          : `bg-gradient-to-br ${theme.gradient} text-white`
      }`}
      style={useRetroHero && retroSpec ? { backgroundColor: retroSpec.paperHex } : undefined}
    >
      {useRetroHero ? (
        <div className="absolute inset-0">
          <RetroBannerVisual channel={channel} />
          <div
            className="absolute inset-0 pointer-events-none"
            style={{
              background: retroSpec
                ? `linear-gradient(to left, ${retroSpec.scrimHex}ED 0%, ${retroSpec.scrimHex}C8 46%, transparent 82%)`
                : undefined,
            }}
          />
          <div
            className="absolute inset-x-0 bottom-0 h-28 sm:hidden pointer-events-none"
            style={{
              background: retroSpec
                ? `linear-gradient(to top, ${retroSpec.scrimHex}F2 0%, ${retroSpec.scrimHex}88 55%, transparent 100%)`
                : undefined,
            }}
          />
        </div>
      ) : (
        <>
          {hasRealArt && (
            <div className="absolute inset-0 opacity-45">
              <Artwork
                src={channel.banner_url}
                mosaic={channel.banner_covers}
                alt={channel.name}
                className="w-full h-full"
                rounded="rounded-none"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-[#0B0D11] via-[#0B0D11]/70 to-[#0B0D11]/30" />
              <div className="absolute inset-0 bg-gradient-to-l from-[#0B0D11]/90 via-[#0B0D11]/45 to-transparent" />
            </div>
          )}

          <BannerMotifSvg
            motif={theme.motif}
            color={theme.accentHex}
            className="absolute inset-y-0 left-0 w-96 h-full opacity-90"
          />
        </>
      )}

      <div className="relative z-10 w-full p-6 sm:p-8 flex flex-col sm:flex-row sm:items-end gap-6">
        {!useRetroHero && (
          <div className="w-28 h-28 sm:w-36 sm:h-36 shrink-0">
            <Artwork
              src={channel.banner_url}
              mosaic={channel.banner_covers}
              alt={channel.name}
              className="w-full h-full shadow-2xl ring-1 ring-white/15"
              rounded="rounded-2xl"
            />
          </div>
        )}

        <div className="min-w-0 flex-1 space-y-2.5 max-w-2xl">
          <div className="flex flex-wrap items-center gap-2 text-xs font-semibold">
            {channel.parent && onOpenParent ? (
              <button
                type="button"
                onClick={() => onOpenParent(channel.parent!)}
                className={`${theme.accentSoft} hover:underline cursor-pointer`}
              >
                {channel.parent.name}
              </button>
            ) : (
              <span
                className={useRetroHero ? 'font-extrabold' : theme.accentSoft}
                style={useRetroHero && retroSpec ? { color: retroSpec.accentText } : undefined}
              >
                {childrenCount > 0 ? 'پلی‌لیست مادر' : 'پلی‌لیست اختصاصی'}
              </span>
            )}
            {channel.parent && <span className="text-zinc-500" aria-hidden="true">/</span>}
            {channel.style && (
              <span className={`font-normal ${useRetroHero ? 'text-[#4B4E57]' : 'text-zinc-300'}`}>
                {channel.style}
              </span>
            )}
            {childrenCount > 0 && (
              <>
                <span className={useRetroHero ? 'text-[#9A9587]' : 'text-zinc-500'} aria-hidden="true">·</span>
                <span className={`font-normal ${useRetroHero ? 'text-[#4B4E57]' : 'text-zinc-300'}`}>
                  {formatPersianCount(childrenCount)} پلی‌لیست زیرمجموعه
                </span>
              </>
            )}
            {tracksCount > 0 && (
              <>
                <span className={useRetroHero ? 'text-[#9A9587]' : 'text-zinc-500'} aria-hidden="true">·</span>
                <span className={`font-normal ${useRetroHero ? 'text-[#4B4E57]' : 'text-zinc-300'}`}>
                  {formatPersianCount(tracksCount)} قطعه
                </span>
              </>
            )}
          </div>

          <h1
            className={`text-2xl sm:text-4xl font-extrabold [text-wrap:balance] ${
              useRetroHero ? 'text-[#1E2028]' : 'text-white'
            }`}
          >
            {channel.name}
          </h1>

          <div className="max-w-2xl space-y-1">
            <p
              ref={descRef}
              role={canExpandDesc ? 'button' : undefined}
              tabIndex={canExpandDesc ? 0 : undefined}
              aria-expanded={canExpandDesc ? descExpanded : undefined}
              onClick={() => {
                if (canExpandDesc) setDescExpanded((prev) => !prev);
              }}
              onKeyDown={(e) => {
                if (canExpandDesc && (e.key === 'Enter' || e.key === ' ')) {
                  e.preventDefault();
                  setDescExpanded((prev) => !prev);
                }
              }}
              className={`text-sm leading-relaxed whitespace-pre-line ${
                useRetroHero ? 'text-[#3B3E47]' : 'text-zinc-200'
              } ${descExpanded ? '' : 'line-clamp-2'} ${
                canExpandDesc
                  ? useRetroHero
                    ? 'cursor-pointer hover:text-[#1E2028] transition-colors'
                    : 'cursor-pointer hover:text-white transition-colors'
                  : ''
              }`}
            >
              {descText}
            </p>
            {canExpandDesc && (
              <button
                type="button"
                onClick={() => setDescExpanded((prev) => !prev)}
                className={`inline-flex items-center gap-1 text-xs font-bold transition-colors cursor-pointer ${
                  useRetroHero
                    ? 'text-[#0F766E] hover:text-[#1E2028]'
                    : 'text-[#54D5BD] hover:text-white'
                }`}
              >
                <span>{descExpanded ? 'بستن' : 'مشاهده کامل توضیحات'}</span>
                {descExpanded ? (
                  <ChevronUp className="w-3.5 h-3.5 shrink-0" />
                ) : (
                  <ChevronDown className="w-3.5 h-3.5 shrink-0" />
                )}
              </button>
            )}
          </div>

          {tracksCount > 0 && onPlayAll && onShufflePlay && (
            <div className="flex flex-wrap items-center gap-2.5 sm:gap-3 pt-2 w-full sm:w-auto">
              <button
                type="button"
                onClick={onPlayAll}
                className="min-h-[44px] flex-1 sm:flex-initial inline-flex items-center justify-center gap-2 rounded-full bg-[#39C9AD] px-5 sm:px-6 py-2.5 text-sm font-bold text-white hover:bg-[#54D5BD] active:scale-[0.98] transition-all whitespace-nowrap shrink-0 cursor-pointer shadow-sm shadow-[#39C9AD]/25"
              >
                <Play className="w-4 h-4 fill-white shrink-0" />
                <span>پخش همه</span>
              </button>
              <button
                type="button"
                onClick={onShufflePlay}
                className={`min-h-[44px] flex-1 sm:flex-initial inline-flex items-center justify-center gap-2 rounded-full px-5 py-2.5 text-sm font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  useRetroHero
                    ? 'bg-[#1E2028]/8 hover:bg-[#1E2028]/14 border border-[#1E2028]/18 text-[#1E2028]'
                    : 'bg-white/15 hover:bg-white/25 border border-white/25 backdrop-blur-md text-white'
                }`}
              >
                <Shuffle className="w-4 h-4 shrink-0" />
                <span>پخش تصادفی</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </section>
  );
};
