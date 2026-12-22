import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ChevronLeft, ChevronRight, Globe2, Heart, Loader2, Pause, Play } from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import {
  getCountryFlag,
  getCountryLabel,
  getGenreLabel,
  getStationInitials,
  loadInternationalRadios,
  stationToPlayable,
} from '../services/internationalRadio';
import type { AppLanguage, InternationalRadioStation } from '../types/radio';

const CAROUSEL_LIMIT = 24;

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

function pickDiverseFeaturedStations(all: InternationalRadioStation[]): InternationalRadioStation[] {
  const highQuality = all.filter((s) => s.u && s.b >= 128);
  const pool = highQuality.length >= CAROUSEL_LIMIT ? highQuality : all;

  // Prefer stations with artwork first, capped per country for broad global variety
  const withArt = pool.filter((s) => Boolean(s.f));
  const ordered = [...withArt, ...pool.filter((s) => !s.f)];

  const selected: InternationalRadioStation[] = [];
  const usedIds = new Set<string>();
  const countryCount = new Map<string, number>();

  for (const passLimit of [1, 2, 3]) {
    for (const st of ordered) {
      if (selected.length >= CAROUSEL_LIMIT) return selected;
      if (usedIds.has(st.id)) continue;
      const cc = st.c || 'XX';
      const cnt = countryCount.get(cc) || 0;
      if (cnt >= passLimit) continue;
      selected.push(st);
      usedIds.add(st.id);
      countryCount.set(cc, cnt + 1);
    }
  }
  return selected;
}

const CarouselAvatar: React.FC<{ station: InternationalRadioStation; isPlaying: boolean }> = ({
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

interface InternationalRadioCarouselProps {
  language: AppLanguage;
  onViewAll: () => void;
}

export const InternationalRadioCarousel: React.FC<InternationalRadioCarouselProps> = ({
  language,
  onViewAll,
}) => {
  const { currentItem, isPlaying, isBuffering, playItem, togglePlay, toggleLike, likedItems } =
    usePlayer();
  const [stations, setStations] = useState<InternationalRadioStation[]>([]);
  const [paused, setPaused] = useState(false);
  const railRef = useRef<HTMLDivElement | null>(null);
  const isFa = language === 'fa';

  useEffect(() => {
    let active = true;
    loadInternationalRadios()
      .then((data) => {
        if (active) setStations(pickDiverseFeaturedStations(data));
      })
      .catch(() => {
        // Silently omit carousel on Home if offline and uncached
      });
    return () => {
      active = false;
    };
  }, []);

  const likedIdSet = useMemo(() => {
    const s = new Set<string>();
    for (const item of likedItems) {
      if (item.uid.startsWith('intl:')) s.add(item.uid);
    }
    return s;
  }, [likedItems]);

  // Gentle auto-slide matching Home playlists & artists carousels
  useEffect(() => {
    if (paused || stations.length <= 1) return;
    if (
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    ) {
      return;
    }
    const timer = window.setInterval(() => {
      const el = railRef.current;
      if (!el) return;
      const maxScroll = el.scrollWidth - el.clientWidth;
      if (maxScroll <= 16) return;
      const step = 296;
      if (isFa) {
        const nextLeft = el.scrollLeft - step;
        if (Math.abs(nextLeft) >= maxScroll - 8) {
          el.scrollTo({ left: 0, behavior: 'smooth' });
        } else {
          el.scrollBy({ left: -step, behavior: 'smooth' });
        }
      } else {
        const nextLeft = el.scrollLeft + step;
        if (nextLeft >= maxScroll - 8) {
          el.scrollTo({ left: 0, behavior: 'smooth' });
        } else {
          el.scrollBy({ left: step, behavior: 'smooth' });
        }
      }
    }, 4600);
    return () => window.clearInterval(timer);
  }, [paused, stations.length, isFa]);

  const scrollRail = (direction: 'prev' | 'next') => {
    if (!railRef.current) return;
    const delta = isFa ? (direction === 'next' ? -310 : 310) : direction === 'next' ? 310 : -310;
    railRef.current.scrollBy({ left: delta, behavior: 'smooth' });
  };

  if (stations.length === 0) return null;

  return (
    <section
      aria-label={isFa ? 'رادیوهای زنده بین‌المللی' : 'International Live Radios'}
      className="space-y-4"
    >
      <div className="flex items-center justify-between gap-4">
        <div className="flex items-center gap-2 min-w-0">
          <Globe2 className="w-5 h-5 text-[#8171D9] shrink-0" />
          <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100 truncate">
            {isFa ? 'رادیوهای زنده بین‌المللی' : 'International Radios'}
          </h2>
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <div className="hidden md:flex items-center gap-1">
            <button
              type="button"
              onClick={() => scrollRail('prev')}
              aria-label="قبلی"
              className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={() => scrollRail('next')}
              aria-label="بعدی"
              className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
          </div>
          <button
            type="button"
            onClick={onViewAll}
            className="min-h-[38px] px-2 text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
          >
            <span>{isFa ? 'مشاهده همه' : 'View All'}</span>
            <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
          </button>
        </div>
      </div>

      <div
        ref={railRef}
        onMouseEnter={() => setPaused(true)}
        onMouseLeave={() => setPaused(false)}
        onTouchStart={() => setPaused(true)}
        onTouchEnd={() => setPaused(false)}
        onFocusCapture={() => setPaused(true)}
        onBlurCapture={() => setPaused(false)}
        className="flex gap-3 sm:gap-4 overflow-x-auto pb-2 scroll-smooth snap-x snap-mandatory no-scrollbar items-stretch"
      >
        {stations.map((station) => {
          const uid = `intl:${station.id}`;
          const isCurrent = currentItem?.uid === uid;
          const isThisPlaying = isCurrent && isPlaying;
          const isThisBuffering = isCurrent && isBuffering;
          const liked = likedIdSet.has(uid);
          const countryLabel = getCountryLabel(station.c, station.cn);
          const genreLabel = getGenreLabel(station.g);

          const handlePlay = () => {
            if (isCurrent) {
              togglePlay();
            } else {
              const queueItems = stations.map(stationToPlayable);
              playItem(stationToPlayable(station), queueItems);
            }
          };

          return (
            <div
              key={station.id}
              dir="ltr"
              className={`w-[276px] sm:w-[292px] shrink-0 snap-start rs-card rounded-2xl p-2.5 flex items-center gap-2.5 transition-colors ${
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
                <CarouselAvatar station={station} isPlaying={isThisPlaying} />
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
                    <span className="truncate">
                      {getCountryFlag(station.c)} {countryLabel}
                    </span>
                    <span aria-hidden="true">·</span>
                    <span className="truncate">{genreLabel}</span>
                    <span aria-hidden="true">·</span>
                    <span className="font-mono-num shrink-0">{station.b} kbps</span>
                  </div>
                </div>
              </button>

              <div className="flex items-center shrink-0">
                <button
                  type="button"
                  aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
                  onClick={() => toggleLike(stationToPlayable(station))}
                  className={`w-9 h-9 rounded-full flex items-center justify-center transition-colors cursor-pointer ${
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
                  className={`w-9 h-9 rounded-full flex items-center justify-center transition-colors cursor-pointer ${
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
    </section>
  );
};
