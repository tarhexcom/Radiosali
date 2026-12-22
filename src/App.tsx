import React, { Suspense, lazy, useCallback, useEffect, useState } from 'react';
import {
  BookHeadphones,
  Compass,
  Home,
  Library,
  Loader2,
  Moon,
  Radio,
  RefreshCw,
  Sun,
  User,
} from 'lucide-react';
import { ErrorBoundary } from './components/ErrorBoundary';
import { OfflineIndicator } from './components/OfflineIndicator';
import { PlayerBar } from './components/PlayerBar';
import { PlaylistPickerModal } from './components/PlaylistPickerModal';
import { PWAInstallButton } from './components/PWAInstallButton';
import { SplashScreen } from './components/SplashScreen';
import { TopHeader } from './components/TopHeader';
import { AuthProvider } from './context/AuthContext';
import { PlayerProvider, usePlayer } from './context/PlayerContext';
import {
  fetchAlbums,
  fetchArtistsPage,
  fetchAudiobooksPage,
  fetchFeaturedTracks,
  fetchGenres,
  fetchLiveChannels,
  fetchPlaylists,
  fetchPodcastsPage,
  fetchPopularTracks,
  fetchRecentTracks,
  resolveArtistByName,
} from './services/radioApi';
import { fetchCentralBannerSlots } from './services/bannerEngine';
import { loadCatalogCache, saveCatalogCache } from './services/catalogCache';
import { parseDeepLinkFromSearch } from './utils/shareAndLinks';
import type {
  AppLanguage,
  AppTab,
  BannerSlotId,
  CentralBannerSlot,
  DetailView,
  ExploreSection,
  RadioAlbum,
  RadioArtist,
  RadioAudiobook,
  RadioChannel,
  RadioGenre,
  RadioPodcast,
  RadioTrack,
} from './types/radio';
import { HomeView } from './views/HomeView';

const DetailPanel = lazy(() =>
  import('./components/DetailPanel').then((m) => ({ default: m.DetailPanel }))
);
const NowPlayingSheet = lazy(() =>
  import('./components/NowPlayingSheet').then((m) => ({ default: m.NowPlayingSheet }))
);
const ExploreView = lazy(() =>
  import('./views/ExploreView').then((m) => ({ default: m.ExploreView }))
);
const LiveRadioView = lazy(() =>
  import('./views/LiveRadioView').then((m) => ({ default: m.LiveRadioView }))
);
const SpokenView = lazy(() =>
  import('./views/SpokenView').then((m) => ({ default: m.SpokenView }))
);
const LibraryView = lazy(() =>
  import('./views/LibraryView').then((m) => ({ default: m.LibraryView }))
);
const ProfileView = lazy(() =>
  import('./views/ProfileView').then((m) => ({ default: m.ProfileView }))
);

const PageLazyFallback: React.FC = () => (
  <div className="py-20 flex flex-col items-center justify-center gap-3 text-sm font-medium text-[#9297A3] dark:text-zinc-400">
    <Loader2 className="w-6 h-6 animate-spin text-[#39C9AD]" />
    <span>در حال بارگذاری صفحه...</span>
  </div>
);

const THEME_KEY = 'radiosali_theme_v2';
const LANG_KEY = 'radiosali_lang_v1';

interface NavEntry {
  id: AppTab;
  labelFa: string;
  labelEn: string;
  icon: React.ComponentType<{ className?: string }>;
}

const MOBILE_NAV_ITEMS: NavEntry[] = [
  { id: 'home', labelFa: 'خانه', labelEn: 'Home', icon: Home },
  { id: 'explore', labelFa: 'کشف', labelEn: 'Discover', icon: Compass },
  { id: 'live', labelFa: 'رادیو', labelEn: 'Radio', icon: Radio },
  { id: 'library', labelFa: 'کتابخانه', labelEn: 'Library', icon: Library },
  { id: 'profile', labelFa: 'پروفایل', labelEn: 'Profile', icon: User },
];

const DESKTOP_NAV_ITEMS: NavEntry[] = [
  { id: 'home', labelFa: 'خانه', labelEn: 'Home', icon: Home },
  { id: 'explore', labelFa: 'کشف و دسته‌بندی', labelEn: 'Discover', icon: Compass },
  { id: 'live', labelFa: 'رادیو زنده', labelEn: 'Live Radio', icon: Radio },
  { id: 'spoken', labelFa: 'پادکست و کتاب', labelEn: 'Podcasts & Books', icon: BookHeadphones },
  { id: 'library', labelFa: 'کتابخانه من', labelEn: 'Library', icon: Library },
  { id: 'profile', labelFa: 'پروفایل و تنظیمات', labelEn: 'Profile & Settings', icon: User },
];

const RadioAppShell: React.FC = () => {
  const {
    currentItem,
    requestedArtist,
    clearRequestedArtist,
    isNowPlayingOpen,
    setIsNowPlayingOpen,
    playlistPickerItem,
    setPlaylistPickerItem,
    setDefaultPolicySlug,
  } = usePlayer();
  const [activeTab, setActiveTab] = useState<AppTab>('home');
  const [exploreSection, setExploreSection] = useState<ExploreSection>('categories');
  const [exploreQuery, setExploreQuery] = useState('');
  const [exploreGenre, setExploreGenre] = useState('');
  const [detailStack, setDetailStack] = useState<DetailView[]>([]);

  const [theme, setTheme] = useState<'dark' | 'light'>(() => {
    try {
      const saved = localStorage.getItem(THEME_KEY);
      if (saved === 'light' || saved === 'dark') return saved;
    } catch {
      // ignore
    }
    return 'light';
  });

  const [language, setLanguage] = useState<AppLanguage>(() => {
    try {
      const saved = localStorage.getItem(LANG_KEY);
      if (saved === 'fa' || saved === 'en') return saved;
    } catch {
      // ignore
    }
    return 'fa';
  });

  const initialCache = React.useMemo(() => loadCatalogCache(), []);
  const [loading, setLoading] = useState(!initialCache);
  const [minSplashDone, setMinSplashDone] = useState(Boolean(initialCache));
  const [loadError, setLoadError] = useState<string | null>(null);

  useEffect(() => {
    if (initialCache) return;
    const timer = window.setTimeout(() => setMinSplashDone(true), 850);
    return () => window.clearTimeout(timer);
  }, [initialCache]);
  const [liveChannels, setLiveChannels] = useState<RadioChannel[]>(initialCache?.liveChannels ?? []);
  const [playlists, setPlaylists] = useState<RadioChannel[]>(initialCache?.playlists ?? []);
  const [featuredTracks, setFeaturedTracks] = useState<RadioTrack[]>(initialCache?.featuredTracks ?? []);
  const [recentTracks, setRecentTracks] = useState<RadioTrack[]>(initialCache?.recentTracks ?? []);
  const [popularTracks, setPopularTracks] = useState<RadioTrack[]>(initialCache?.popularTracks ?? []);
  const [albums, setAlbums] = useState<RadioAlbum[]>(initialCache?.albums ?? []);
  const [artists, setArtists] = useState<RadioArtist[]>(initialCache?.artists ?? []);
  const [artistsTotal, setArtistsTotal] = useState(initialCache?.artistsTotal || 8056);
  const [genres, setGenres] = useState<RadioGenre[]>(initialCache?.genres ?? []);
  const [podcasts, setPodcasts] = useState<RadioPodcast[]>(initialCache?.podcasts ?? []);
  const [podcastsTotal, setPodcastsTotal] = useState(initialCache?.podcastsTotal || 178);
  const [audiobooks, setAudiobooks] = useState<RadioAudiobook[]>(initialCache?.audiobooks ?? []);
  const [audiobooksTotal, setAudiobooksTotal] = useState(initialCache?.audiobooksTotal || 139);
  const [bannerSlots, setBannerSlots] = useState<Partial<Record<BannerSlotId, CentralBannerSlot>>>(
    initialCache?.bannerSlots ?? {}
  );
  const hasCachedDataRef = React.useRef(Boolean(initialCache));

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', theme === 'dark' ? '#0B0D11' : '#FFFFFF');
    }
    try {
      localStorage.setItem(THEME_KEY, theme);
    } catch {
      // ignore
    }
  }, [theme]);

  useEffect(() => {
    const root = document.documentElement;
    root.lang = language;
    root.dir = language === 'fa' ? 'rtl' : 'ltr';
    try {
      localStorage.setItem(LANG_KEY, language);
    } catch {
      // ignore
    }
  }, [language]);

  const loadCatalog = useCallback(async () => {
    if (!hasCachedDataRef.current) {
      setLoading(true);
    }
    setLoadError(null);
    try {
      const results = await Promise.allSettled([
        fetchLiveChannels(),
        fetchPlaylists(false),
        fetchFeaturedTracks(15),
        fetchRecentTracks(15),
        fetchPopularTracks(60),
        fetchAlbums(60),
        fetchArtistsPage({ page: 1, perPage: 24, sort: 'popular' }),
        fetchGenres(80),
        fetchPodcastsPage(1, 16),
        fetchAudiobooksPage(1, 16),
        fetchCentralBannerSlots(),
      ]);

      const [
        liveRes,
        plsRes,
        featRes,
        recRes,
        popularRes,
        albsRes,
        artPageRes,
        genRes,
        podPageRes,
        bookPageRes,
        slotsRes,
      ] = results;

      const coreFailed = liveRes.status === 'rejected' && plsRes.status === 'rejected';
      if (coreFailed && !hasCachedDataRef.current) {
        const err = liveRes.reason;
        throw err instanceof Error
          ? err
          : new Error('امکان دریافت اطلاعات از radio.salehbazar.com وجود ندارد.');
      }

      const live = liveRes.status === 'fulfilled' ? liveRes.value : initialCache?.liveChannels ?? [];
      const pls = plsRes.status === 'fulfilled' ? plsRes.value : initialCache?.playlists ?? [];
      const feat = featRes.status === 'fulfilled' ? featRes.value : initialCache?.featuredTracks ?? [];
      const rec = recRes.status === 'fulfilled' ? recRes.value : initialCache?.recentTracks ?? [];
      const popular = popularRes.status === 'fulfilled' ? popularRes.value : initialCache?.popularTracks ?? [];
      const albs = albsRes.status === 'fulfilled' ? albsRes.value : initialCache?.albums ?? [];
      const artPage =
        artPageRes.status === 'fulfilled'
          ? artPageRes.value
          : { data: initialCache?.artists ?? [], total: initialCache?.artistsTotal || 8056 };
      const gen = genRes.status === 'fulfilled' ? genRes.value : initialCache?.genres ?? [];
      const podPage =
        podPageRes.status === 'fulfilled'
          ? podPageRes.value
          : { data: initialCache?.podcasts ?? [], total: initialCache?.podcastsTotal || 178 };
      const bookPage =
        bookPageRes.status === 'fulfilled'
          ? bookPageRes.value
          : { data: initialCache?.audiobooks ?? [], total: initialCache?.audiobooksTotal || 139 };
      const slots = slotsRes.status === 'fulfilled' ? slotsRes.value : initialCache?.bannerSlots ?? {};

      if (liveRes.status === 'fulfilled') setLiveChannels(live);
      if (plsRes.status === 'fulfilled') setPlaylists(pls);
      if (featRes.status === 'fulfilled') setFeaturedTracks(feat);
      if (recRes.status === 'fulfilled') setRecentTracks(rec);
      if (popularRes.status === 'fulfilled') setPopularTracks(popular);
      if (albsRes.status === 'fulfilled') setAlbums(albs);
      if (artPageRes.status === 'fulfilled') {
        setArtists(artPage.data);
        setArtistsTotal(artPage.total || 8056);
      }
      if (genRes.status === 'fulfilled') setGenres(gen);
      if (podPageRes.status === 'fulfilled') {
        setPodcasts(podPage.data);
        setPodcastsTotal(podPage.total || podPage.data.length);
      }
      if (bookPageRes.status === 'fulfilled') {
        setAudiobooks(bookPage.data);
        setAudiobooksTotal(bookPage.total || bookPage.data.length);
      }
      if (slotsRes.status === 'fulfilled') setBannerSlots(slots);

      if (liveRes.status === 'fulfilled' || plsRes.status === 'fulfilled') {
        hasCachedDataRef.current = true;
        saveCatalogCache({
          liveChannels: live,
          playlists: pls,
          featuredTracks: feat,
          recentTracks: rec,
          popularTracks: popular,
          albums: albs,
          artists: artPage.data,
          artistsTotal: artPage.total || 8056,
          genres: gen,
          podcasts: podPage.data,
          podcastsTotal: podPage.total || podPage.data.length,
          audiobooks: bookPage.data,
          audiobooksTotal: bookPage.total || bookPage.data.length,
          bannerSlots: slots,
        });
      }

      const defaultPolicyChannel =
        pls.find((p) => !p.hub)?.slug || pls[0]?.slug || live[0]?.slug || '';
      if (defaultPolicyChannel) {
        setDefaultPolicySlug(defaultPolicyChannel);
      }
    } catch (err) {
      if (!hasCachedDataRef.current) {
        setLoadError(
          err instanceof Error
            ? err.message
            : 'امکان دریافت اطلاعات از radio.salehbazar.com وجود ندارد.'
        );
      }
    } finally {
      setLoading(false);
    }
  }, [initialCache, setDefaultPolicySlug]);

  useEffect(() => {
    loadCatalog();
  }, [loadCatalog]);

  // Open deep links passed via ?type=playlist|artist|album|podcast|audiobook|genre|live&slug=...
  const deepLinkAppliedRef = React.useRef(false);
  useEffect(() => {
    if (deepLinkAppliedRef.current) return;
    const target = parseDeepLinkFromSearch(window.location.search);
    if (!target) return;
    deepLinkAppliedRef.current = true;
    if (target.type === 'live') {
      setActiveTab('live');
      setDetailStack([]);
    } else {
      setDetailStack([
        {
          type: target.type,
          slug: target.slug,
          title: target.title,
        },
      ]);
    }
  }, []);

  // Keep browser URL synced with currently open detail page so users can copy & share it directly
  useEffect(() => {
    if (typeof window === 'undefined' || !window.history?.replaceState) return;
    const active = detailStack[detailStack.length - 1];
    try {
      if (active) {
        const params = new URLSearchParams({ type: active.type, slug: active.slug });
        if (active.title) params.set('title', active.title);
        window.history.replaceState(window.history.state, '', `${window.location.pathname}?${params.toString()}`);
      } else if (window.location.search) {
        window.history.replaceState(window.history.state, '', window.location.pathname);
      }
    } catch {
      // ignore history restrictions
    }
  }, [detailStack]);

  const handleSelectTab = (tab: AppTab) => {
    setActiveTab(tab);
    if (tab === 'explore') {
      setExploreSection('categories');
      setExploreQuery('');
      setExploreGenre('');
    }
    setDetailStack([]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleNavigateExplore = (section: ExploreSection) => {
    setExploreSection(section);
    setExploreQuery('');
    setExploreGenre('');
    setActiveTab('explore');
    setDetailStack([]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleFullSearchSubmit = (q: string) => {
    setExploreQuery(q);
    setExploreGenre('');
    setExploreSection('search');
    setActiveTab('explore');
    setDetailStack([]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleGenreFromHome = (genreSlug: string) => {
    setExploreGenre(genreSlug);
    setExploreQuery('');
    setExploreSection('artists');
    setActiveTab('explore');
    setDetailStack([]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleOpenDetail = (detail: DetailView) => {
    setDetailStack((prev) => [...prev, detail]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleBack = useCallback(() => {
    setDetailStack((prev) => prev.slice(0, -1));
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, []);

  // Android / browser Back button navigation with priority stack:
  // 1) Close NowPlayingSheet -> 2) Close PlaylistPickerModal -> 3) Pop detailStack -> 4) Return to Home tab
  const backStateRef = React.useRef({
    isNowPlayingOpen,
    playlistPickerItem,
    detailLen: detailStack.length,
    activeTab,
  });
  backStateRef.current = {
    isNowPlayingOpen,
    playlistPickerItem,
    detailLen: detailStack.length,
    activeTab,
  };
  const guardEntryPushedRef = React.useRef(false);

  const performBackStep = useCallback((): { handled: boolean; stillDeep: boolean } => {
    const s = backStateRef.current;
    if (s.isNowPlayingOpen) {
      setIsNowPlayingOpen(false);
      return {
        handled: true,
        stillDeep: Boolean(s.playlistPickerItem) || s.detailLen > 0 || s.activeTab !== 'home',
      };
    }
    if (s.playlistPickerItem) {
      setPlaylistPickerItem(null);
      return {
        handled: true,
        stillDeep: s.detailLen > 0 || s.activeTab !== 'home',
      };
    }
    if (s.detailLen > 0) {
      handleBack();
      return {
        handled: true,
        stillDeep: s.detailLen - 1 > 0 || s.activeTab !== 'home',
      };
    }
    if (s.activeTab !== 'home') {
      setActiveTab('home');
      setDetailStack([]);
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return { handled: true, stillDeep: false };
    }
    return { handled: false, stillDeep: false };
  }, [handleBack, setIsNowPlayingOpen, setPlaylistPickerItem]);

  useEffect(() => {
    const isDeep =
      isNowPlayingOpen || Boolean(playlistPickerItem) || detailStack.length > 0 || activeTab !== 'home';
    if (isDeep && !guardEntryPushedRef.current) {
      try {
        window.history.pushState({ radiosaliNav: true }, '');
        guardEntryPushedRef.current = true;
      } catch {
        // ignore history API failures in restricted contexts
      }
    }
  }, [activeTab, detailStack.length, isNowPlayingOpen, playlistPickerItem]);

  useEffect(() => {
    const onPopState = () => {
      const { handled, stillDeep } = performBackStep();
      if (handled && stillDeep) {
        try {
          window.history.pushState({ radiosaliNav: true }, '');
          guardEntryPushedRef.current = true;
        } catch {
          guardEntryPushedRef.current = false;
        }
      } else {
        guardEntryPushedRef.current = false;
      }
    };
    window.addEventListener('popstate', onPopState);

    // Optional Capacitor App plugin backButton listener (no hard package dependency)
    let capHandle: { remove?: () => void } | null = null;
    try {
      const win = window as unknown as {
        Capacitor?: {
          Plugins?: {
            App?: {
              addListener?: (
                event: string,
                cb: () => void
              ) => Promise<{ remove?: () => void }> | { remove?: () => void };
              exitApp?: () => void;
            };
          };
        };
      };
      const capApp = win.Capacitor?.Plugins?.App;
      if (capApp?.addListener) {
        const res = capApp.addListener('backButton', () => {
          const { handled } = performBackStep();
          if (!handled && capApp.exitApp) {
            capApp.exitApp();
          }
        });
        if (res && typeof (res as Promise<{ remove?: () => void }>).then === 'function') {
          (res as Promise<{ remove?: () => void }>)
            .then((h) => {
              capHandle = h;
            })
            .catch(() => {});
        } else {
          capHandle = res as { remove?: () => void };
        }
      }
    } catch {
      // ignore if Capacitor bridge is absent
    }

    return () => {
      window.removeEventListener('popstate', onPopState);
      try {
        capHandle?.remove?.();
      } catch {
        // ignore
      }
    };
  }, [performBackStep]);

  useEffect(() => {
    if (!requestedArtist) return;
    let active = true;
    const { name, slug } = requestedArtist;
    clearRequestedArtist();
    setIsNowPlayingOpen(false);

    const openSearchFallback = (query: string) => {
      setExploreQuery(query);
      setExploreGenre('');
      setExploreSection('search');
      setActiveTab('explore');
      setDetailStack([]);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    };

    const isChannelPlaceholderSlug =
      !slug ||
      slug === 'رادیو-نشان' ||
      (currentItem?.channelSlug && slug === currentItem.channelSlug);

    if (!isChannelPlaceholderSlug && slug) {
      setDetailStack((prev) => [...prev, { type: 'artist', slug, title: name }]);
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }

    resolveArtistByName(name).then((resolved) => {
      if (!active) return;
      if (resolved?.slug) {
        setDetailStack((prev) => [
          ...prev,
          { type: 'artist', slug: resolved.slug, title: resolved.name || name },
        ]);
        window.scrollTo({ top: 0, behavior: 'smooth' });
      } else {
        openSearchFallback(name);
      }
    });

    return () => {
      active = false;
    };
  }, [requestedArtist, clearRequestedArtist, setIsNowPlayingOpen, currentItem?.channelSlug]);

  const toggleTheme = () => setTheme((t) => (t === 'dark' ? 'light' : 'dark'));
  const toggleLanguage = () => setLanguage((l) => (l === 'fa' ? 'en' : 'fa'));

  const currentDetail = detailStack[detailStack.length - 1] ?? null;
  const isFa = language === 'fa';

  const showSplash = loading || !minSplashDone;

  return (
    <div className="min-h-screen bg-[#F7F8FA] dark:bg-[#0B0D11] text-[#22242B] dark:text-[#F3F4F6]">
      <SplashScreen visible={showSplash} isFa={isFa} />
      <OfflineIndicator />

      {/* Desktop Sidebar Navigation (adapts to RTL/LTR) */}
      <aside
        className={`hidden lg:flex fixed top-0 bottom-0 w-64 z-30 flex-col justify-between bg-white dark:bg-[#0F1218] border-[#EEEEF2] dark:border-zinc-800/80 p-5 ${
          currentItem ? 'pb-24' : 'pb-5'
        } ${isFa ? 'right-0 border-l' : 'left-0 border-r'}`}
      >
        <div className="space-y-8">
          <button
            type="button"
            onClick={() => handleSelectTab('home')}
            className="flex items-center gap-3 cursor-pointer"
          >
            <img
              src="/radiosali-logo.png"
              alt="radiosali"
              className="w-9 h-9 object-contain rounded-xl shrink-0"
            />
            <span className="text-lg font-extrabold tracking-tight text-[#22242B] dark:text-zinc-50 whitespace-nowrap shrink-0">
              radiosali
            </span>
          </button>

          <nav className="space-y-1.5" aria-label={isFa ? 'منوی اصلی' : 'Main menu'}>
            {DESKTOP_NAV_ITEMS.map(({ id, labelFa, labelEn, icon: Icon }) => {
              const active = activeTab === id && !currentDetail;
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => handleSelectTab(id)}
                  className={`w-full min-h-[44px] flex items-center gap-3 px-3.5 py-2.5 rounded-2xl text-sm font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'bg-[#E5F8F3] text-[#28A88F] dark:bg-[#39C9AD]/15 dark:text-[#54D5BD]'
                      : 'text-[#9297A3] dark:text-zinc-400 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/60 hover:text-[#22242B] dark:hover:text-zinc-100'
                  }`}
                >
                  <Icon className="w-5 h-5 shrink-0" />
                  <span>{isFa ? labelFa : labelEn}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="space-y-3 pt-4 border-t border-[#EEEEF2] dark:border-zinc-800/80">
          <PWAInstallButton variant="full" />
          <button
            type="button"
            onClick={toggleTheme}
            className="w-full min-h-[42px] flex items-center justify-center gap-2 rounded-xl text-xs font-bold text-[#22242B] dark:text-zinc-300 bg-[#F7F8FA] dark:bg-zinc-800/60 hover:bg-[#E5F8F3] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
          >
            {theme === 'dark' ? (
              <>
                <Sun className="w-4 h-4 text-[#39C9AD]" />
                <span>{isFa ? 'نمای روشن' : 'Light Mode'}</span>
              </>
            ) : (
              <>
                <Moon className="w-4 h-4 text-[#8171D9]" />
                <span>{isFa ? 'نمای تاریک' : 'Dark Mode'}</span>
              </>
            )}
          </button>
        </div>
      </aside>

      {/* Wrapper aligned beside desktop sidebar */}
      <div className={isFa ? 'lg:mr-64' : 'lg:ml-64'}>
        {/* Top Bar with Profile Icon + Live Artist-First AJAX Search */}
        <TopHeader
          language={language}
          theme={theme}
          onToggleTheme={toggleTheme}
          onSelectTab={handleSelectTab}
          onOpenDetail={handleOpenDetail}
          onSubmitFullSearch={handleFullSearchSubmit}
        />

        {/* Main Content Area */}
        <main
          className={`px-4 sm:px-6 lg:px-10 py-5 sm:py-7 max-w-7xl mx-auto ${
            currentItem ? 'pb-36 lg:pb-28' : 'pb-24 lg:pb-12'
          }`}
        >
          {loading ? (
            <div className="min-h-[60vh]" aria-hidden="true" />
          ) : loadError ? (
            <div className="rs-card my-12 max-w-md mx-auto rounded-3xl p-8 text-center space-y-4">
              <p className="text-base font-extrabold text-[#22242B] dark:text-zinc-100">
                {isFa ? 'عدم دسترسی به سرور رادیو' : 'Unable to reach radio server'}
              </p>
              <p className="text-sm text-[#9297A3] dark:text-zinc-400 leading-relaxed">{loadError}</p>
              <button
                type="button"
                onClick={loadCatalog}
                className="min-h-[44px] inline-flex items-center gap-2 rounded-full bg-[#39C9AD] px-6 py-2.5 text-sm font-bold text-white hover:bg-[#54D5BD] transition-colors cursor-pointer"
              >
                <RefreshCw className="w-4 h-4" />
                <span>{isFa ? 'تلاش مجدد' : 'Retry'}</span>
              </button>
            </div>
          ) : (
            <Suspense fallback={<PageLazyFallback />}>
              {currentDetail ? (
                <DetailPanel
                  detail={currentDetail}
                  allPlaylists={playlists}
                  onBack={handleBack}
                  onOpenDetail={handleOpenDetail}
                />
              ) : activeTab === 'home' ? (
                <HomeView
                  language={language}
                  liveChannels={liveChannels}
                  playlists={playlists}
                  featuredTracks={featuredTracks}
                  recentTracks={recentTracks}
                  popularTracks={popularTracks}
                  albums={albums}
                  artists={artists}
                  genres={genres}
                  podcasts={podcasts}
                  audiobooks={audiobooks}
                  bannerSlots={bannerSlots}
                  onNavigateTab={handleSelectTab}
                  onNavigateExplore={handleNavigateExplore}
                  onSelectGenre={handleGenreFromHome}
                  onOpenDetail={handleOpenDetail}
                />
              ) : activeTab === 'live' ? (
                <LiveRadioView channels={liveChannels} />
              ) : activeTab === 'explore' ? (
                <ExploreView
                  initialSection={exploreSection}
                  initialQuery={exploreQuery}
                  initialGenre={exploreGenre}
                  genres={genres}
                  playlists={playlists}
                  initialAlbums={albums}
                  initialPopularTracks={popularTracks}
                  onOpenDetail={handleOpenDetail}
                />
              ) : activeTab === 'spoken' ? (
                <SpokenView
                  initialPodcasts={podcasts}
                  initialAudiobooks={audiobooks}
                  podcastsTotal={podcastsTotal}
                  audiobooksTotal={audiobooksTotal}
                  onOpenDetail={handleOpenDetail}
                />
              ) : activeTab === 'library' ? (
                <LibraryView onOpenDetail={handleOpenDetail} />
              ) : (
                <ProfileView
                  theme={theme}
                  onToggleTheme={toggleTheme}
                  language={language}
                  onToggleLanguage={toggleLanguage}
                />
              )}
            </Suspense>
          )}
        </main>
      </div>

      {/* Player Bar */}
      <PlayerBar />

      {/* Mobile Floating Bottom Navigation */}
      <nav
        aria-label={isFa ? 'ناوبری پایین' : 'Bottom navigation'}
        className="lg:hidden fixed bottom-[max(0.5rem,env(safe-area-inset-bottom))] left-3 right-3 z-30 rounded-2xl bg-white/95 dark:bg-[#0F1218]/95 backdrop-blur-xl border border-[#EEEEF2] dark:border-zinc-800 shadow-[0_8px_28px_rgba(34,36,43,0.10)]"
      >
        <div className="grid grid-cols-5 h-14 items-center px-1">
          {MOBILE_NAV_ITEMS.map(({ id, labelFa, labelEn, icon: Icon }) => {
            const active = activeTab === id && !currentDetail;
            return (
              <button
                key={id}
                type="button"
                onClick={() => handleSelectTab(id)}
                className={`min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl transition-colors cursor-pointer ${
                  active
                    ? 'text-[#39C9AD]'
                    : 'text-[#9297A3] dark:text-zinc-400 hover:text-[#22242B] dark:hover:text-zinc-200'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span className="text-[10px] font-bold whitespace-nowrap">
                  {isFa ? labelFa : labelEn}
                </span>
              </button>
            );
          })}
        </div>
      </nav>

      {/* Playlist Picker Modal */}
      <PlaylistPickerModal />

      {/* Full-Screen Now Playing / Lyrics / Queue Sheet */}
      {isNowPlayingOpen && (
        <Suspense fallback={null}>
          <NowPlayingSheet />
        </Suspense>
      )}
    </div>
  );
};

export default function App() {
  return (
    <ErrorBoundary>
      <AuthProvider>
        <PlayerProvider>
          <RadioAppShell />
        </PlayerProvider>
      </AuthProvider>
    </ErrorBoundary>
  );
}
