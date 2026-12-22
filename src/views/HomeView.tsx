import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Clock3,
  Disc3,
  Flame,
  Guitar,
  Headphones,
  Mic,
  Music2,
  Pause,
  Play,
  Shuffle,
  Sparkles,
  User,
  Waves,
} from 'lucide-react';
import { Artwork } from '../components/Artwork';
import { BannerSlot } from '../components/BannerSlot';
import { ChannelBannerCard } from '../components/ChannelBanner';
import { InternationalRadioCarousel } from '../components/InternationalRadioCarousel';
import {
  MEDIA_GRID_CLASS,
  MEDIA_RAIL_ITEM_CLASS,
  MediaCard,
  PLAYLIST_RAIL_ITEM_CLASS,
} from '../components/MediaCard';
import { TrackRow } from '../components/TrackRow';
import { usePlayer } from '../context/PlayerContext';
import { trackToPlayable } from '../services/radioApi';
import type {
  AppLanguage,
  AppTab,
  BannerSlotId,
  CentralBannerSlot,
  DetailView,
  ExploreSection,
  PlayableItem,
  RadioAlbum,
  RadioArtist,
  RadioAudiobook,
  RadioChannel,
  RadioGenre,
  RadioPodcast,
  RadioTrack,
} from '../types/radio';
import { formatDuration } from '../utils/lyrics';

interface HomeViewProps {
  language: AppLanguage;
  liveChannels: RadioChannel[];
  playlists: RadioChannel[];
  featuredTracks: RadioTrack[];
  recentTracks: RadioTrack[];
  popularTracks: RadioTrack[];
  albums: RadioAlbum[];
  artists: RadioArtist[];
  genres: RadioGenre[];
  podcasts: RadioPodcast[];
  audiobooks: RadioAudiobook[];
  bannerSlots: Partial<Record<BannerSlotId, CentralBannerSlot>>;
  onNavigateTab: (tab: AppTab) => void;
  onNavigateExplore: (section: ExploreSection) => void;
  onSelectGenre: (genreSlug: string) => void;
  onOpenDetail: (detail: DetailView) => void;
}

interface CategoryShortcut {
  id: string;
  labelFa: string;
  labelEn: string;
  icon: React.ComponentType<{ className?: string }>;
  circleClass: string;
  action: 'playlist' | 'genre' | 'spoken' | 'explore';
  target: string;
}

const CATEGORY_SHORTCUTS: CategoryShortcut[] = [
  {
    id: 'pop',
    labelFa: 'پاپ',
    labelEn: 'Pop',
    icon: Flame,
    circleClass: 'bg-[#E5F8F3] text-[#28A88F] dark:bg-[#39C9AD]/18 dark:text-[#54D5BD]',
    action: 'playlist',
    target: 'pop',
  },
  {
    id: 'rock',
    labelFa: 'راک',
    labelEn: 'Rock',
    icon: Guitar,
    circleClass: 'bg-[#F0EDFC] text-[#8171D9] dark:bg-[#8171D9]/20 dark:text-[#A89CF0]',
    action: 'playlist',
    target: 'rock',
  },
  {
    id: 'classical',
    labelFa: 'کلاسیک',
    labelEn: 'Classical',
    icon: Music2,
    circleClass: 'bg-[#FEF3C7] text-[#D97706] dark:bg-amber-500/18 dark:text-amber-300',
    action: 'genre',
    target: 'classical',
  },
  {
    id: 'traditional',
    labelFa: 'سنتی',
    labelEn: 'Traditional',
    icon: Sparkles,
    circleClass: 'bg-[#E5F8F3] text-[#28A88F] dark:bg-[#39C9AD]/18 dark:text-[#54D5BD]',
    action: 'playlist',
    target: 'sonati',
  },
  {
    id: 'electronic',
    labelFa: 'الکترونیک',
    labelEn: 'Electronic',
    icon: Waves,
    circleClass: 'bg-[#E0F2FE] text-[#0284C7] dark:bg-sky-500/18 dark:text-sky-300',
    action: 'genre',
    target: 'electronic',
  },
  {
    id: 'jazz',
    labelFa: 'جاز',
    labelEn: 'Jazz',
    icon: Disc3,
    circleClass: 'bg-[#F0EDFC] text-[#8171D9] dark:bg-[#8171D9]/20 dark:text-[#A89CF0]',
    action: 'genre',
    target: 'jazz',
  },
  {
    id: 'relaxing',
    labelFa: 'آرامش',
    labelEn: 'Relaxing',
    icon: Headphones,
    circleClass: 'bg-[#E5F8F3] text-[#28A88F] dark:bg-[#39C9AD]/18 dark:text-[#54D5BD]',
    action: 'playlist',
    target: 'relax',
  },
  {
    id: 'podcasts',
    labelFa: 'پادکست',
    labelEn: 'Podcasts',
    icon: Mic,
    circleClass: 'bg-[#F0EDFC] text-[#8171D9] dark:bg-[#8171D9]/20 dark:text-[#A89CF0]',
    action: 'spoken',
    target: 'spoken',
  },
];

export const HomeView: React.FC<HomeViewProps> = ({
  language,
  liveChannels,
  playlists,
  featuredTracks,
  recentTracks,
  popularTracks,
  artists,
  genres,
  podcasts,
  audiobooks,
  bannerSlots,
  onNavigateTab,
  onNavigateExplore,
  onSelectGenre,
  onOpenDetail,
}) => {
  const {
    currentItem,
    isPlaying,
    recentItems,
    resumeItems,
    recentPlaylistSlugs,
    playItem,
    playLiveChannel,
    togglePlay,
    openArtistProfile,
  } = usePlayer();

  const [heroIdx, setHeroIdx] = useState(0);
  const [playlistRailPaused, setPlaylistRailPaused] = useState(false);
  const [artistsRailPaused, setArtistsRailPaused] = useState(false);
  const playlistsRailRef = useRef<HTMLDivElement | null>(null);
  const liveRailRef = useRef<HTMLDivElement | null>(null);
  const artistsRailRef = useRef<HTMLDivElement | null>(null);
  const newMusicRailRef = useRef<HTMLDivElement | null>(null);
  const isFa = language === 'fa';

  // Combine latest selected tracks (/home/featured + /tracks/recent) for the Hero
  const heroTracks = useMemo<PlayableItem[]>(() => {
    const merged: RadioTrack[] = [];
    const seen = new Set<number>();
    for (const t of [...featuredTracks, ...recentTracks, ...popularTracks]) {
      if (t && !seen.has(t.id)) {
        seen.add(t.id);
        merged.push(t);
      }
    }
    return merged.slice(0, 8).map(trackToPlayable);
  }, [featuredTracks, recentTracks, popularTracks]);

  const activeHeroTrack = heroTracks[heroIdx] || heroTracks[0] || null;
  const isHeroPlaying = Boolean(
    activeHeroTrack && currentItem?.uid === activeHeroTrack.uid && isPlaying
  );

  const popularPlayables = useMemo(() => popularTracks.map(trackToPlayable), [popularTracks]);
  const newMusicPlayables = useMemo<PlayableItem[]>(() => {
    const seen = new Set<number>();
    const out: PlayableItem[] = [];
    for (const t of recentTracks) {
      if (t && !seen.has(t.id)) {
        seen.add(t.id);
        out.push(trackToPlayable(t));
      }
      if (out.length >= 10) break;
    }
    return out;
  }, [recentTracks]);
  const recentPlaylistRank = useMemo(() => {
    const map = new Map<string, number>();
    recentPlaylistSlugs.forEach((slug, idx) => map.set(slug, idx));
    return map;
  }, [recentPlaylistSlugs]);

  const parentPlaylists = useMemo(() => {
    const parents = playlists.filter((p) => !p.parent_id);
    if (recentPlaylistRank.size === 0) return parents;
    return [...parents].sort((a, b) => {
      const ra = recentPlaylistRank.has(a.slug) ? recentPlaylistRank.get(a.slug)! : Number.MAX_SAFE_INTEGER;
      const rb = recentPlaylistRank.has(b.slug) ? recentPlaylistRank.get(b.slug)! : Number.MAX_SAFE_INTEGER;
      return ra - rb;
    });
  }, [playlists, recentPlaylistRank]);

  const carouselPlaylists = useMemo(() => parentPlaylists, [parentPlaylists]);

  // Gentle auto-slide for the single-row Home playlists carousel (pauses on hover/touch/reduced motion)
  useEffect(() => {
    if (playlistRailPaused || carouselPlaylists.length <= 1) return;
    if (
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    ) {
      return;
    }
    const timer = window.setInterval(() => {
      const el = playlistsRailRef.current;
      if (!el) return;
      const maxScroll = el.scrollWidth - el.clientWidth;
      if (maxScroll <= 16) return;
      const step = 288;
      if (isFa) {
        // In RTL browsers, scrollLeft starts at 0 and moves negative toward -maxScroll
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
    }, 4500);
    return () => window.clearInterval(timer);
  }, [carouselPlaylists.length, isFa, playlistRailPaused]);

  // Gentle auto-slide for the single-row Featured Artists carousel (pauses on hover/touch/reduced motion)
  useEffect(() => {
    if (artistsRailPaused || artists.length <= 1) return;
    if (
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    ) {
      return;
    }
    const timer = window.setInterval(() => {
      const el = artistsRailRef.current;
      if (!el) return;
      const maxScroll = el.scrollWidth - el.clientWidth;
      if (maxScroll <= 16) return;
      const step = 160;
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
    }, 4200);
    return () => window.clearInterval(timer);
  }, [artists.length, isFa, artistsRailPaused]);

  const cleanGenres = useMemo(
    () => genres.filter((g) => g.name && !g.name.toLowerCase().startsWith('lang:')).slice(0, 8),
    [genres]
  );

  const handleCategoryClick = (cat: CategoryShortcut) => {
    if (cat.action === 'spoken') {
      onNavigateTab('spoken');
      return;
    }
    if (cat.action === 'playlist') {
      const matched = playlists.find((p) => p.slug.toLowerCase() === cat.target);
      if (matched) {
        onOpenDetail({
          type: 'playlist',
          slug: matched.slug,
          title: matched.name,
          channel: matched,
        });
        return;
      }
      onNavigateExplore('categories');
      return;
    }
    if (cat.action === 'genre') {
      onSelectGenre(cat.target);
      return;
    }
    onNavigateExplore('categories');
  };

  const handlePlayPopularAll = () => {
    if (popularPlayables.length > 0) {
      playItem(popularPlayables[0], popularPlayables);
    }
  };

  const handleShufflePopular = () => {
    if (popularPlayables.length === 0) return;
    const shuffled = [...popularPlayables].sort(() => Math.random() - 0.5);
    playItem(shuffled[0], shuffled);
  };

  const scrollRail = (ref: React.RefObject<HTMLDivElement | null>, direction: 'prev' | 'next') => {
    if (!ref.current) return;
    const delta = isFa ? (direction === 'next' ? -340 : 340) : direction === 'next' ? 340 : -340;
    ref.current.scrollBy({ left: delta, behavior: 'smooth' });
  };

  return (
    <div className="space-y-8">
      {/* Circular Category Shortcuts (No greeting / no stats) */}
      <section aria-label={isFa ? 'دسته‌بندی‌های سریع' : 'Music Categories'} className="space-y-3">
        <div className="flex items-center justify-between gap-4">
          <h2 className="text-base sm:text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
            {isFa ? 'دسته‌بندی موسیقی' : 'Categories'}
          </h2>
          <button
            type="button"
            onClick={() => onNavigateExplore('categories')}
            className="text-xs font-bold text-[#39C9AD] hover:text-[#28A88F] dark:hover:text-[#54D5BD] flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
          >
            <span>{isFa ? 'همه دسته‌ها' : 'All Categories'}</span>
            <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
          </button>
        </div>

        <div className="grid grid-cols-4 sm:grid-cols-8 gap-3 sm:gap-4">
          {CATEGORY_SHORTCUTS.map((cat) => {
            const Icon = cat.icon;
            return (
              <button
                key={cat.id}
                type="button"
                onClick={() => handleCategoryClick(cat)}
                className="group flex flex-col items-center gap-2 py-1 cursor-pointer"
              >
                <span
                  className={`w-14 h-14 sm:w-16 sm:h-16 rounded-full flex items-center justify-center shadow-[0_4px_14px_rgba(34,36,43,0.05)] group-hover:scale-105 transition-transform duration-200 ${cat.circleClass}`}
                >
                  <Icon className="w-6 h-6" />
                </span>
                <span className="text-xs font-semibold text-[#22242B] dark:text-zinc-200 group-hover:text-[#39C9AD] transition-colors whitespace-nowrap">
                  {isFa ? cat.labelFa : cat.labelEn}
                </span>
              </button>
            );
          })}
        </div>
      </section>

      {/* HERO SECTION: Latest Featured / Selected Music */}
      {activeHeroTrack && (
        <section
          aria-label={isFa ? 'جدیدترین موزیک‌های منتخب' : 'Latest Featured Music'}
          className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-[#28A88F] via-[#39C9AD] to-[#8171D9] text-white shadow-[0_14px_40px_rgba(57,201,173,0.24)]"
        >
          <div className="p-5 sm:p-7 lg:p-8 flex flex-col lg:flex-row lg:items-center justify-between gap-6">
            {/* Active Featured Track Details */}
            <div className="flex flex-col sm:flex-row sm:items-center gap-5 min-w-0 flex-1">
              <button
                type="button"
                onClick={() =>
                  isHeroPlaying
                    ? togglePlay()
                    : playItem(activeHeroTrack, heroTracks)
                }
                className="relative w-36 h-36 sm:w-44 sm:h-44 shrink-0 rounded-2xl overflow-hidden shadow-2xl ring-2 ring-white/30 group cursor-pointer self-center sm:self-auto"
              >
                <Artwork
                  src={activeHeroTrack.coverUrl}
                  alt={activeHeroTrack.title}
                  className="w-full h-full group-hover:scale-105 transition-transform duration-300"
                  rounded="rounded-2xl"
                />
                <span className="absolute inset-0 bg-black/25 flex items-center justify-center opacity-0 group-hover:opacity-100 transition-opacity">
                  <span className="w-12 h-12 rounded-full bg-white text-[#22242B] flex items-center justify-center shadow-lg">
                    {isHeroPlaying ? (
                      <Pause className="w-5 h-5 fill-[#22242B]" />
                    ) : (
                      <Play className="w-5 h-5 fill-[#22242B]" />
                    )}
                  </span>
                </span>
              </button>

              <div className="min-w-0 flex-1 space-y-3 text-center sm:text-right">
                <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/20 backdrop-blur-sm text-[11px] font-bold">
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>{isFa ? 'جدیدترین موزیک منتخب' : 'Latest Featured Track'}</span>
                </span>

                <div className="space-y-1">
                  <h1 className="text-2xl sm:text-3xl font-extrabold leading-tight truncate">
                    {activeHeroTrack.title}
                  </h1>
                  <div className="flex flex-wrap items-center justify-center sm:justify-start gap-2 text-sm text-white/95">
                    <button
                      type="button"
                      onClick={() =>
                        openArtistProfile(activeHeroTrack.artist, activeHeroTrack.artistSlug)
                      }
                      className="inline-flex items-center gap-1.5 font-bold hover:underline cursor-pointer"
                    >
                      <User className="w-4 h-4 opacity-90" />
                      <span>{activeHeroTrack.artist}</span>
                    </button>
                    {activeHeroTrack.subtitle && (
                      <>
                        <span aria-hidden="true">·</span>
                        <span className="text-white/80 truncate">{activeHeroTrack.subtitle}</span>
                      </>
                    )}
                    {activeHeroTrack.durationSeconds ? (
                      <>
                        <span aria-hidden="true">·</span>
                        <span className="font-mono-num text-xs text-white/85">
                          {formatDuration(activeHeroTrack.durationSeconds)}
                        </span>
                      </>
                    ) : null}
                  </div>
                </div>

                <div className="flex flex-wrap items-center justify-center sm:justify-start gap-2.5 pt-1">
                  <button
                    type="button"
                    onClick={() =>
                      isHeroPlaying
                        ? togglePlay()
                        : playItem(activeHeroTrack, heroTracks)
                    }
                    className="min-h-[44px] inline-flex items-center gap-2 rounded-full bg-white text-[#22242B] hover:bg-[#F7F8FA] px-6 py-2.5 text-sm font-extrabold shadow-lg transition-all active:scale-[0.98] whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    {isHeroPlaying ? (
                      <Pause className="w-4 h-4 fill-[#22242B]" />
                    ) : (
                      <Play className="w-4 h-4 fill-[#22242B]" />
                    )}
                    <span>
                      {isHeroPlaying
                        ? isFa
                          ? 'توقف پخش'
                          : 'Pause'
                        : isFa
                        ? 'پخش موزیک'
                        : 'Play Track'}
                    </span>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      const shuffled = [...heroTracks].sort(() => Math.random() - 0.5);
                      if (shuffled.length > 0) playItem(shuffled[0], shuffled);
                    }}
                    className="min-h-[44px] inline-flex items-center gap-2 rounded-full bg-white/15 hover:bg-white/25 border border-white/25 px-4 py-2.5 text-xs font-bold text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    <Shuffle className="w-3.5 h-3.5" />
                    <span>{isFa ? 'پخش منتخب‌ها' : 'Shuffle Picks'}</span>
                  </button>
                </div>
              </div>
            </div>

            {/* Latest Featured Music Selector Queue (right/left column inside Hero) */}
            {heroTracks.length > 1 && (
              <div className="lg:w-72 shrink-0 rounded-2xl bg-black/15 backdrop-blur-md border border-white/15 p-3 space-y-1.5">
                <p className="px-1.5 text-[11px] font-bold text-white/85">
                  {isFa ? 'تازه‌های منتخب دیگر' : 'More Selected Tracks'}
                </p>
                <div className="space-y-1 max-h-48 overflow-y-auto no-scrollbar">
                  {heroTracks.slice(0, 5).map((tr, i) => {
                    const selected = i === heroIdx;
                    const playingThis = currentItem?.uid === tr.uid && isPlaying;
                    return (
                      <button
                        key={tr.uid}
                        type="button"
                        onClick={() => {
                          setHeroIdx(i);
                          playItem(tr, heroTracks);
                        }}
                        className={`w-full flex items-center gap-2.5 p-1.5 rounded-xl text-right transition-colors cursor-pointer ${
                          selected
                            ? 'bg-white text-[#22242B]'
                            : 'hover:bg-white/15 text-white'
                        }`}
                      >
                        <Artwork
                          src={tr.coverUrl}
                          alt={tr.title}
                          className="w-9 h-9 shrink-0"
                          rounded="rounded-lg"
                        />
                        <div className="min-w-0 flex-1">
                          <p className="text-xs font-bold truncate">{tr.title}</p>
                          <p
                            className={`text-[10px] truncate ${
                              selected ? 'text-[#9297A3]' : 'text-white/75'
                            }`}
                          >
                            {tr.artist}
                          </p>
                        </div>
                        <span
                          className={`w-6 h-6 rounded-full flex items-center justify-center shrink-0 ${
                            selected
                              ? 'bg-[#39C9AD] text-white'
                              : 'bg-white/15 text-white'
                          }`}
                        >
                          {playingThis ? (
                            <Pause className="w-3 h-3 fill-current" />
                          ) : (
                            <Play className="w-3 h-3 fill-current" />
                          )}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>
            )}
          </div>
        </section>
      )}

      {/* New Music Visual Banners Carousel */}
      {newMusicPlayables.length > 0 && (
        <section
          aria-label={isFa ? 'بنر موزیک‌های جدید' : 'New Music Releases'}
          className="space-y-4"
        >
          <div className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-2 min-w-0">
              <Sparkles className="w-5 h-5 text-[#39C9AD] shrink-0" />
              <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100 truncate">
                {isFa ? 'موزیک‌های جدید' : 'New Releases'}
              </h2>
            </div>

            <div className="flex items-center gap-2 shrink-0">
              <div className="hidden md:flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => scrollRail(newMusicRailRef, 'prev')}
                  aria-label="قبلی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => scrollRail(newMusicRailRef, 'next')}
                  aria-label="بعدی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
              </div>
              <button
                type="button"
                onClick={() => onNavigateExplore('tracks')}
                className="min-h-[38px] px-2 text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
              >
                <span>{isFa ? 'مشاهده همه' : 'View All'}</span>
                <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
              </button>
            </div>
          </div>

          <div
            ref={newMusicRailRef}
            className="flex gap-3.5 sm:gap-4 overflow-x-auto pb-2 scroll-smooth snap-x snap-mandatory no-scrollbar"
          >
            {newMusicPlayables.map((track) => {
              const isCurrent = currentItem?.uid === track.uid;
              const isThisPlaying = isCurrent && isPlaying;
              return (
                <article
                  key={`new-banner-${track.uid}`}
                  className={`group relative w-[276px] sm:w-[324px] h-[148px] sm:h-[164px] shrink-0 snap-start rounded-3xl overflow-hidden shadow-[0_8px_24px_rgba(34,36,43,0.12)] transition-transform duration-200 hover:-translate-y-0.5 ${
                    isCurrent ? 'ring-2 ring-[#39C9AD] ring-offset-2 ring-offset-transparent' : ''
                  }`}
                >
                  <button
                    type="button"
                    onClick={() =>
                      isCurrent ? togglePlay() : playItem(track, newMusicPlayables)
                    }
                    className="absolute inset-0 w-full h-full cursor-pointer text-right"
                    aria-label={
                      isThisPlaying ? `توقف ${track.title}` : `پخش ${track.title}`
                    }
                  >
                    <Artwork
                      src={track.coverUrl}
                      alt={track.title}
                      className="w-full h-full group-hover:scale-105 transition-transform duration-500"
                      rounded="rounded-none"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-[#11141B]/95 via-[#11141B]/50 to-[#11141B]/15" />
                    <div className="absolute inset-0 bg-gradient-to-l from-[#11141B]/70 via-transparent to-transparent" />
                  </button>

                  <div className="relative z-10 h-full p-4 flex flex-col justify-between pointer-events-none">
                    <div className="flex items-start justify-between gap-2">
                      <span className="inline-flex items-center gap-1 text-[11px] font-bold text-[#7FE3CF] bg-black/35 backdrop-blur-sm px-2.5 py-1 rounded-full">
                        <Sparkles className="w-3 h-3" />
                        <span>{isFa ? 'جدید' : 'NEW'}</span>
                      </span>
                      {track.durationSeconds ? (
                        <span className="font-mono-num text-[11px] font-bold text-white/85 bg-black/30 backdrop-blur-sm px-2 py-0.5 rounded-full">
                          {formatDuration(track.durationSeconds)}
                        </span>
                      ) : null}
                    </div>

                    <div className="flex items-end justify-between gap-3">
                      <div className="min-w-0 flex-1 space-y-0.5">
                        <h3 className="text-sm sm:text-base font-extrabold text-white truncate">
                          {track.title}
                        </h3>
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            openArtistProfile(track.artist, track.artistSlug);
                          }}
                          className="pointer-events-auto text-xs font-semibold text-white/80 hover:text-[#7FE3CF] hover:underline truncate block max-w-full cursor-pointer"
                        >
                          {track.artist}
                        </button>
                      </div>

                      <button
                        type="button"
                        onClick={() =>
                          isCurrent ? togglePlay() : playItem(track, newMusicPlayables)
                        }
                        aria-label={isThisPlaying ? 'توقف' : 'پخش'}
                        className={`pointer-events-auto w-11 h-11 rounded-full flex items-center justify-center shrink-0 shadow-lg transition-all active:scale-95 cursor-pointer ${
                          isCurrent
                            ? 'bg-[#39C9AD] text-white'
                            : 'bg-white text-[#22242B] group-hover:bg-[#39C9AD] group-hover:text-white'
                        }`}
                      >
                        {isThisPlaying ? (
                          <Pause className="w-4 h-4 fill-current" />
                        ) : (
                          <Play className="w-4 h-4 fill-current ml-[1px]" />
                        )}
                      </button>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        </section>
      )}

      {/* Continue Listening Shelf (Saved Podcast & Audiobook Resume Positions) */}
      {resumeItems.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-2">
              <Play className="w-5 h-5 text-[#39C9AD] fill-[#39C9AD] shrink-0" />
              <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'ادامه شنیدن' : 'Continue Listening'}
              </h2>
            </div>
            <button
              type="button"
              onClick={() => onNavigateTab('spoken')}
              className="text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <span>{isFa ? 'پادکست و کتاب' : 'Podcasts & Books'}</span>
              <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
            </button>
          </div>

          <div className="flex gap-4 overflow-x-auto pb-2 snap-x snap-mandatory no-scrollbar">
            {resumeItems.slice(0, 10).map((entry) => {
              const active = currentItem?.uid === entry.uid;
              const pct =
                entry.duration > 0
                  ? Math.min(100, Math.max(4, Math.round((entry.position / entry.duration) * 100)))
                  : 0;
              const remMin =
                entry.duration > 0
                  ? Math.max(1, Math.ceil((entry.duration - entry.position) / 60))
                  : 0;
              const subtitle =
                remMin > 0
                  ? isFa
                    ? `${remMin} دقیقه مانده`
                    : `${remMin}m left`
                  : entry.item.artist;
              return (
                <div key={entry.uid} className={`${MEDIA_RAIL_ITEM_CLASS} flex flex-col gap-1.5`}>
                  <MediaCard
                    image={entry.item.coverUrl}
                    title={entry.item.title}
                    subtitle={subtitle}
                    active={active}
                    isPlaying={active && isPlaying}
                    showPlayButton
                    onClick={() =>
                      active
                        ? togglePlay()
                        : playItem(
                            entry.item,
                            resumeItems.map((r) => r.item)
                          )
                    }
                  />
                  {pct > 0 && (
                    <div className="h-1.5 w-full rounded-full bg-[#EEEEF2] dark:bg-zinc-800 overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#39C9AD]"
                        style={{ width: `${pct}%` }}
                      />
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Recently Played Horizontal Shelf */}
      {recentItems.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-2">
              <Clock3 className="w-5 h-5 text-[#8171D9] shrink-0" />
              <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'اخیراً پخش شده' : 'Recently Played'}
              </h2>
            </div>
            <button
              type="button"
              onClick={() => onNavigateTab('library')}
              className="text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <span>{isFa ? 'کتابخانه من' : 'My Library'}</span>
              <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
            </button>
          </div>

          <div className="flex gap-4 overflow-x-auto pb-2 snap-x snap-mandatory no-scrollbar">
            {recentItems.slice(0, 10).map((item) => {
              const active = currentItem?.uid === item.uid;
              return (
                <div key={item.uid} className={MEDIA_RAIL_ITEM_CLASS}>
                  <MediaCard
                    image={item.coverUrl}
                    title={item.title}
                    subtitle={item.artist}
                    active={active}
                    isPlaying={active && isPlaying}
                    showPlayButton
                    onClick={() => (active ? togglePlay() : playItem(item, recentItems))}
                  />
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Featured Playlists Carousel + Spotlight Hubs (Promoted High on Home, Recently Played First) */}
      {parentPlaylists.length > 0 && (
        <section
          aria-label={isFa ? 'پلی‌لیست‌های برگزیده' : 'Featured Playlists'}
          className="space-y-4"
        >
          <div className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-2 min-w-0">
              <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100 truncate">
                {isFa ? 'پلی‌لیست‌های برگزیده' : 'Featured Playlists'}
              </h2>
            </div>

            <div className="flex items-center gap-2 shrink-0">
              <div className="hidden md:flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => scrollRail(playlistsRailRef, 'prev')}
                  aria-label="قبلی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => scrollRail(playlistsRailRef, 'next')}
                  aria-label="بعدی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
              </div>
              <button
                type="button"
                onClick={() => onNavigateExplore('playlists')}
                className="min-h-[38px] px-2 text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
              >
                <span>{isFa ? 'همه و زیرمجموعه‌ها' : 'All & Sub-Playlists'}</span>
                <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
              </button>
            </div>
          </div>

          <div
            ref={playlistsRailRef}
            onMouseEnter={() => setPlaylistRailPaused(true)}
            onMouseLeave={() => setPlaylistRailPaused(false)}
            onTouchStart={() => setPlaylistRailPaused(true)}
            onTouchEnd={() => setPlaylistRailPaused(false)}
            onFocusCapture={() => setPlaylistRailPaused(true)}
            onBlurCapture={() => setPlaylistRailPaused(false)}
            className="flex gap-3 sm:gap-4 overflow-x-auto pb-2 scroll-smooth snap-x snap-mandatory no-scrollbar items-stretch"
          >
            {carouselPlaylists.map((pl) => {
              const isRecentPl = recentPlaylistRank.has(pl.slug);
              return (
                <div key={`rail-${pl.id}`} className={PLAYLIST_RAIL_ITEM_CLASS}>
                  <ChannelBannerCard
                    channel={pl}
                    isRecent={isRecentPl}
                    onClick={() =>
                      onOpenDetail({
                        type: 'playlist',
                        slug: pl.slug,
                        title: pl.name,
                        channel: pl,
                      })
                    }
                  />
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Central Banner Placements Between Columns (2-Column Slot Pair) */}
      {(bannerSlots.home_pair_1?.enabled || bannerSlots.home_pair_2?.enabled) && (
        <section
          aria-label={isFa ? 'جایگاه بنرهای تبلیغاتی' : 'Advertising Banner Slots'}
          className="grid grid-cols-1 md:grid-cols-2 gap-4"
        >
          <BannerSlot slot={bannerSlots.home_pair_1} onNavigateTab={onNavigateTab} />
          <BannerSlot slot={bannerSlots.home_pair_2} onNavigateTab={onNavigateTab} />
        </section>
      )}

      {/* Featured Artists Single-Row Smooth Carousel (Replaced Albums section) */}
      {artists.length > 0 && (
        <section
          aria-label={isFa ? 'خوانندگان برگزیده' : 'Featured Artists'}
          className="space-y-4"
        >
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100">
              {isFa ? 'خوانندگان برگزیده' : 'Featured Artists'}
            </h2>
            <div className="flex items-center gap-2 shrink-0">
              <div className="hidden md:flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => scrollRail(artistsRailRef, 'prev')}
                  aria-label="قبلی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => scrollRail(artistsRailRef, 'next')}
                  aria-label="بعدی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
              </div>
              <button
                type="button"
                onClick={() => onNavigateExplore('artists')}
                className="min-h-[38px] px-2 text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
              >
                <span>{isFa ? 'همه خوانندگان' : 'All Artists'}</span>
                <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
              </button>
            </div>
          </div>

          <div
            ref={artistsRailRef}
            onMouseEnter={() => setArtistsRailPaused(true)}
            onMouseLeave={() => setArtistsRailPaused(false)}
            onTouchStart={() => setArtistsRailPaused(true)}
            onTouchEnd={() => setArtistsRailPaused(false)}
            onFocusCapture={() => setArtistsRailPaused(true)}
            onBlurCapture={() => setArtistsRailPaused(false)}
            className="flex gap-4 sm:gap-5 overflow-x-auto pb-2 scroll-smooth snap-x snap-mandatory no-scrollbar"
          >
            {artists.slice(0, 18).map((artist) => (
              <button
                key={artist.id}
                type="button"
                onClick={() =>
                  onOpenDetail({ type: 'artist', slug: artist.slug, title: artist.name })
                }
                className="group w-28 sm:w-32 shrink-0 snap-start text-center space-y-2.5 cursor-pointer"
              >
                <div className="p-0.5 rounded-full ring-2 ring-[#EEEEF2] dark:ring-zinc-800 group-hover:ring-[#39C9AD] transition-colors shadow-[0_6px_18px_rgba(34,36,43,0.06)]">
                  <Artwork
                    src={artist.image_url}
                    alt={artist.name}
                    className="w-full aspect-square group-hover:scale-[1.03] transition-transform duration-200"
                    rounded="rounded-full"
                  />
                </div>
                <p className="text-xs sm:text-sm font-bold text-[#22242B] dark:text-zinc-100 group-hover:text-[#39C9AD] transition-colors truncate">
                  {artist.name}
                </p>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Broadcast Split: Popular Tracks Column + Genre Explorer & Column Ad Banner */}
      {(popularPlayables.length > 0 || cleanGenres.length > 0) && (
        <section className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          {popularPlayables.length > 0 && (
            <div className="lg:col-span-8 rounded-3xl rs-card p-3 sm:p-5 lg:p-6 space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-3 px-1 pb-3 border-b border-[#EEEEF2] dark:border-zinc-800/80">
                <div>
                  <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100">
                    {isFa ? 'محبوب‌ترین آهنگ‌ها' : 'Popular Tracks'}
                  </h2>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={handlePlayPopularAll}
                    className="min-h-[40px] inline-flex items-center gap-1.5 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] px-4 py-2 text-xs font-bold text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    <Play className="w-3.5 h-3.5 fill-white" />
                    <span>{isFa ? 'پخش همه' : 'Play All'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={handleShufflePopular}
                    className="min-h-[40px] inline-flex items-center gap-1.5 rounded-full bg-[#F0EDFC] dark:bg-[#8171D9]/20 border border-[#8171D9]/15 dark:border-[#8171D9]/30 hover:bg-[#E4DEFA] dark:hover:bg-[#8171D9]/30 px-4 py-2 text-xs font-bold text-[#8171D9] dark:text-[#B5A9F4] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    <Shuffle className="w-3.5 h-3.5" />
                    <span>{isFa ? 'تصادفی' : 'Shuffle'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => onNavigateExplore('tracks')}
                    className="min-h-[40px] px-2 text-xs font-bold text-[#39C9AD] hover:underline inline-flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    <span>{isFa ? 'بیشتر' : 'More'}</span>
                    <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
                  </button>
                </div>
              </div>

              <div className="space-y-1">
                {popularPlayables.slice(0, 8).map((item, idx) => (
                  <TrackRow
                    key={item.uid}
                    item={item}
                    index={idx}
                    queue={popularPlayables}
                    onArtistClick={(slug, name) =>
                      onOpenDetail({ type: 'artist', slug, title: name })
                    }
                  />
                ))}
              </div>
            </div>
          )}

          {/* Right/Left Column: Genres + Inter-column Ad Banner */}
          <div className="lg:col-span-4 space-y-5">
            {cleanGenres.length > 0 && (
              <div className="rounded-3xl rs-card p-5 space-y-4">
                <div className="flex items-center justify-between gap-2 pb-3 border-b border-[#EEEEF2] dark:border-zinc-800/80">
                  <div className="flex items-center gap-2">
                    <span className="w-8 h-8 rounded-full bg-[#F0EDFC] dark:bg-[#8171D9]/20 text-[#8171D9] flex items-center justify-center shrink-0">
                      <Disc3 className="w-4 h-4" />
                    </span>
                    <h3 className="text-base font-extrabold text-[#22242B] dark:text-zinc-100">
                      {isFa ? 'ژانرهای منتخب' : 'Featured Genres'}
                    </h3>
                  </div>
                  <button
                    type="button"
                    onClick={() => onNavigateExplore('categories')}
                    className="text-xs font-bold text-[#39C9AD] hover:underline whitespace-nowrap shrink-0 cursor-pointer"
                  >
                    {isFa ? 'همه دسته‌ها' : 'See All'}
                  </button>
                </div>

                <div className="grid grid-cols-2 gap-2">
                  {cleanGenres.map((genre) => (
                    <button
                      key={genre.slug}
                      type="button"
                      onClick={() => onSelectGenre(genre.slug)}
                      className="min-h-[42px] px-3.5 py-2 rounded-2xl bg-[#F7F8FA] dark:bg-zinc-900/70 hover:bg-[#E5F8F3] hover:text-[#28A88F] dark:hover:bg-[#39C9AD]/15 dark:hover:text-[#54D5BD] text-right text-xs font-bold text-[#22242B] dark:text-zinc-200 transition-colors truncate cursor-pointer"
                    >
                      {genre.name}
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Central Column Ad Banner Slot */}
            <BannerSlot slot={bannerSlots.home_sidebar} onNavigateTab={onNavigateTab} />
          </div>
        </section>
      )}

      {/* Live Radio Broadcast Strip */}
      {liveChannels.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100">
              {isFa ? 'کانال‌های رادیو زنده' : 'Live Radio Channels'}
            </h2>

            <div className="flex items-center gap-2 shrink-0">
              <div className="hidden md:flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => scrollRail(liveRailRef, 'prev')}
                  aria-label="قبلی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronRight className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => scrollRail(liveRailRef, 'next')}
                  aria-label="بعدی"
                  className="min-h-[38px] min-w-[38px] rounded-full rs-card flex items-center justify-center text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <ChevronLeft className="w-4 h-4" />
                </button>
              </div>
              <button
                type="button"
                onClick={() => onNavigateTab('live')}
                className="min-h-[38px] px-2 text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
              >
                <span>{isFa ? 'نمای کامل' : 'View All'}</span>
                <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
              </button>
            </div>
          </div>

          <div
            ref={liveRailRef}
            className="flex gap-4 overflow-x-auto pb-2 snap-x snap-mandatory no-scrollbar items-stretch"
          >
            {liveChannels.map((ch) => {
              const isCurrent = currentItem?.uid === `live:${ch.slug}`;
              return (
                <div key={ch.id} className={PLAYLIST_RAIL_ITEM_CLASS}>
                  <ChannelBannerCard
                    channel={ch}
                    isLive
                    isActive={isCurrent}
                    isPlaying={isCurrent && isPlaying}
                    onClick={() => {
                      if (isCurrent) {
                        togglePlay();
                      } else {
                        playLiveChannel(ch);
                      }
                    }}
                  />
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* International Live Radio Carousel */}
      <InternationalRadioCarousel
        language={language}
        onViewAll={() => onNavigateTab('live')}
      />

      {/* Wide Central Ad Banner Slot */}
      {bannerSlots.home_mid_wide?.enabled && (
        <section aria-label={isFa ? 'بنر میانی صفحه نخست' : 'Mid-page Banner Slot'}>
          <BannerSlot
            slot={bannerSlots.home_mid_wide}
            layout="wide"
            onNavigateTab={onNavigateTab}
          />
        </section>
      )}

      {/* Podcasts & Audiobooks Preview */}
      {(podcasts.length > 0 || audiobooks.length > 0) && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <div className="flex items-center gap-2">
              <Headphones className="w-5 h-5 text-[#8171D9] shrink-0" />
              <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'پادکست‌ها و کتاب‌های صوتی' : 'Podcasts & Audiobooks'}
              </h2>
            </div>
            <button
              type="button"
              onClick={() => onNavigateTab('spoken')}
              className="text-xs font-bold text-[#39C9AD] hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <span>{isFa ? 'مشاهده همه' : 'View All'}</span>
              <ChevronLeft className={`w-3.5 h-3.5 ${isFa ? '' : 'rotate-180'}`} />
            </button>
          </div>

          <div className={MEDIA_GRID_CLASS}>
            {podcasts.slice(0, 3).map((pod) => (
              <MediaCard
                key={`pod-${pod.id}`}
                image={pod.cover_url || pod.image}
                title={pod.title}
                subtitle="پادکست"
                accent="purple"
                onClick={() =>
                  onOpenDetail({ type: 'podcast', slug: pod.slug, title: pod.title })
                }
              />
            ))}

            {audiobooks.slice(0, 2).map((book) => (
              <MediaCard
                key={`ab-${book.id}`}
                image={book.cover_url || book.image}
                title={book.title}
                subtitle="کتاب صوتی"
                accent="purple"
                onClick={() =>
                  onOpenDetail({ type: 'audiobook', slug: book.slug, title: book.title })
                }
              />
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
