import React, { useEffect, useMemo, useState } from 'react';
import {
  Clock3,
  Disc3,
  LayoutGrid,
  ListMusic,
  Loader2,
  Music2,
  Search,
  Sparkles,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { Artwork } from '../components/Artwork';
import { ChannelBannerCard } from '../components/ChannelBanner';
import { TrackRow } from '../components/TrackRow';
import { usePlayer } from '../context/PlayerContext';
import {
  fetchAlbums,
  fetchArtistFacets,
  fetchArtistsPage,
  fetchFeaturedTracks,
  fetchPopularTracks,
  fetchRecentTracks,
  fetchRecommendedTracks,
  searchRadio,
  trackToPlayable,
} from '../services/radioApi';
import type {
  DetailView,
  ExploreSection,
  RadioAlbum,
  RadioArtist,
  RadioChannel,
  RadioGenre,
  RadioTrack,
  SearchResults,
} from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

interface ExploreViewProps {
  initialSection?: ExploreSection;
  initialQuery?: string;
  initialGenre?: string;
  genres: RadioGenre[];
  playlists: RadioChannel[];
  initialAlbums: RadioAlbum[];
  initialPopularTracks: RadioTrack[];
  onOpenDetail: (detail: DetailView) => void;
}

const SEARCH_HISTORY_KEY = 'radiosali_search_history_v1';
const POPULAR_SEARCHES = ['همایون شجریان', 'محسن چاوشی', 'سنتی', 'آرامش', 'پاپ جدید', 'راک'];

const CATEGORY_ICON_PALETTES = [
  'bg-[#39C9AD] text-white shadow-sm shadow-[#39C9AD]/25',
  'bg-[#F47B6B] text-white shadow-sm shadow-[#F47B6B]/25',
  'bg-[#69B1FF] text-white shadow-sm shadow-[#69B1FF]/25',
  'bg-[#8171D9] text-white shadow-sm shadow-[#8171D9]/25',
  'bg-[#F4B740] text-white shadow-sm shadow-[#F4B740]/25',
  'bg-[#54D5BD] text-white shadow-sm shadow-[#54D5BD]/25',
];

function readSearchHistory(): string[] {
  try {
    const raw = localStorage.getItem(SEARCH_HISTORY_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.filter((x) => typeof x === 'string') : [];
  } catch {
    return [];
  }
}

export const ExploreView: React.FC<ExploreViewProps> = ({
  initialSection = 'categories',
  initialQuery = '',
  initialGenre = '',
  genres,
  playlists,
  initialAlbums,
  initialPopularTracks,
  onOpenDetail,
}) => {
  const { downloads, likedItems } = usePlayer();
  const [section, setSection] = useState<ExploreSection>(initialSection);

  useEffect(() => {
    setSection(initialSection);
  }, [initialSection]);

  // 1. Unified Search + History + Offline match
  const [query, setQuery] = useState(initialQuery);
  const [searchLoading, setSearchLoading] = useState(false);
  const [results, setResults] = useState<SearchResults | null>(null);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [searchHistory, setSearchHistory] = useState<string[]>(() => readSearchHistory());

  useEffect(() => {
    if (initialQuery) {
      setQuery(initialQuery);
    }
  }, [initialQuery]);

  // 2. Paginated Artists Directory (8,056+ artists)
  const [artistsList, setArtistsList] = useState<RadioArtist[]>([]);
  const [artistsTotal, setArtistsTotal] = useState<number>(8056);
  const [artistsPage, setArtistsPage] = useState(1);
  const [artistsHasMore, setArtistsHasMore] = useState(true);
  const [artistsLoading, setArtistsLoading] = useState(false);
  const [artistQuery, setArtistQuery] = useState('');
  const [artistGenre, setArtistGenre] = useState(initialGenre);
  const [artistSort, setArtistSort] = useState('popular');
  const [artistGenresFacet, setArtistGenresFacet] = useState<RadioGenre[]>([]);

  useEffect(() => {
    if (initialGenre) {
      setArtistGenre(initialGenre);
    }
  }, [initialGenre]);

  // 3. Albums Directory
  const [albumsList, setAlbumsList] = useState<RadioAlbum[]>(initialAlbums);
  const [albumQuery, setAlbumQuery] = useState('');
  const [albumsLoading, setAlbumsLoading] = useState(false);

  // 4. Playlists Filter
  const [playlistQuery, setPlaylistQuery] = useState('');
  const [playlistHierarchy, setPlaylistHierarchy] = useState<'all' | 'parents' | 'children'>('all');
  const [playlistStyle, setPlaylistStyle] = useState('همه');

  // 5. Music Tracks Explorer
  const [trackCategory, setTrackCategory] = useState<'popular' | 'recent' | 'featured' | 'recommended'>('popular');
  const [popularList] = useState<RadioTrack[]>(initialPopularTracks);
  const [recentList, setRecentList] = useState<RadioTrack[]>([]);
  const [featuredList, setFeaturedList] = useState<RadioTrack[]>([]);
  const [recommendedList, setRecommendedList] = useState<RadioTrack[]>([]);
  const [tracksLoading, setTracksLoading] = useState(false);

  const pushSearchHistory = (term: string) => {
    const clean = term.trim();
    if (clean.length < 2) return;
    setSearchHistory((prev) => {
      const next = [clean, ...prev.filter((x) => x !== clean)].slice(0, 8);
      try {
        localStorage.setItem(SEARCH_HISTORY_KEY, JSON.stringify(next));
      } catch {
        // ignore
      }
      return next;
    });
  };

  const clearSearchHistory = () => {
    setSearchHistory([]);
    try {
      localStorage.removeItem(SEARCH_HISTORY_KEY);
    } catch {
      // ignore
    }
  };

  // Unified search effect
  useEffect(() => {
    if (section !== 'search') return;
    const trimmed = query.trim();
    if (!trimmed) {
      setResults(null);
      setSearchError(null);
      setSearchLoading(false);
      return;
    }

    let active = true;
    setSearchLoading(true);
    setSearchError(null);

    const timer = window.setTimeout(async () => {
      try {
        const res = await searchRadio(trimmed);
        if (active) {
          setResults(res);
          pushSearchHistory(trimmed);
        }
      } catch (err) {
        if (active) {
          setSearchError(err instanceof Error ? err.message : 'خطا در جستجو.');
        }
      } finally {
        if (active) setSearchLoading(false);
      }
    }, 350);

    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [query, section]);

  // Offline / Saved library search matches
  const offlineMatches = useMemo(() => {
    const trimmed = query.trim().toLowerCase();
    if (!trimmed) return [];
    const pool = [
      ...downloads.filter((d) => d.status === 'completed').map((d) => d.item),
      ...likedItems,
    ];
    const seen = new Set<string>();
    return pool.filter((item) => {
      if (seen.has(item.uid)) return false;
      seen.add(item.uid);
      return `${item.title} ${item.artist} ${item.subtitle || ''}`.toLowerCase().includes(trimmed);
    });
  }, [downloads, likedItems, query]);

  // Load artist facets + page 1
  useEffect(() => {
    if (section !== 'artists') return;
    let active = true;

    if (artistGenresFacet.length === 0) {
      fetchArtistFacets()
        .then((f) => {
          if (!active) return;
          const clean = (f.genres || []).filter((g) => !g.name.toLowerCase().startsWith('lang:'));
          setArtistGenresFacet(clean.slice(0, 20));
        })
        .catch(() => {});
    }

    setArtistsLoading(true);
    const timer = window.setTimeout(async () => {
      try {
        const res = await fetchArtistsPage({
          page: 1,
          perPage: 36,
          sort: artistSort,
          q: artistQuery,
          genre: artistGenre,
        });
        if (!active) return;
        setArtistsList(res.data);
        setArtistsTotal(res.total);
        setArtistsPage(1);
        setArtistsHasMore(res.hasMore);
      } catch {
        if (active) setArtistsHasMore(false);
      } finally {
        if (active) setArtistsLoading(false);
      }
    }, 260);

    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [section, artistQuery, artistGenre, artistSort]);

  const loadMoreArtists = async () => {
    if (artistsLoading || !artistsHasMore) return;
    setArtistsLoading(true);
    try {
      const nextPage = artistsPage + 1;
      const res = await fetchArtistsPage({
        page: nextPage,
        perPage: 36,
        sort: artistSort,
        q: artistQuery,
        genre: artistGenre,
      });
      setArtistsList((prev) => {
        const seen = new Set(prev.map((a) => a.id));
        return [...prev, ...res.data.filter((a) => !seen.has(a.id))];
      });
      setArtistsPage(nextPage);
      setArtistsHasMore(res.hasMore);
    } finally {
      setArtistsLoading(false);
    }
  };

  // Albums search/load
  useEffect(() => {
    if (section !== 'albums') return;
    let active = true;
    const trimmed = albumQuery.trim();
    if (!trimmed && albumsList.length > 0) return;

    setAlbumsLoading(true);
    const timer = window.setTimeout(async () => {
      try {
        const data = await fetchAlbums(60, trimmed);
        if (active) setAlbumsList(data);
      } finally {
        if (active) setAlbumsLoading(false);
      }
    }, 280);

    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [section, albumQuery]);

  // Tracks category loader
  useEffect(() => {
    if (section !== 'tracks') return;
    let active = true;

    async function loadCat() {
      if (trackCategory === 'popular' && popularList.length > 0) return;
      if (trackCategory === 'recent' && recentList.length > 0) return;
      if (trackCategory === 'featured' && featuredList.length > 0) return;
      if (trackCategory === 'recommended' && recommendedList.length > 0) return;

      setTracksLoading(true);
      try {
        if (trackCategory === 'recent') {
          const data = await fetchRecentTracks(60);
          if (active) setRecentList(data);
        } else if (trackCategory === 'featured') {
          const data = await fetchFeaturedTracks(30);
          if (active) setFeaturedList(data);
        } else if (trackCategory === 'recommended') {
          const data = await fetchRecommendedTracks(30);
          if (active) setRecommendedList(data);
        } else {
          await fetchPopularTracks(60);
        }
      } finally {
        if (active) setTracksLoading(false);
      }
    }

    loadCat();
    return () => {
      active = false;
    };
  }, [section, trackCategory]);

  const parentPlaylistsCount = useMemo(
    () => playlists.filter((p) => !p.parent_id).length,
    [playlists]
  );
  const childPlaylistsCount = useMemo(
    () => playlists.filter((p) => Boolean(p.parent_id)).length,
    [playlists]
  );

  const playlistStyles = useMemo(() => {
    const s = new Set<string>();
    for (const pl of playlists) {
      if (pl.style?.trim()) s.add(pl.style.trim());
    }
    return ['همه', ...Array.from(s).slice(0, 14)];
  }, [playlists]);

  const filteredPlaylists = useMemo(() => {
    const q = playlistQuery.trim().toLowerCase();
    return playlists.filter((pl) => {
      if (playlistHierarchy === 'parents' && pl.parent_id) return false;
      if (playlistHierarchy === 'children' && !pl.parent_id) return false;
      if (playlistStyle !== 'همه' && pl.style?.trim() !== playlistStyle) return false;
      if (!q) return true;
      return `${pl.name} ${pl.style || ''} ${pl.description || ''}`.toLowerCase().includes(q);
    });
  }, [playlists, playlistHierarchy, playlistQuery, playlistStyle]);

  const activeTracksList =
    trackCategory === 'popular'
      ? popularList
      : trackCategory === 'recent'
      ? recentList
      : trackCategory === 'featured'
      ? featuredList
      : recommendedList;

  const hasAnyResult =
    (results &&
      (results.tracks.length > 0 ||
        results.artists.length > 0 ||
        results.channels.length > 0 ||
        results.podcasts.length > 0 ||
        results.audiobooks.length > 0)) ||
    offlineMatches.length > 0;

  return (
    <div className="space-y-6">
      <header className="space-y-1.5">
        <h1 className="text-2xl sm:text-3xl font-extrabold text-[#22242B] dark:text-zinc-50">
          کشف، دسته‌بندی و جستجو
        </h1>
        <p className="text-sm text-[#9297A3] dark:text-zinc-400">
          مرور {formatPersianCount(genres.length)} دسته‌بندی سبک،{' '}
          {formatPersianCount(playlists.length)} پلی‌لیست، آلبوم‌ها و{' '}
          {formatPersianCount(artistsTotal)}+ هنرمند در radiosali.
        </p>
      </header>

      {/* Section Switcher Pills */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1 no-scrollbar">
        {[
          { id: 'categories' as const, label: 'دسته‌بندی‌ها', icon: LayoutGrid },
          { id: 'search' as const, label: 'جستجوی پیشرفته', icon: Search },
          {
            id: 'playlists' as const,
            label: `پلی‌لیست‌ها (${formatPersianCount(playlists.length)})`,
            icon: ListMusic,
          },
          { id: 'albums' as const, label: 'آلبوم‌ها', icon: Disc3 },
          {
            id: 'artists' as const,
            label: `هنرمندان (${formatPersianCount(artistsTotal)})`,
            icon: Users,
          },
          { id: 'tracks' as const, label: 'موزیک‌ها', icon: Music2 },
        ].map(({ id, label, icon: Icon }) => {
          const active = section === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => setSection(id)}
              className={`min-h-[42px] px-4 py-2 rounded-full text-xs font-bold inline-flex items-center gap-2 transition-all whitespace-nowrap shrink-0 cursor-pointer ${
                active
                  ? 'bg-[#39C9AD] text-white shadow-sm shadow-[#39C9AD]/25'
                  : 'bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 text-[#22242B] dark:text-zinc-300 hover:border-[#39C9AD]/50'
              }`}
            >
              <Icon className="w-4 h-4 shrink-0" />
              <span>{label}</span>
            </button>
          );
        })}
      </div>

      {/* SECTION 0: MUSIC CATEGORIES GRID */}
      {section === 'categories' && (
        <div className="space-y-6">
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-4">
            {genres.map((genre, idx) => {
              const colorClass = CATEGORY_ICON_PALETTES[idx % CATEGORY_ICON_PALETTES.length];
              return (
                <button
                  key={genre.slug}
                  type="button"
                  onClick={() =>
                    onOpenDetail({ type: 'genre', slug: genre.slug, title: genre.name })
                  }
                  className="group rs-card rounded-2xl p-5 text-center hover:border-[#39C9AD]/60 transition-all flex flex-col items-center justify-center gap-3 cursor-pointer"
                >
                  <span
                    className={`w-16 h-16 rounded-full flex items-center justify-center group-hover:scale-105 transition-transform ${colorClass}`}
                  >
                    <Music2 className="w-7 h-7" />
                  </span>
                  <div className="w-full min-w-0">
                    <p className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100 truncate">
                      {genre.name}
                    </p>
                    <p className="text-xs text-[#9297A3] mt-0.5 font-mono-num">
                      {formatPersianCount(genre.tracks_count)} قطعه
                    </p>
                  </div>
                </button>
              );
            })}
          </div>
        </div>
      )}

      {/* SECTION 1: UNIFIED SEARCH + HISTORY + OFFLINE LIBRARY MATCH */}
      {section === 'search' && (
        <div className="space-y-6">
          <div className="relative max-w-2xl">
            <Search className="w-5 h-5 text-[#9297A3] absolute right-4 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="جستجوی خواننده، پادکست یا کتاب صوتی"
              className="w-full min-h-[48px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 shadow-[0_4px_16px_rgba(34,36,43,0.04)] pr-12 pl-12 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD] transition-colors"
            />
            {query && (
              <button
                type="button"
                onClick={() => setQuery('')}
                aria-label="پاک کردن جستجو"
                className="absolute left-2 top-1/2 -translate-y-1/2 min-h-[40px] min-w-[40px] flex items-center justify-center rounded-full text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>

          {searchLoading ? (
            <div className="py-14 flex items-center justify-center gap-2.5 text-sm text-[#9297A3]">
              <Loader2 className="w-5 h-5 animate-spin text-[#39C9AD]" />
              <span>در حال جستجو در آرشیو radiosali...</span>
            </div>
          ) : searchError ? (
            <div className="rounded-2xl bg-red-500/10 border border-red-500/20 p-5 text-sm text-red-600 dark:text-red-400">
              {searchError}
            </div>
          ) : results || offlineMatches.length > 0 ? (
            !hasAnyResult ? (
              <div className="py-16 text-center space-y-2">
                <p className="text-base font-bold text-[#22242B] dark:text-zinc-200">
                  نتیجه‌ای برای «{query}» پیدا نشد.
                </p>
                <p className="text-sm text-[#9297A3]">
                  عبارت دیگری را امتحان کنید یا از دسته‌بندی‌ها مرور کنید.
                </p>
              </div>
            ) : (
              <div className="space-y-8">
                {offlineMatches.length > 0 && (
                  <section className="space-y-3 rounded-3xl rs-card p-4 sm:p-5">
                    <h2 className="text-base font-extrabold text-[#39C9AD]">
                      در کتابخانه و دانلودهای شما ({formatPersianCount(offlineMatches.length)})
                    </h2>
                    <div className="space-y-1">
                      {offlineMatches.map((item) => (
                        <TrackRow
                          key={`off-${item.uid}`}
                          item={item}
                          queue={offlineMatches}
                          onArtistClick={(slug, name) =>
                            onOpenDetail({ type: 'artist', slug, title: name })
                          }
                        />
                      ))}
                    </div>
                  </section>
                )}

                {results && results.artists.length > 0 && (
                  <section className="space-y-3">
                    <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
                      خوانندگان مرتبط
                    </h2>
                    <div className="grid grid-cols-3 sm:grid-cols-4 md:grid-cols-6 gap-4">
                      {results.artists.map((artist) => (
                        <button
                          key={artist.id}
                          type="button"
                          onClick={() =>
                            onOpenDetail({
                              type: 'artist',
                              slug: artist.slug,
                              title: artist.name,
                            })
                          }
                          className="text-center space-y-2 cursor-pointer group"
                        >
                          <Artwork
                            src={artist.image_url}
                            alt={artist.name}
                            className="w-full aspect-square group-hover:scale-[1.03] transition-transform"
                            rounded="rounded-full"
                          />
                          <p className="text-xs font-bold text-[#22242B] dark:text-zinc-100 truncate">
                            {artist.name}
                          </p>
                        </button>
                      ))}
                    </div>
                  </section>
                )}

                {results && results.tracks.length > 0 && (
                  <section className="space-y-3">
                    <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
                      موزیک‌های مرتبط
                    </h2>
                    <div className="rounded-3xl rs-card p-3 sm:p-4 space-y-1">
                      {results.tracks.map((tr) => (
                        <TrackRow
                          key={tr.id}
                          item={trackToPlayable(tr)}
                          queue={results.tracks.map(trackToPlayable)}
                          onArtistClick={(slug, name) =>
                            onOpenDetail({ type: 'artist', slug, title: name })
                          }
                        />
                      ))}
                    </div>
                  </section>
                )}

                {results && results.channels.length > 0 && (
                  <section className="space-y-3">
                    <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
                      کانال‌ها و پلی‌لیست‌ها
                    </h2>
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
                      {results.channels.map((ch) => (
                        <ChannelBannerCard
                          key={ch.id}
                          channel={ch}
                          onClick={() =>
                            onOpenDetail({
                              type: 'playlist',
                              slug: ch.slug,
                              title: ch.name,
                              channel: ch,
                            })
                          }
                        />
                      ))}
                    </div>
                  </section>
                )}

                {results && results.podcasts.length > 0 && (
                  <section className="space-y-3">
                    <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">پادکست‌ها</h2>
                    <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
                      {results.podcasts.map((pod) => (
                        <button
                          key={pod.id}
                          type="button"
                          onClick={() =>
                            onOpenDetail({ type: 'podcast', slug: pod.slug, title: pod.title })
                          }
                          className="text-right rounded-2xl p-3 rs-card cursor-pointer"
                        >
                          <Artwork
                            src={pod.cover_url || pod.image}
                            alt={pod.title}
                            className="w-full aspect-square mb-2.5"
                            rounded="rounded-xl"
                          />
                          <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                            {pod.title}
                          </p>
                        </button>
                      ))}
                    </div>
                  </section>
                )}

                {results && results.audiobooks.length > 0 && (
                  <section className="space-y-3">
                    <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
                      کتاب‌های صوتی
                    </h2>
                    <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
                      {results.audiobooks.map((book) => (
                        <button
                          key={book.id}
                          type="button"
                          onClick={() =>
                            onOpenDetail({
                              type: 'audiobook',
                              slug: book.slug,
                              title: book.title,
                            })
                          }
                          className="text-right rounded-2xl p-3 rs-card cursor-pointer"
                        >
                          <Artwork
                            src={book.cover_url || book.image}
                            alt={book.title}
                            className="w-full aspect-square mb-2.5"
                            rounded="rounded-xl"
                          />
                          <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                            {book.title}
                          </p>
                        </button>
                      ))}
                    </div>
                  </section>
                )}
              </div>
            )
          ) : (
            <div className="space-y-6">
              {/* Recent Searches */}
              {searchHistory.length > 0 && (
                <section className="space-y-3">
                  <div className="flex items-center justify-between gap-3">
                    <div className="flex items-center gap-2">
                      <Clock3 className="w-4 h-4 text-[#9297A3]" />
                      <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                        جستجوهای اخیر
                      </h2>
                    </div>
                    <button
                      type="button"
                      onClick={clearSearchHistory}
                      className="text-xs font-semibold text-[#9297A3] hover:text-red-500 inline-flex items-center gap-1 cursor-pointer"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                      <span>پاک کردن</span>
                    </button>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {searchHistory.map((item) => (
                      <button
                        key={item}
                        type="button"
                        onClick={() => setQuery(item)}
                        className="min-h-[38px] px-4 rounded-full rs-card hover:border-[#39C9AD] text-xs font-semibold text-[#22242B] dark:text-zinc-200 cursor-pointer"
                      >
                        {item}
                      </button>
                    ))}
                  </div>
                </section>
              )}

              {/* Popular Searches */}
              <section className="space-y-3">
                <div className="flex items-center gap-2">
                  <Sparkles className="w-4 h-4 text-[#8171D9]" />
                  <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                    جستجوهای پرطرفدار
                  </h2>
                </div>
                <div className="flex flex-wrap gap-2">
                  {POPULAR_SEARCHES.map((term) => (
                    <button
                      key={term}
                      type="button"
                      onClick={() => setQuery(term)}
                      className="min-h-[38px] px-4 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#28A88F] dark:text-[#54D5BD] hover:bg-[#39C9AD] hover:text-white text-xs font-bold transition-colors cursor-pointer"
                    >
                      {term}
                    </button>
                  ))}
                </div>
              </section>
            </div>
          )}
        </div>
      )}

      {/* SECTION 2: ALL ARTISTS DIRECTORY (8,056+) */}
      {section === 'artists' && (
        <div className="space-y-5">
          <div className="flex flex-col sm:flex-row gap-3">
            <div className="relative flex-1 max-w-md">
              <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="search"
                value={artistQuery}
                onChange={(e) => setArtistQuery(e.target.value)}
                placeholder="جستجوی نام هنرمند از میان ۸٬۰۵۶ خواننده..."
                className="w-full min-h-[44px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 pr-10 pl-10 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
              />
              {artistQuery && (
                <button
                  type="button"
                  onClick={() => setArtistQuery('')}
                  aria-label="پاک کردن"
                  className="absolute left-1.5 top-1/2 -translate-y-1/2 min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full text-[#9297A3] cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>

            <div className="inline-flex items-center gap-1 p-1 rounded-full bg-[#EEEEF2] dark:bg-[#141820] self-start">
              {[
                { key: 'popular', label: 'محبوب‌ترین' },
                { key: 'tracks', label: 'پربارترین' },
                { key: 'name', label: 'حروف الفبا' },
              ].map((s) => (
                <button
                  key={s.key}
                  type="button"
                  onClick={() => setArtistSort(s.key)}
                  className={`min-h-[38px] px-3.5 py-1 rounded-full text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    artistSort === s.key
                      ? 'bg-white dark:bg-[#1E2430] text-[#22242B] dark:text-zinc-100 shadow-xs'
                      : 'text-[#9297A3]'
                  }`}
                >
                  {s.label}
                </button>
              ))}
            </div>
          </div>

          {artistGenresFacet.length > 0 && (
            <div className="flex items-center gap-1.5 overflow-x-auto pb-1 no-scrollbar">
              <button
                type="button"
                onClick={() => setArtistGenre('')}
                className={`min-h-[36px] px-4 rounded-full text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer ${
                  artistGenre === ''
                    ? 'bg-[#39C9AD] text-white'
                    : 'rs-card text-[#22242B] dark:text-zinc-300'
                }`}
              >
                همه سبک‌ها
              </button>
              {artistGenresFacet.map((g) => (
                <button
                  key={g.slug}
                  type="button"
                  onClick={() => setArtistGenre(g.slug)}
                  className={`min-h-[36px] px-4 rounded-full text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer ${
                    artistGenre === g.slug
                      ? 'bg-[#39C9AD] text-white'
                      : 'rs-card text-[#22242B] dark:text-zinc-300'
                  }`}
                >
                  {g.name}
                </button>
              ))}
            </div>
          )}

          {artistsLoading && artistsList.length === 0 ? (
            <div className="py-16 flex items-center justify-center gap-2 text-sm text-[#9297A3]">
              <Loader2 className="w-5 h-5 animate-spin text-[#39C9AD]" />
              <span>در حال بارگذاری هنرمندان...</span>
            </div>
          ) : artistsList.length === 0 ? (
            <p className="py-16 text-center text-sm text-[#9297A3]">هنرمندی یافت نشد.</p>
          ) : (
            <>
              <div className="grid grid-cols-2 sm:grid-cols-4 md:grid-cols-6 gap-4">
                {artistsList.map((artist) => (
                  <button
                    key={artist.id}
                    type="button"
                    onClick={() =>
                      onOpenDetail({ type: 'artist', slug: artist.slug, title: artist.name })
                    }
                    className="group text-center rounded-2xl p-3 rs-card hover:border-[#39C9AD]/50 transition-all space-y-2.5 cursor-pointer"
                  >
                    <Artwork
                      src={artist.image_url}
                      alt={artist.name}
                      className="w-full aspect-square group-hover:scale-[1.03] transition-transform"
                      rounded="rounded-full"
                    />
                    <div>
                      <p className="text-xs sm:text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                        {artist.name}
                      </p>
                      <p className="text-[11px] text-[#9297A3] mt-0.5 truncate">
                        {artist.tracks_count
                          ? `${formatPersianCount(artist.tracks_count)} آهنگ`
                          : 'هنرمند'}
                        {artist.albums_count
                          ? ` · ${formatPersianCount(artist.albums_count)} آلبوم`
                          : ''}
                      </p>
                    </div>
                  </button>
                ))}
              </div>

              {artistsHasMore && (
                <div className="pt-4 flex justify-center">
                  <button
                    type="button"
                    onClick={loadMoreArtists}
                    disabled={artistsLoading}
                    className="min-h-[44px] inline-flex items-center gap-2 rounded-full bg-[#39C9AD] px-6 py-2.5 text-sm font-bold text-white hover:bg-[#54D5BD] transition-colors cursor-pointer disabled:opacity-60"
                  >
                    {artistsLoading && <Loader2 className="w-4 h-4 animate-spin" />}
                    <span>بارگذاری هنرمندان بیشتر</span>
                  </button>
                </div>
              )}
            </>
          )}
        </div>
      )}

      {/* SECTION 3: ALBUMS */}
      {section === 'albums' && (
        <div className="space-y-5">
          <div className="relative max-w-md">
            <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="search"
              value={albumQuery}
              onChange={(e) => setAlbumQuery(e.target.value)}
              placeholder="جستجوی نام آلبوم یا خواننده..."
              className="w-full min-h-[44px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 pr-10 pl-10 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
            />
            {albumQuery && (
              <button
                type="button"
                onClick={() => setAlbumQuery('')}
                aria-label="پاک کردن"
                className="absolute left-1.5 top-1/2 -translate-y-1/2 min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full text-[#9297A3] cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>

          {albumsLoading ? (
            <div className="py-16 flex items-center justify-center gap-2 text-sm text-[#9297A3]">
              <Loader2 className="w-5 h-5 animate-spin text-[#39C9AD]" />
              <span>در حال بارگذاری آلبوم‌ها...</span>
            </div>
          ) : albumsList.length === 0 ? (
            <p className="py-16 text-center text-sm text-[#9297A3]">آلبومی یافت نشد.</p>
          ) : (
            <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
              {albumsList.map((alb) => (
                <button
                  key={alb.id}
                  type="button"
                  onClick={() =>
                    onOpenDetail({ type: 'album', slug: alb.slug, title: alb.title })
                  }
                  className="group text-right rounded-2xl p-3 rs-card hover:border-[#39C9AD]/50 transition-all cursor-pointer"
                >
                  <Artwork
                    src={alb.image_url}
                    alt={alb.title}
                    className="w-full aspect-square mb-3 group-hover:scale-[1.03] transition-transform"
                    rounded="rounded-xl"
                  />
                  <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                    {alb.title}
                  </p>
                  <p className="text-xs text-[#9297A3] mt-0.5 truncate">
                    {alb.artists?.[0]?.name || 'آلبوم'}
                    {alb.tracks_count
                      ? ` · ${formatPersianCount(alb.tracks_count)} قطعه`
                      : ''}
                  </p>
                </button>
              ))}
            </div>
          )}
        </div>
      )}

      {/* SECTION 4: ALL 209 PLAYLISTS (PARENTS & SUB-PLAYLISTS) */}
      {section === 'playlists' && (
        <div className="space-y-5">
          <div className="flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
            <div className="relative flex-1 max-w-md">
              <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="search"
                value={playlistQuery}
                onChange={(e) => setPlaylistQuery(e.target.value)}
                placeholder={`فیلتر در میان ${formatPersianCount(playlists.length)} پلی‌لیست...`}
                className="w-full min-h-[44px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 pr-10 pl-10 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
              />
              {playlistQuery && (
                <button
                  type="button"
                  onClick={() => setPlaylistQuery('')}
                  aria-label="پاک کردن"
                  className="absolute left-1.5 top-1/2 -translate-y-1/2 min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full text-[#9297A3] cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>

            <div className="inline-flex items-center gap-1 p-1 rounded-full bg-[#EEEEF2] dark:bg-[#141820] self-start">
              {[
                { key: 'all' as const, label: `همه (${formatPersianCount(playlists.length)})` },
                {
                  key: 'parents' as const,
                  label: `مادر (${formatPersianCount(parentPlaylistsCount)})`,
                },
                {
                  key: 'children' as const,
                  label: `زیرمجموعه‌ها (${formatPersianCount(childPlaylistsCount)})`,
                },
              ].map((h) => (
                <button
                  key={h.key}
                  type="button"
                  onClick={() => setPlaylistHierarchy(h.key)}
                  className={`min-h-[38px] px-3.5 py-1 rounded-full text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    playlistHierarchy === h.key
                      ? 'bg-white dark:bg-[#1E2430] text-[#22242B] dark:text-zinc-100 shadow-xs'
                      : 'text-[#9297A3]'
                  }`}
                >
                  {h.label}
                </button>
              ))}
            </div>
          </div>

          {playlistStyles.length > 2 && (
            <div className="flex items-center gap-1.5 overflow-x-auto pb-1 no-scrollbar">
              {playlistStyles.map((st) => (
                <button
                  key={st}
                  type="button"
                  onClick={() => setPlaylistStyle(st)}
                  className={`min-h-[36px] px-4 rounded-full text-xs font-bold whitespace-nowrap shrink-0 cursor-pointer ${
                    playlistStyle === st
                      ? 'bg-[#8171D9] text-white'
                      : 'rs-card text-[#22242B] dark:text-zinc-300'
                  }`}
                >
                  {st}
                </button>
              ))}
            </div>
          )}

          {filteredPlaylists.length === 0 ? (
            <p className="py-16 text-center text-sm text-[#9297A3]">پلی‌لیستی با این فیلتر یافت نشد.</p>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
              {filteredPlaylists.map((pl) => (
                <ChannelBannerCard
                  key={pl.id}
                  channel={pl}
                  onClick={() =>
                    onOpenDetail({
                      type: 'playlist',
                      slug: pl.slug,
                      title: pl.name,
                      channel: pl,
                    })
                  }
                />
              ))}
            </div>
          )}
        </div>
      )}

      {/* SECTION 5: TRACKS CATALOG */}
      {section === 'tracks' && (
        <div className="space-y-5">
          <div className="inline-flex items-center gap-1 p-1 rounded-full bg-[#EEEEF2] dark:bg-[#141820]">
            {[
              { id: 'popular' as const, label: 'محبوب‌ترین‌ها' },
              { id: 'recent' as const, label: 'تازه‌ترین‌ها' },
              { id: 'featured' as const, label: 'برگزیده‌ها' },
              { id: 'recommended' as const, label: 'پیشنهادی' },
            ].map((cat) => (
              <button
                key={cat.id}
                type="button"
                onClick={() => setTrackCategory(cat.id)}
                className={`min-h-[38px] px-4 py-1.5 rounded-full text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  trackCategory === cat.id
                    ? 'bg-white dark:bg-[#1E2430] text-[#22242B] dark:text-zinc-100 shadow-xs'
                    : 'text-[#9297A3]'
                }`}
              >
                {cat.label}
              </button>
            ))}
          </div>

          {tracksLoading ? (
            <div className="py-16 flex items-center justify-center gap-2 text-sm text-[#9297A3]">
              <Loader2 className="w-5 h-5 animate-spin text-[#39C9AD]" />
              <span>در حال دریافت قطعات...</span>
            </div>
          ) : (
            <div className="rounded-3xl rs-card p-3 sm:p-5 grid grid-cols-1 xl:grid-cols-2 gap-x-6 gap-y-1">
              {activeTracksList.map((tr, idx) => (
                <TrackRow
                  key={`${tr.id}-${idx}`}
                  item={trackToPlayable(tr)}
                  index={idx}
                  queue={activeTracksList.map(trackToPlayable)}
                  onArtistClick={(slug, name) =>
                    onOpenDetail({ type: 'artist', slug, title: name })
                  }
                />
              ))}
            </div>
          )}
        </div>
      )}
    </div>
  );
};
