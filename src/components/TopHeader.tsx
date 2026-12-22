import React, { useEffect, useRef, useState } from 'react';
import {
  ChevronLeft,
  Disc3,
  Loader2,
  Moon,
  Play,
  Search,
  Sun,
  User,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { usePlayer } from '../context/PlayerContext';
import { searchRadio, trackToPlayable } from '../services/radioApi';
import type { AppLanguage, AppTab, DetailView, SearchResults } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';
import { Artwork } from './Artwork';
import { PWAInstallButton } from './PWAInstallButton';

interface TopHeaderProps {
  language: AppLanguage;
  theme: 'dark' | 'light';
  onToggleTheme: () => void;
  onSelectTab: (tab: AppTab) => void;
  onOpenDetail: (detail: DetailView) => void;
  onSubmitFullSearch: (query: string) => void;
}

export const TopHeader: React.FC<TopHeaderProps> = ({
  language,
  theme,
  onToggleTheme,
  onSelectTab,
  onOpenDetail,
  onSubmitFullSearch,
}) => {
  const { playItem } = usePlayer();
  const { user } = useAuth();
  const [imgFailed, setImgFailed] = useState(false);

  useEffect(() => {
    setImgFailed(false);
  }, [user?.photoUrl]);
  const [query, setQuery] = useState('');
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [results, setResults] = useState<SearchResults | null>(null);
  const containerRef = useRef<HTMLDivElement | null>(null);
  const isFa = language === 'fa';

  useEffect(() => {
    const trimmed = query.trim();
    if (!trimmed) {
      setResults(null);
      setLoading(false);
      return;
    }

    let active = true;
    setLoading(true);
    const timer = window.setTimeout(async () => {
      try {
        const res = await searchRadio(trimmed);
        if (active) setResults(res);
      } catch {
        if (active) setResults(null);
      } finally {
        if (active) setLoading(false);
      }
    }, 200);

    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [query]);

  useEffect(() => {
    const handleOutside = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    document.addEventListener('mousedown', handleOutside);
    return () => document.removeEventListener('mousedown', handleOutside);
  }, []);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = query.trim();
    setOpen(false);
    if (trimmed) {
      onSubmitFullSearch(trimmed);
    } else {
      onSelectTab('explore');
    }
  };

  const artists = results?.artists ?? [];
  const tracks = results?.tracks ?? [];
  const podcasts = results?.podcasts ?? [];
  const audiobooks = results?.audiobooks ?? [];
  const trackPlayables = tracks.map(trackToPlayable);
  const hasMatches =
    artists.length > 0 || tracks.length > 0 || podcasts.length > 0 || audiobooks.length > 0;

  return (
    <header className="sticky top-0 z-30 bg-white/95 dark:bg-[#0F1218]/95 backdrop-blur-xl border-b border-[#EEEEF2] dark:border-zinc-800/80">
      <div
        ref={containerRef}
        className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-10 py-2.5 lg:py-3 flex flex-col lg:flex-row lg:items-center justify-between gap-2.5 lg:gap-6"
      >
        {/* Mobile Top Row: Logo + User Icon + Theme + PWA */}
        <div className="flex items-center justify-between gap-3 lg:hidden">
          <button
            type="button"
            onClick={() => onSelectTab('home')}
            className="flex items-center gap-2.5 cursor-pointer"
          >
            <img
              src="/radiosali-logo.png"
              alt="radiosali"
              className="w-8 h-8 object-contain rounded-xl shrink-0"
            />
            <span className="text-base font-extrabold tracking-tight text-[#22242B] dark:text-zinc-50 whitespace-nowrap shrink-0">
              radiosali
            </span>
          </button>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={onToggleTheme}
              aria-label={theme === 'dark' ? 'تغییر به تم روشن' : 'تغییر به تم تاریک'}
              className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-full bg-[#F7F8FA] dark:bg-zinc-800 text-[#22242B] dark:text-zinc-300 cursor-pointer"
            >
              {theme === 'dark' ? (
                <Sun className="w-4 h-4 text-[#39C9AD]" />
              ) : (
                <Moon className="w-4 h-4 text-[#8171D9]" />
              )}
            </button>
            <PWAInstallButton variant="compact" />
            <button
              type="button"
              onClick={() => onSelectTab('profile')}
              aria-label={isFa ? 'پروفایل کاربری' : 'User Profile'}
              className="relative min-h-[40px] min-w-[40px] rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 border border-[#39C9AD]/30 flex items-center justify-center text-[#28A88F] dark:text-[#54D5BD] overflow-hidden cursor-pointer"
            >
              {user?.photoUrl && !imgFailed ? (
                <img
                  src={user.photoUrl}
                  alt={user.displayName}
                  referrerPolicy="no-referrer"
                  onError={() => setImgFailed(true)}
                  className="w-full h-full object-cover"
                />
              ) : user ? (
                <span className="text-xs font-extrabold">
                  {user.displayName.charAt(0).toUpperCase()}
                </span>
              ) : (
                <User className="w-4 h-4" />
              )}
            </button>
          </div>
        </div>

        {/* Live AJAX Search Bar + Priority Dropdown */}
        <div className="relative flex-1 lg:max-w-2xl">
          <form onSubmit={handleSubmit}>
            <div className="relative flex items-center">
              <Search
                className={`w-4 h-4 text-[#9297A3] absolute pointer-events-none ${
                  isFa ? 'right-4' : 'left-4'
                }`}
              />
              <input
                type="search"
                value={query}
                onFocus={() => setOpen(true)}
                onChange={(e) => {
                  setQuery(e.target.value);
                  setOpen(true);
                }}
                onKeyDown={(e) => {
                  if (e.key === 'Escape') setOpen(false);
                }}
                placeholder={
                  isFa
                    ? 'جستجوی خواننده، پادکست یا کتاب صوتی'
                    : 'Search artist, podcast, or audiobook'
                }
                aria-label={
                  isFa
                    ? 'جستجوی خواننده، پادکست یا کتاب صوتی'
                    : 'Search artist, podcast, or audiobook'
                }
                className={`w-full min-h-[44px] rounded-full bg-[#F7F8FA] dark:bg-[#161A23] border border-[#EEEEF2] dark:border-zinc-800 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:bg-white dark:focus:bg-[#1A1F2B] focus:border-[#39C9AD] transition-colors ${
                  isFa ? 'pr-11 pl-16' : 'pl-11 pr-16'
                }`}
              />

              <div
                className={`absolute flex items-center gap-1 ${isFa ? 'left-2' : 'right-2'}`}
              >
                {loading && (
                  <Loader2 className="w-4 h-4 animate-spin text-[#39C9AD]" aria-hidden="true" />
                )}
                {query && (
                  <button
                    type="button"
                    onClick={() => {
                      setQuery('');
                      setResults(null);
                      setOpen(false);
                    }}
                    aria-label={isFa ? 'پاک کردن جستجو' : 'Clear search'}
                    className="p-1.5 rounded-full text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 cursor-pointer"
                  >
                    <X className="w-4 h-4" />
                  </button>
                )}
              </div>
            </div>
          </form>

          {/* AJAX Autocomplete Dropdown (Artists First -> Tracks Second) */}
          {open && query.trim().length > 0 && (
            <div className="absolute left-0 right-0 mt-2 rounded-2xl bg-white dark:bg-[#151922] border border-[#EEEEF2] dark:border-zinc-800 shadow-[0_18px_48px_rgba(34,36,43,0.14)] overflow-hidden z-50 max-h-[75vh] overflow-y-auto">
              {loading && !results ? (
                <div className="py-8 flex items-center justify-center gap-2 text-xs text-[#9297A3]">
                  <Loader2 className="w-4 h-4 animate-spin text-[#39C9AD]" />
                  <span>{isFa ? 'در حال جستجو...' : 'Searching...'}</span>
                </div>
              ) : !hasMatches && !loading ? (
                <div className="py-7 px-4 text-center space-y-2">
                  <p className="text-xs font-bold text-[#22242B] dark:text-zinc-200">
                    {isFa
                      ? `موردی برای «${query.trim()}» یافت نشد.`
                      : `No results found for "${query.trim()}".`}
                  </p>
                  <button
                    type="button"
                    onClick={() => {
                      setOpen(false);
                      onSubmitFullSearch(query.trim());
                    }}
                    className="text-xs font-bold text-[#39C9AD] hover:underline cursor-pointer"
                  >
                    {isFa ? 'جستجو در پادکست‌ها و پلی‌لیست‌ها' : 'Search all sections'}
                  </button>
                </div>
              ) : (
                <div className="p-3 space-y-3">
                  {/* PRIORITY 1: Matched Artists FIRST */}
                  {artists.length > 0 && (
                    <div className="space-y-1.5">
                      <p className="px-2 text-[11px] font-extrabold text-[#28A88F] dark:text-[#54D5BD]">
                        {isFa ? 'خوانندگان مرتبط' : 'Artists'}
                      </p>
                      <div className="space-y-1">
                        {artists.slice(0, 5).map((art) => (
                          <button
                            key={art.id}
                            type="button"
                            onClick={() => {
                              setOpen(false);
                              onOpenDetail({
                                type: 'artist',
                                slug: art.slug,
                                title: art.name,
                              });
                            }}
                            className="w-full flex items-center justify-between gap-3 px-2.5 py-2 rounded-xl hover:bg-[#E5F8F3]/70 dark:hover:bg-[#39C9AD]/12 transition-colors text-right cursor-pointer"
                          >
                            <div className="flex items-center gap-3 min-w-0">
                              <Artwork
                                src={art.image_url}
                                alt={art.name}
                                className="w-10 h-10 shrink-0"
                                rounded="rounded-full"
                              />
                              <div className="min-w-0">
                                <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                                  {art.name}
                                </p>
                                {art.tracks_count ? (
                                  <p className="text-[11px] text-[#9297A3] truncate font-mono-num">
                                    {formatPersianCount(art.tracks_count)}{' '}
                                    {isFa ? 'اثر' : 'tracks'}
                                  </p>
                                ) : null}
                              </div>
                            </div>
                            <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[11px] font-bold text-[#28A88F] dark:text-[#54D5BD] shrink-0">
                              <span>{isFa ? 'خواننده' : 'Artist'}</span>
                              <ChevronLeft className={`w-3 h-3 ${isFa ? '' : 'rotate-180'}`} />
                            </span>
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* PRIORITY 2: Matched Tracks SECOND */}
                  {tracks.length > 0 && (
                    <div className="space-y-1.5 pt-2 border-t border-[#EEEEF2] dark:border-zinc-800/80">
                      <p className="px-2 text-[11px] font-extrabold text-[#8171D9]">
                        {isFa ? 'موزیک‌های مرتبط' : 'Tracks'}
                      </p>
                      <div className="space-y-1">
                        {tracks.slice(0, 6).map((tr, i) => {
                          const item = trackPlayables[i];
                          return (
                            <div
                              key={tr.id}
                              className="flex items-center justify-between gap-2 px-2.5 py-1.5 rounded-xl hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/60 transition-colors"
                            >
                              <button
                                type="button"
                                onClick={() => {
                                  playItem(item, trackPlayables);
                                  setOpen(false);
                                }}
                                className="flex items-center gap-3 min-w-0 flex-1 text-right cursor-pointer"
                              >
                                <Artwork
                                  src={item.coverUrl}
                                  alt={item.title}
                                  className="w-10 h-10 shrink-0"
                                  rounded="rounded-lg"
                                />
                                <div className="min-w-0 flex-1">
                                  <p className="text-xs font-bold text-[#22242B] dark:text-zinc-100 truncate">
                                    {item.title}
                                  </p>
                                  <p className="text-[11px] text-[#9297A3] truncate">
                                    {item.artist}
                                  </p>
                                </div>
                              </button>

                              <div className="flex items-center gap-1 shrink-0">
                                {item.artistSlug && (
                                  <button
                                    type="button"
                                    onClick={() => {
                                      setOpen(false);
                                      onOpenDetail({
                                        type: 'artist',
                                        slug: item.artistSlug!,
                                        title: item.artist,
                                      });
                                    }}
                                    title={isFa ? 'صفحه خواننده' : 'Artist page'}
                                    className="px-2 py-1 rounded-full text-[10px] font-bold text-[#28A88F] bg-[#E5F8F3] dark:bg-[#39C9AD]/15 hover:opacity-85 cursor-pointer"
                                  >
                                    {isFa ? 'خواننده' : 'Artist'}
                                  </button>
                                )}
                                <button
                                  type="button"
                                  onClick={() => {
                                    playItem(item, trackPlayables);
                                    setOpen(false);
                                  }}
                                  aria-label={isFa ? `پخش ${item.title}` : `Play ${item.title}`}
                                  className="w-8 h-8 rounded-full bg-[#39C9AD] text-white flex items-center justify-center hover:bg-[#54D5BD] cursor-pointer"
                                >
                                  <Play className="w-3.5 h-3.5 fill-white" />
                                </button>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  )}

                  {/* PRIORITY 3: Matched Podcasts & Audiobooks */}
                  {(podcasts.length > 0 || audiobooks.length > 0) && (
                    <div className="space-y-1.5 pt-2 border-t border-[#EEEEF2] dark:border-zinc-800/80">
                      <p className="px-2 text-[11px] font-extrabold text-[#28A88F] dark:text-[#54D5BD]">
                        {isFa ? 'پادکست‌ها و کتاب‌های صوتی' : 'Podcasts & Audiobooks'}
                      </p>
                      <div className="space-y-1">
                        {podcasts.slice(0, 3).map((pod) => (
                          <button
                            key={`pod-${pod.id}`}
                            type="button"
                            onClick={() => {
                              setOpen(false);
                              onOpenDetail({
                                type: 'podcast',
                                slug: pod.slug,
                                title: pod.title,
                              });
                            }}
                            className="w-full flex items-center justify-between gap-3 px-2.5 py-1.5 rounded-xl hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/60 transition-colors text-right cursor-pointer"
                          >
                            <div className="flex items-center gap-3 min-w-0">
                              <Artwork
                                src={pod.cover_url || pod.image}
                                alt={pod.title}
                                className="w-9 h-9 shrink-0"
                                rounded="rounded-lg"
                              />
                              <div className="min-w-0">
                                <p className="text-xs font-bold text-[#22242B] dark:text-zinc-100 truncate">
                                  {pod.title}
                                </p>
                                <p className="text-[11px] text-[#9297A3] truncate">
                                  {pod.author_name || (isFa ? 'پادکست' : 'Podcast')}
                                </p>
                              </div>
                            </div>
                            <span className="text-[11px] font-bold text-[#8171D9] shrink-0">
                              {isFa ? 'پادکست' : 'Podcast'}
                            </span>
                          </button>
                        ))}
                        {audiobooks.slice(0, 3).map((book) => (
                          <button
                            key={`book-${book.id}`}
                            type="button"
                            onClick={() => {
                              setOpen(false);
                              onOpenDetail({
                                type: 'audiobook',
                                slug: book.slug,
                                title: book.title,
                              });
                            }}
                            className="w-full flex items-center justify-between gap-3 px-2.5 py-1.5 rounded-xl hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/60 transition-colors text-right cursor-pointer"
                          >
                            <div className="flex items-center gap-3 min-w-0">
                              <Artwork
                                src={book.cover_url || book.image}
                                alt={book.title}
                                className="w-9 h-9 shrink-0"
                                rounded="rounded-lg"
                              />
                              <div className="min-w-0">
                                <p className="text-xs font-bold text-[#22242B] dark:text-zinc-100 truncate">
                                  {book.title}
                                </p>
                                <p className="text-[11px] text-[#9297A3] truncate">
                                  {book.author_name || (isFa ? 'کتاب صوتی' : 'Audiobook')}
                                </p>
                              </div>
                            </div>
                            <span className="text-[11px] font-bold text-[#39C9AD] shrink-0">
                              {isFa ? 'کتاب صوتی' : 'Audiobook'}
                            </span>
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* Footer CTA for full search */}
                  <button
                    type="button"
                    onClick={() => {
                      setOpen(false);
                      onSubmitFullSearch(query.trim());
                    }}
                    className="w-full min-h-[40px] rounded-xl bg-[#F7F8FA] dark:bg-zinc-800/70 hover:bg-[#E5F8F3] dark:hover:bg-[#39C9AD]/15 text-xs font-bold text-[#22242B] dark:text-zinc-200 hover:text-[#28A88F] transition-colors flex items-center justify-center gap-1.5 cursor-pointer"
                  >
                    <Disc3 className="w-3.5 h-3.5 text-[#39C9AD]" />
                    <span>
                      {isFa
                        ? `مشاهده تمام نتایج برای «${query.trim()}»`
                        : `View all results for "${query.trim()}"`}
                    </span>
                  </button>
                </div>
              )}
            </div>
          )}
        </div>

        {/* Desktop Right Actions: Theme + User Profile Avatar Icon */}
        <div className="hidden lg:flex items-center gap-2.5 shrink-0">
          <button
            type="button"
            onClick={onToggleTheme}
            aria-label={theme === 'dark' ? 'نمای روشن' : 'نمای تاریک'}
            className="min-h-[42px] min-w-[42px] rounded-full bg-[#F7F8FA] dark:bg-zinc-800/70 hover:bg-[#E5F8F3] dark:hover:bg-zinc-800 flex items-center justify-center text-[#22242B] dark:text-zinc-200 transition-colors cursor-pointer"
          >
            {theme === 'dark' ? (
              <Sun className="w-4 h-4 text-[#39C9AD]" />
            ) : (
              <Moon className="w-4 h-4 text-[#8171D9]" />
            )}
          </button>

          <button
            type="button"
            onClick={() => onSelectTab('profile')}
            className="min-h-[42px] px-3.5 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 border border-[#39C9AD]/30 hover:bg-[#39C9AD] hover:text-white text-[#28A88F] dark:text-[#54D5BD] flex items-center gap-2 text-xs font-bold transition-colors cursor-pointer"
          >
            {user?.photoUrl && !imgFailed ? (
              <img
                src={user.photoUrl}
                alt={user.displayName}
                referrerPolicy="no-referrer"
                onError={() => setImgFailed(true)}
                className="w-6 h-6 rounded-full object-cover shrink-0"
              />
            ) : (
              <User className="w-4 h-4 shrink-0" />
            )}
            <span className="max-w-[120px] truncate">
              {user ? user.displayName : isFa ? 'ورود با جیمیل' : 'Sign in'}
            </span>
          </button>
        </div>
      </div>
    </header>
  );
};
