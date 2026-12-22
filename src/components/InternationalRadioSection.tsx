import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Check,
  ChevronDown,
  Globe2,
  Heart,
  Loader2,
  Pause,
  Play,
  RotateCcw,
  Search,
  Sparkles,
  X,
} from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import {
  getCountryFlag,
  getCountryLabel,
  getGenreLabel,
  getLanguageLabel,
  getStationInitials,
  INTL_GENRE_LABELS,
  loadInternationalRadios,
  stationToPlayable,
} from '../services/internationalRadio';
import type { InternationalRadioStation } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

const PAGE_SIZE = 40;

const MONOGRAM_CLASSES = [
  'bg-[#E6F6F3] text-[#1F7A6F] dark:bg-[#39C9AD]/15 dark:text-[#7FE3CF]',
  'bg-[#EFECFC] text-[#5B47BE] dark:bg-[#8171D9]/20 dark:text-[#C5BBFF]',
  'bg-[#FEF3C7] text-[#B45309] dark:bg-[#F59E0B]/15 dark:text-[#FCD34D]',
  'bg-[#E0F2FE] text-[#0369A1] dark:bg-[#38BDF8]/15 dark:text-[#7DD3FC]',
  'bg-[#FFE4E6] text-[#BE123C] dark:bg-[#FB7185]/15 dark:text-[#FDA4AF]',
  'bg-[#E0E7FF] text-[#4338CA] dark:bg-[#818CF8]/15 dark:text-[#A5B4FC]',
  'bg-[#CCFBF1] text-[#0F766E] dark:bg-[#2DD4BF]/15 dark:text-[#5EEAD4]',
  'bg-[#FFEDD5] text-[#9A3412] dark:bg-[#FB923C]/15 dark:text-[#FDBA74]',
];

function monogramClass(seed: string): string {
  let hash = 0;
  for (let i = 0; i < seed.length; i++) {
    hash = (hash * 31 + seed.charCodeAt(i)) | 0;
  }
  return MONOGRAM_CLASSES[Math.abs(hash) % MONOGRAM_CLASSES.length];
}

const StationAvatar: React.FC<{ station: InternationalRadioStation; isPlaying: boolean }> = ({
  station,
  isPlaying,
}) => {
  const [imgFailed, setImgFailed] = useState(false);
  const showImage = Boolean(station.f) && !imgFailed;

  return (
    <div className="relative w-12 h-12 rounded-2xl overflow-hidden shrink-0 flex items-center justify-center border border-[#EEEEF2] dark:border-white/10">
      {showImage ? (
        <img
          src={station.f}
          alt={station.n}
          loading="lazy"
          referrerPolicy="no-referrer"
          onError={() => setImgFailed(true)}
          className="w-full h-full object-cover bg-white dark:bg-zinc-900"
        />
      ) : (
        <div
          className={`w-full h-full flex items-center justify-center font-extrabold text-xs tracking-wide select-none ${monogramClass(
            station.id
          )}`}
          dir="ltr"
        >
          {getStationInitials(station.n)}
        </div>
      )}
      {isPlaying && (
        <div className="absolute inset-0 bg-[#22242B]/55 flex items-end justify-center gap-[3px] pb-3">
          <span className="w-[3px] h-4 bg-[#39C9AD] rounded-full eq-bar" />
          <span className="w-[3px] h-5 bg-[#39C9AD] rounded-full eq-bar [animation-delay:0.2s]" />
          <span className="w-[3px] h-3.5 bg-[#39C9AD] rounded-full eq-bar [animation-delay:0.4s]" />
        </div>
      )}
    </div>
  );
};

interface DropdownOption {
  code: string;
  label: string;
  count?: number;
  icon?: string;
}

interface MinimalDropdownProps {
  label: string;
  value: string;
  allLabel: string;
  allIcon?: string;
  options: DropdownOption[];
  onChange: (value: string) => void;
  searchable?: boolean;
  searchPlaceholder?: string;
  alignLeftMobile?: boolean;
}

const MinimalDropdown: React.FC<MinimalDropdownProps> = ({
  label,
  value,
  allLabel,
  allIcon,
  options,
  onChange,
  searchable = false,
  searchPlaceholder = 'جستجو...',
  alignLeftMobile = false,
}) => {
  const [open, setOpen] = useState(false);
  const [term, setTerm] = useState('');
  const rootRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!open) {
      setTerm('');
      return;
    }
    const onPointerDown = (e: MouseEvent) => {
      if (rootRef.current && !rootRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setOpen(false);
    };
    document.addEventListener('mousedown', onPointerDown);
    document.addEventListener('keydown', onKeyDown);
    return () => {
      document.removeEventListener('mousedown', onPointerDown);
      document.removeEventListener('keydown', onKeyDown);
    };
  }, [open]);

  const selectedOpt = value === 'all' ? null : options.find((o) => o.code === value) || null;
  const visibleOptions = useMemo(() => {
    const q = term.trim().toLowerCase();
    if (!q) return options;
    return options.filter(
      (o) => o.label.toLowerCase().includes(q) || o.code.toLowerCase().includes(q)
    );
  }, [options, term]);

  return (
    <div ref={rootRef} className="relative">
      <button
        type="button"
        aria-label={label}
        aria-expanded={open}
        aria-haspopup="listbox"
        onClick={() => setOpen((prev) => !prev)}
        className={`w-full min-h-[42px] px-3.5 rounded-full text-xs font-bold flex items-center justify-between gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer border sm:w-auto sm:min-w-[138px] ${
          value !== 'all'
            ? 'bg-[#E5F8F3] dark:bg-[#39C9AD]/15 border-[#39C9AD]/50 text-[#18806B] dark:text-[#7FE3CF]'
            : 'bg-[#F7F8FA] dark:bg-zinc-900 border-[#EEEEF2] dark:border-white/10 text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD]/45'
        }`}
      >
        <span className="flex items-center gap-1.5 min-w-0 truncate">
          {selectedOpt?.icon ? (
            <span className="text-sm leading-none shrink-0" aria-hidden="true">
              {selectedOpt.icon}
            </span>
          ) : allIcon ? (
            <span className="text-sm leading-none shrink-0" aria-hidden="true">
              {allIcon}
            </span>
          ) : null}
          <span className="truncate">{selectedOpt ? selectedOpt.label : allLabel}</span>
        </span>
        <ChevronDown
          className={`w-3.5 h-3.5 shrink-0 opacity-70 transition-transform duration-150 ${
            open ? 'rotate-180' : ''
          }`}
        />
      </button>

      {open && (
        <div
          role="listbox"
          className={`absolute ${
            alignLeftMobile ? 'left-0 sm:left-auto sm:right-0' : 'right-0'
          } mt-2 w-60 max-w-[calc(100vw-2rem)] rounded-2xl bg-white/95 dark:bg-[#171B24]/95 backdrop-blur-md border border-[#EEEEF2] dark:border-white/10 shadow-xl shadow-black/10 dark:shadow-black/45 z-40 p-1.5 space-y-1`}
        >
          {searchable && (
            <div className="relative px-1 pt-0.5 pb-1">
              <Search className="w-3.5 h-3.5 text-[#9297A3] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                autoFocus
                value={term}
                onChange={(e) => setTerm(e.target.value)}
                placeholder={searchPlaceholder}
                className="w-full h-9 pr-8 pl-3 rounded-xl bg-[#F7F8FA] dark:bg-zinc-900 border border-[#EEEEF2] dark:border-white/10 text-xs text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]/60"
              />
            </div>
          )}

          <div className="max-h-64 overflow-y-auto space-y-0.5 pl-0.5">
            {!term.trim() && (
              <button
                type="button"
                role="option"
                aria-selected={value === 'all'}
                onClick={() => {
                  onChange('all');
                  setOpen(false);
                }}
                className={`w-full min-h-[38px] px-2.5 rounded-xl text-xs flex items-center justify-between gap-2 transition-colors cursor-pointer ${
                  value === 'all'
                    ? 'bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#18806B] dark:text-[#7FE3CF] font-bold'
                    : 'text-[#22242B] dark:text-zinc-200 hover:bg-[#F7F8FA] dark:hover:bg-white/5'
                }`}
              >
                <span className="flex items-center gap-2 min-w-0">
                  {allIcon && (
                    <span className="text-base leading-none shrink-0" aria-hidden="true">
                      {allIcon}
                    </span>
                  )}
                  <span className="truncate">{allLabel}</span>
                </span>
                {value === 'all' && <Check className="w-3.5 h-3.5 shrink-0" />}
              </button>
            )}

            {visibleOptions.length === 0 ? (
              <div className="py-5 text-center text-[11px] text-[#9297A3]">موردی یافت نشد</div>
            ) : (
              visibleOptions.map((opt) => {
                const selected = value === opt.code;
                return (
                  <button
                    key={opt.code}
                    type="button"
                    role="option"
                    aria-selected={selected}
                    onClick={() => {
                      onChange(opt.code);
                      setOpen(false);
                    }}
                    className={`w-full min-h-[38px] px-2.5 rounded-xl text-xs flex items-center justify-between gap-2 transition-colors cursor-pointer ${
                      selected
                        ? 'bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#18806B] dark:text-[#7FE3CF] font-bold'
                        : 'text-[#22242B] dark:text-zinc-200 hover:bg-[#F7F8FA] dark:hover:bg-white/5'
                    }`}
                  >
                    <span className="flex items-center gap-2 min-w-0">
                      {opt.icon && (
                        <span className="text-base leading-none shrink-0" aria-hidden="true">
                          {opt.icon}
                        </span>
                      )}
                      <span className="truncate">{opt.label}</span>
                    </span>
                    <span className="flex items-center gap-1.5 shrink-0">
                      {typeof opt.count === 'number' && (
                        <span className="text-[11px] text-[#9297A3] font-mono-num tabular-nums">
                          {formatPersianCount(opt.count)}
                        </span>
                      )}
                      {selected && <Check className="w-3.5 h-3.5 shrink-0" />}
                    </span>
                  </button>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
};

export const InternationalRadioSection: React.FC = () => {
  const { currentItem, isPlaying, isBuffering, playItem, togglePlay, toggleLike, likedItems } =
    usePlayer();

  const [stations, setStations] = useState<InternationalRadioStation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);

  const [query, setQuery] = useState('');
  const [country, setCountry] = useState('all');
  const [genre, setGenre] = useState('all');
  const [language, setLanguage] = useState('all');
  const [onlyFavorites, setOnlyFavorites] = useState(false);
  const [onlyHd, setOnlyHd] = useState(false);
  const [visibleCount, setVisibleCount] = useState(PAGE_SIZE);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    loadInternationalRadios()
      .then((data) => {
        if (active) {
          setStations(data);
          setLoading(false);
        }
      })
      .catch((err) => {
        if (active) {
          setError(err instanceof Error ? err.message : 'خطا در بارگذاری ایستگاه‌های بین‌المللی.');
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [reloadKey]);

  const likedIdSet = useMemo(() => {
    const s = new Set<string>();
    for (const item of likedItems) {
      if (item.uid.startsWith('intl:')) s.add(item.uid);
    }
    return s;
  }, [likedItems]);

  const countryOptions = useMemo<DropdownOption[]>(() => {
    const counts = new Map<string, DropdownOption>();
    for (const st of stations) {
      const existing = counts.get(st.c);
      if (existing) {
        existing.count = (existing.count || 0) + 1;
      } else {
        counts.set(st.c, {
          code: st.c,
          label: getCountryLabel(st.c, st.cn),
          icon: getCountryFlag(st.c),
          count: 1,
        });
      }
    }
    return Array.from(counts.values()).sort((a, b) => {
      if (a.code === 'IR') return -1;
      if (b.code === 'IR') return 1;
      return (b.count || 0) - (a.count || 0);
    });
  }, [stations]);

  const languageOptions = useMemo<DropdownOption[]>(() => {
    const counts = new Map<string, DropdownOption>();
    for (const st of stations) {
      const existing = counts.get(st.l);
      if (existing) {
        existing.count = (existing.count || 0) + 1;
      } else {
        counts.set(st.l, {
          code: st.l,
          label: getLanguageLabel(st.l),
          count: 1,
        });
      }
    }
    return Array.from(counts.values()).sort((a, b) => {
      if (a.code === 'fa') return -1;
      if (b.code === 'fa') return 1;
      return (b.count || 0) - (a.count || 0);
    });
  }, [stations]);

  const genreOptions = useMemo(() => {
    const counts = new Map<string, number>();
    for (const st of stations) {
      counts.set(st.g, (counts.get(st.g) || 0) + 1);
    }
    return Object.keys(INTL_GENRE_LABELS)
      .filter((key) => (counts.get(key) || 0) > 0)
      .map((key) => ({ code: key, label: INTL_GENRE_LABELS[key], count: counts.get(key) || 0 }));
  }, [stations]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return stations.filter((st) => {
      if (country !== 'all' && st.c !== country) return false;
      if (genre !== 'all' && st.g !== genre) return false;
      if (language !== 'all' && st.l !== language) return false;
      if (onlyHd && st.b < 192) return false;
      if (onlyFavorites && !likedIdSet.has(`intl:${st.id}`)) return false;
      if (q) {
        const cLabel = getCountryLabel(st.c, st.cn).toLowerCase();
        const gLabel = getGenreLabel(st.g).toLowerCase();
        const lLabel = getLanguageLabel(st.l).toLowerCase();
        const hay = `${st.n} ${st.cn} ${st.c} ${cLabel} ${st.g} ${gLabel} ${st.l} ${lLabel}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [stations, query, country, genre, language, onlyHd, onlyFavorites, likedIdSet]);

  useEffect(() => {
    setVisibleCount(PAGE_SIZE);
  }, [query, country, genre, language, onlyHd, onlyFavorites]);

  const hasActiveFilters =
    query.trim() !== '' ||
    country !== 'all' ||
    genre !== 'all' ||
    language !== 'all' ||
    onlyHd ||
    onlyFavorites;

  const resetFilters = () => {
    setQuery('');
    setCountry('all');
    setGenre('all');
    setLanguage('all');
    setOnlyHd(false);
    setOnlyFavorites(false);
  };

  const visibleStations = useMemo(
    () => filtered.slice(0, visibleCount),
    [filtered, visibleCount]
  );

  const remaining = filtered.length - visibleStations.length;

  return (
    <section
      aria-labelledby="intl-radio-heading"
      className="pt-8 mt-8 border-t border-[#EEEEF2] dark:border-white/10 space-y-5"
    >
      <header className="flex flex-col sm:flex-row sm:items-end justify-between gap-3">
        <div className="space-y-1.5">
          <div className="flex items-center gap-2 text-xs font-bold text-[#8171D9] dark:text-[#A89BF0]">
            <Globe2 className="w-4 h-4" />
            <span>
              {loading
                ? 'در حال دریافت فهرست...'
                : `${formatPersianCount(stations.length)} ایستگاه سالم و تأییدشده`}
            </span>
          </div>
          <h2
            id="intl-radio-heading"
            className="text-xl sm:text-2xl font-extrabold text-[#22242B] dark:text-zinc-50"
          >
            رادیوهای زنده بین‌المللی
          </h2>
          <p className="text-xs sm:text-sm text-[#9297A3] dark:text-zinc-400">
            ایستگاه رادیویی بین‌المللی رادیو سالی. پخش زنده موزیک از تمام کشورهای دنیا.
          </p>
        </div>

        {!loading && !error && (
          <div className="text-xs text-[#9297A3] dark:text-zinc-400 tabular-nums font-mono-num whitespace-nowrap shrink-0">
            {formatPersianCount(filtered.length)} نتیجه
          </div>
        )}
      </header>

      {/* Search & Filter Controls */}
      <div className="space-y-3">
        <div className="flex flex-col lg:flex-row gap-2.5">
          <div className="relative flex-1 min-w-0">
            <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="جستجوی نام رادیو، کشور، سبک یا زبان..."
              className="w-full min-h-[44px] pr-10 pl-9 rounded-2xl rs-card text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:ring-2 focus:ring-[#39C9AD]/50"
            />
            {query && (
              <button
                type="button"
                aria-label="پاک کردن جستجو"
                onClick={() => setQuery('')}
                className="w-8 h-8 flex items-center justify-center absolute left-2 top-1/2 -translate-y-1/2 rounded-full text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>

          <div className="grid grid-cols-2 sm:flex sm:flex-wrap lg:flex-nowrap gap-2 items-center">
            <MinimalDropdown
              label="فیلتر کشور"
              value={country}
              allLabel="همه کشورها"
              allIcon="🌐"
              options={countryOptions}
              onChange={setCountry}
              searchable
              searchPlaceholder="جستجوی کشور..."
            />

            <MinimalDropdown
              label="فیلتر زبان"
              value={language}
              allLabel="همه زبان‌ها"
              options={languageOptions}
              onChange={setLanguage}
              alignLeftMobile
            />

            <button
              type="button"
              onClick={() => setOnlyHd((v) => !v)}
              className={`min-h-[44px] px-3.5 rounded-2xl text-xs font-bold flex items-center justify-center gap-1.5 whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                onlyHd
                  ? 'bg-[#8171D9] text-white'
                  : 'rs-card text-[#22242B] dark:text-zinc-300 hover:border-[#8171D9]/50'
              }`}
            >
              <Sparkles className="w-3.5 h-3.5" />
              <span>کیفیت بالا</span>
            </button>

            <button
              type="button"
              onClick={() => setOnlyFavorites((v) => !v)}
              className={`min-h-[44px] px-3.5 rounded-2xl text-xs font-bold flex items-center justify-center gap-1.5 whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                onlyFavorites
                  ? 'bg-rose-500 text-white'
                  : 'rs-card text-[#22242B] dark:text-zinc-300 hover:border-rose-400/60'
              }`}
            >
              <Heart className={`w-3.5 h-3.5 ${onlyFavorites ? 'fill-current' : ''}`} />
              <span>محبوب‌ها ({formatPersianCount(likedIdSet.size)})</span>
            </button>
          </div>
        </div>

        {/* Genre Interactive Filter Strip */}
        <div className="flex items-center gap-2 overflow-x-auto pb-1 no-scrollbar">
          <button
            type="button"
            onClick={() => setGenre('all')}
            className={`min-h-[40px] px-4 py-1.5 rounded-full text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
              genre === 'all'
                ? 'bg-[#39C9AD] text-white'
                : 'rs-card text-[#22242B] dark:text-zinc-300 hover:border-[#39C9AD]/50'
            }`}
          >
            همه سبک‌ها
          </button>
          {genreOptions.map((g) => {
            const active = genre === g.code;
            return (
              <button
                key={g.code}
                type="button"
                onClick={() => setGenre(g.code)}
                className={`min-h-[40px] px-4 py-1.5 rounded-full text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                  active
                    ? 'bg-[#39C9AD] text-white'
                    : 'rs-card text-[#22242B] dark:text-zinc-300 hover:border-[#39C9AD]/50'
                }`}
              >
                {g.label}
              </button>
            );
          })}
          {hasActiveFilters && (
            <button
              type="button"
              onClick={resetFilters}
              className="min-h-[40px] px-3.5 py-1.5 rounded-full text-xs font-bold whitespace-nowrap shrink-0 text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 flex items-center gap-1 cursor-pointer"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              <span>پاک کردن</span>
            </button>
          )}
        </div>
      </div>

      {/* States */}
      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-3">
          {Array.from({ length: 9 }).map((_, idx) => (
            <div
              key={idx}
              className="rs-card rounded-2xl p-3 flex items-center gap-3 animate-pulse"
            >
              <div className="w-12 h-12 rounded-2xl bg-[#EEEEF2] dark:bg-zinc-800 shrink-0" />
              <div className="flex-1 space-y-2">
                <div className="h-3.5 w-2/3 rounded bg-[#EEEEF2] dark:bg-zinc-800" />
                <div className="h-2.5 w-1/2 rounded bg-[#EEEEF2] dark:bg-zinc-800" />
              </div>
            </div>
          ))}
        </div>
      ) : error ? (
        <div className="rs-card rounded-3xl p-8 text-center space-y-3">
          <p className="text-sm text-[#22242B] dark:text-zinc-200 font-bold">{error}</p>
          <button
            type="button"
            onClick={() => setReloadKey((k) => k + 1)}
            className="min-h-[44px] px-5 rounded-full bg-[#39C9AD] text-white text-xs font-bold hover:opacity-90 transition-opacity cursor-pointer"
          >
            تلاش مجدد
          </button>
        </div>
      ) : filtered.length === 0 ? (
        <div className="rs-card rounded-3xl p-10 text-center space-y-3">
          <p className="text-sm font-bold text-[#22242B] dark:text-zinc-200">
            {onlyFavorites && likedIdSet.size === 0
              ? 'هنوز رادیوی بین‌المللی را به علاقه‌مندی‌ها اضافه نکرده‌اید.'
              : 'ایستگاهی با این فیلترها پیدا نشد.'}
          </p>
          {hasActiveFilters && (
            <button
              type="button"
              onClick={resetFilters}
              className="min-h-[40px] px-4 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 text-xs font-bold text-[#22242B] dark:text-zinc-200 hover:opacity-90 cursor-pointer"
            >
              نمایش همه ایستگاه‌ها
            </button>
          )}
        </div>
      ) : (
        <>
          <div dir="ltr" className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-3">
            {visibleStations.map((station) => {
              const uid = `intl:${station.id}`;
              const isCurrent = currentItem?.uid === uid;
              const isThisPlaying = isCurrent && isPlaying;
              const isThisBuffering = isCurrent && isBuffering;
              const liked = likedIdSet.has(uid);
              const countryLabel = getCountryLabel(station.c, station.cn);
              const genreLabel = getGenreLabel(station.g);
              const langLabel = getLanguageLabel(station.l);

              const handlePlay = () => {
                if (isCurrent) {
                  togglePlay();
                } else {
                  playItem(stationToPlayable(station));
                }
              };

              return (
                <div
                  key={station.id}
                  dir="ltr"
                  className={`rs-card rounded-2xl p-2.5 flex items-center gap-2.5 transition-colors ${
                    isCurrent
                      ? 'border-[#39C9AD] bg-[#E5F8F3]/40 dark:bg-[#39C9AD]/10'
                      : 'hover:border-[#39C9AD]/45'
                  }`}
                >
                  <button
                    type="button"
                    onClick={handlePlay}
                    className="flex items-center gap-3 min-w-0 flex-1 text-left cursor-pointer min-h-[48px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#39C9AD]/60 rounded-xl"
                  >
                    <StationAvatar station={station} isPlaying={isThisPlaying} />
                    <div className="min-w-0 flex-1 space-y-1">
                      <div
                        className={`text-sm font-bold truncate text-left ${
                          isCurrent
                            ? 'text-[#1F9E85] dark:text-[#54D5BD]'
                            : 'text-[#22242B] dark:text-zinc-100'
                        }`}
                      >
                        {station.n}
                      </div>
                      <div className="flex items-center gap-1.5 text-[11px] text-[#9297A3] dark:text-zinc-400 truncate justify-start text-left">
                        <span className="font-mono-num shrink-0">
                          {station.b} kbps
                        </span>
                        <span aria-hidden="true">·</span>
                        <span className="truncate">
                          {getCountryFlag(station.c)} {countryLabel}
                        </span>
                        <span aria-hidden="true">·</span>
                        <span className="truncate">{genreLabel}</span>
                        <span aria-hidden="true">·</span>
                        <span className="truncate">{langLabel}</span>
                      </div>
                    </div>
                  </button>

                  <div className="flex items-center shrink-0">
                    <button
                      type="button"
                      aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
                      onClick={() => toggleLike(stationToPlayable(station))}
                      className={`w-11 h-11 rounded-full flex items-center justify-center transition-colors cursor-pointer ${
                        liked
                          ? 'text-rose-500 hover:bg-rose-50 dark:hover:bg-rose-500/15'
                          : 'text-[#9297A3] hover:text-rose-500 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800'
                      }`}
                    >
                      <Heart className={`w-4 h-4 ${liked ? 'fill-current' : ''}`} />
                    </button>

                    <button
                      type="button"
                      aria-label={isThisPlaying ? 'توقف' : 'پخش'}
                      onClick={handlePlay}
                      className={`w-10 h-10 rounded-full flex items-center justify-center transition-colors cursor-pointer ${
                        isCurrent
                          ? 'bg-[#39C9AD] text-white'
                          : 'bg-[#F7F8FA] dark:bg-zinc-800 text-[#22242B] dark:text-zinc-200 hover:bg-[#39C9AD] hover:text-white'
                      }`}
                    >
                      {isThisBuffering ? (
                        <Loader2 className="w-4 h-4 animate-spin" />
                      ) : isThisPlaying ? (
                        <Pause className="w-4 h-4 fill-current" />
                      ) : (
                        <Play className="w-4 h-4 fill-current ml-[1px]" />
                      )}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>

          {remaining > 0 && (
            <div className="pt-2 flex justify-center">
              <button
                type="button"
                onClick={() => setVisibleCount((n) => n + PAGE_SIZE)}
                className="min-h-[44px] px-6 rounded-full rs-card text-xs font-bold text-[#22242B] dark:text-zinc-100 hover:border-[#39C9AD] hover:text-[#39C9AD] transition-colors cursor-pointer"
              >
                نمایش {formatPersianCount(Math.min(PAGE_SIZE, remaining))} ایستگاه دیگر (
                {formatPersianCount(remaining)} باقی‌مانده)
              </button>
            </div>
          )}
        </>
      )}
    </section>
  );
};
