import React, { useCallback, useEffect, useState } from 'react';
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
} from 'lucide-react';
import { DetailPanel } from './components/DetailPanel';
import { NowPlayingSheet } from './components/NowPlayingSheet';
import { OfflineIndicator } from './components/OfflineIndicator';
import { PlayerBar } from './components/PlayerBar';
import { PWAInstallButton } from './components/PWAInstallButton';
import { PlayerProvider, usePlayer } from './context/PlayerContext';
import {
  fetchArtists,
  fetchAudiobooks,
  fetchGenres,
  fetchLiveChannels,
  fetchPlaylists,
  fetchPodcasts,
  fetchPopularTracks,
} from './services/radioApi';
import type {
  AppTab,
  DetailView,
  RadioArtist,
  RadioAudiobook,
  RadioChannel,
  RadioGenre,
  RadioPodcast,
  RadioTrack,
} from './types/radio';
import { ExploreView } from './views/ExploreView';
import { HomeView } from './views/HomeView';
import { LibraryView } from './views/LibraryView';
import { LiveRadioView } from './views/LiveRadioView';
import { SpokenView } from './views/SpokenView';

const THEME_KEY = 'radiosali_theme_v1';

const NAV_ITEMS: { id: AppTab; label: string; icon: React.ComponentType<{ className?: string }> }[] = [
  { id: 'home', label: 'خانه', icon: Home },
  { id: 'live', label: 'رادیو زنده', icon: Radio },
  { id: 'explore', label: 'جستجو', icon: Compass },
  { id: 'spoken', label: 'پادکست', icon: BookHeadphones },
  { id: 'library', label: 'کتابخانه', icon: Library },
];

const RadioAppShell: React.FC = () => {
  const { currentItem } = usePlayer();
  const [activeTab, setActiveTab] = useState<AppTab>('home');
  const [detailStack, setDetailStack] = useState<DetailView[]>([]);

  const [theme, setTheme] = useState<'dark' | 'light'>(() => {
    try {
      const saved = localStorage.getItem(THEME_KEY);
      if (saved === 'light' || saved === 'dark') return saved;
    } catch {
      // ignore
    }
    return 'dark';
  });

  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [liveChannels, setLiveChannels] = useState<RadioChannel[]>([]);
  const [playlists, setPlaylists] = useState<RadioChannel[]>([]);
  const [popularTracks, setPopularTracks] = useState<RadioTrack[]>([]);
  const [artists, setArtists] = useState<RadioArtist[]>([]);
  const [genres, setGenres] = useState<RadioGenre[]>([]);
  const [podcasts, setPodcasts] = useState<RadioPodcast[]>([]);
  const [audiobooks, setAudiobooks] = useState<RadioAudiobook[]>([]);

  useEffect(() => {
    const root = document.documentElement;
    if (theme === 'dark') {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute('content', theme === 'dark' ? '#0B0D11' : '#F6F6F8');
    }
    try {
      localStorage.setItem(THEME_KEY, theme);
    } catch {
      // ignore
    }
  }, [theme]);

  const loadCatalog = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    try {
      const [live, pls, popular, art, gen, pods, books] = await Promise.all([
        fetchLiveChannels(),
        fetchPlaylists(),
        fetchPopularTracks(16),
        fetchArtists(16),
        fetchGenres(32),
        fetchPodcasts(20),
        fetchAudiobooks(20),
      ]);
      setLiveChannels(live);
      setPlaylists(pls);
      setPopularTracks(popular);
      setArtists(art);
      setGenres(gen);
      setPodcasts(pods);
      setAudiobooks(books);
    } catch (err) {
      setLoadError(
        err instanceof Error
          ? err.message
          : 'امکان دریافت اطلاعات از radio.salehbazar.com وجود ندارد.'
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCatalog();
  }, [loadCatalog]);

  const handleSelectTab = (tab: AppTab) => {
    setActiveTab(tab);
    setDetailStack([]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleOpenDetail = (detail: DetailView) => {
    setDetailStack((prev) => [...prev, detail]);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleBack = () => {
    setDetailStack((prev) => prev.slice(0, -1));
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const toggleTheme = () => setTheme((t) => (t === 'dark' ? 'light' : 'dark'));

  const currentDetail = detailStack[detailStack.length - 1] ?? null;

  return (
    <div className="min-h-screen bg-[#F6F6F8] dark:bg-[#0B0D11] text-[#14171F] dark:text-[#F3F4F6]">
      <OfflineIndicator />

      {/* Desktop RTL Right Sidebar Navigation */}
      <aside className="hidden lg:flex fixed top-0 right-0 bottom-0 w-64 z-30 flex-col justify-between bg-white dark:bg-[#0F1218] border-l border-zinc-200/80 dark:border-zinc-800/80 p-5 pb-24">
        <div className="space-y-8">
          <button
            type="button"
            onClick={() => handleSelectTab('home')}
            className="flex items-center gap-3 text-right cursor-pointer"
          >
            <img src="/icon.svg" alt="" className="w-9 h-9 rounded-xl shrink-0" />
            <span className="text-lg font-extrabold tracking-tight text-zinc-900 dark:text-zinc-50 whitespace-nowrap shrink-0">
              رادیو صالح‌بازار
            </span>
          </button>

          <nav className="space-y-1" aria-label="منوی اصلی">
            {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
              const active = activeTab === id && !currentDetail;
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => handleSelectTab(id)}
                  className={`w-full min-h-[44px] flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'bg-amber-500/14 text-amber-600 dark:text-amber-400'
                      : 'text-zinc-600 dark:text-zinc-400 hover:bg-zinc-100 dark:hover:bg-zinc-800/60 hover:text-zinc-900 dark:hover:text-zinc-100'
                  }`}
                >
                  <Icon className="w-5 h-5 shrink-0" />
                  <span>{label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="space-y-3 pt-4 border-t border-zinc-200/80 dark:border-zinc-800/80">
          <PWAInstallButton variant="full" />
          <button
            type="button"
            onClick={toggleTheme}
            className="w-full min-h-[42px] flex items-center justify-center gap-2 rounded-xl text-xs font-semibold text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800/70 transition-colors cursor-pointer"
          >
            {theme === 'dark' ? (
              <>
                <Sun className="w-4 h-4 text-amber-500" />
                <span>نمای روشن</span>
              </>
            ) : (
              <>
                <Moon className="w-4 h-4 text-amber-500" />
                <span>نمای تاریک</span>
              </>
            )}
          </button>
        </div>
      </aside>

      {/* Mobile Non-Sticky Compact Top Bar (keeps fixed sticky chrome well under 15% mobile viewport cap) */}
      <header className="lg:hidden flex items-center justify-between gap-4 px-4 h-14 border-b border-zinc-200/80 dark:border-zinc-800/80 bg-white dark:bg-[#0F1218]">
        <button
          type="button"
          onClick={() => handleSelectTab('home')}
          className="flex items-center gap-2.5 cursor-pointer"
        >
          <img src="/icon.svg" alt="" className="w-8 h-8 rounded-lg shrink-0" />
          <span className="text-base font-extrabold tracking-tight text-zinc-900 dark:text-zinc-50 whitespace-nowrap shrink-0">
            رادیو صالح‌بازار
          </span>
        </button>

        <div className="flex items-center gap-1.5 shrink-0">
          <button
            type="button"
            onClick={toggleTheme}
            aria-label={theme === 'dark' ? 'تغییر به تم روشن' : 'تغییر به تم تاریک'}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-zinc-600 dark:text-zinc-300 cursor-pointer"
          >
            {theme === 'dark' ? <Sun className="w-5 h-5 text-amber-500" /> : <Moon className="w-5 h-5" />}
          </button>
          <PWAInstallButton variant="compact" />
        </div>
      </header>

      {/* Main Content Area */}
      <main
        className={`lg:mr-64 px-4 sm:px-6 lg:px-10 py-6 sm:py-8 max-w-7xl mx-auto ${
          currentItem ? 'pb-36 lg:pb-28' : 'pb-24 lg:pb-12'
        }`}
      >
        {loading ? (
          <div className="py-28 flex flex-col items-center justify-center gap-3 text-sm text-zinc-500 dark:text-zinc-400">
            <Loader2 className="w-7 h-7 animate-spin text-amber-500" />
            <span>در حال اتصال به رادیو صالح‌بازار...</span>
          </div>
        ) : loadError ? (
          <div className="my-12 max-w-md mx-auto rounded-3xl bg-white dark:bg-[#13161D] border border-zinc-200 dark:border-zinc-800 p-8 text-center space-y-4">
            <p className="text-base font-bold text-zinc-900 dark:text-zinc-100">
              عدم دسترسی به سرور رادیو
            </p>
            <p className="text-sm text-zinc-500 dark:text-zinc-400 leading-relaxed">{loadError}</p>
            <button
              type="button"
              onClick={loadCatalog}
              className="min-h-[44px] inline-flex items-center gap-2 rounded-xl bg-amber-500 px-5 py-2.5 text-sm font-bold text-zinc-950 hover:bg-amber-400 transition-colors cursor-pointer"
            >
              <RefreshCw className="w-4 h-4" />
              <span>تلاش مجدد</span>
            </button>
          </div>
        ) : currentDetail ? (
          <DetailPanel
            detail={currentDetail}
            onBack={handleBack}
            onOpenArtist={(slug, name) =>
              handleOpenDetail({ type: 'artist', slug, title: name })
            }
          />
        ) : activeTab === 'home' ? (
          <HomeView
            liveChannels={liveChannels}
            playlists={playlists}
            popularTracks={popularTracks}
            artists={artists}
            podcasts={podcasts}
            audiobooks={audiobooks}
            onNavigateTab={handleSelectTab}
            onOpenDetail={handleOpenDetail}
          />
        ) : activeTab === 'live' ? (
          <LiveRadioView channels={liveChannels} />
        ) : activeTab === 'explore' ? (
          <ExploreView genres={genres} onOpenDetail={handleOpenDetail} />
        ) : activeTab === 'spoken' ? (
          <SpokenView
            podcasts={podcasts}
            audiobooks={audiobooks}
            onOpenDetail={handleOpenDetail}
          />
        ) : (
          <LibraryView
            theme={theme}
            onToggleTheme={toggleTheme}
            onOpenDetail={handleOpenDetail}
          />
        )}
      </main>

      {/* Player Bar (Mobile Mini Player + Desktop Docked Studio Bar) */}
      <PlayerBar />

      {/* Mobile Fixed Bottom Tab Bar (Thumb Zone Anchor, compact 56px) */}
      <nav
        aria-label="ناوبری پایین"
        className="lg:hidden fixed bottom-0 left-0 right-0 z-30 bg-white/95 dark:bg-[#0F1218]/95 backdrop-blur-xl border-t border-zinc-200 dark:border-zinc-800 pb-safe"
      >
        <div className="grid grid-cols-5 h-14 items-center">
          {NAV_ITEMS.map(({ id, label, icon: Icon }) => {
            const active = activeTab === id && !currentDetail;
            return (
              <button
                key={id}
                type="button"
                onClick={() => handleSelectTab(id)}
                className={`min-h-[44px] flex flex-col items-center justify-center gap-0.5 transition-colors cursor-pointer ${
                  active
                    ? 'text-amber-600 dark:text-amber-400'
                    : 'text-zinc-500 dark:text-zinc-400'
                }`}
              >
                <Icon className="w-5 h-5" />
                <span className="text-[10px] font-semibold whitespace-nowrap">{label}</span>
              </button>
            );
          })}
        </div>
      </nav>

      {/* Full-Screen Now Playing / Lyrics / Queue Sheet */}
      <NowPlayingSheet />
    </div>
  );
};

export default function App() {
  return (
    <PlayerProvider>
      <RadioAppShell />
    </PlayerProvider>
  );
}
