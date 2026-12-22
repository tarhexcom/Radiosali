import React, { useMemo, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  CheckCircle2,
  Clock,
  DownloadCloud,
  Edit3,
  Heart,
  ListMusic,
  Play,
  Plus,
  RefreshCw,
  Search,
  Shuffle,
  Trash2,
  WifiOff,
  X,
} from 'lucide-react';
import { Artwork } from '../components/Artwork';
import { LazySentinel, useLazySlice } from '../components/LazySentinel';
import { TrackRow } from '../components/TrackRow';
import { usePlayer } from '../context/PlayerContext';
import { formatBytes } from '../services/offlineCache';
import type { DetailView } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

interface LibraryViewProps {
  onOpenDetail: (detail: DetailView) => void;
}

type LibrarySubTab = 'liked' | 'playlists' | 'offline' | 'recent';

export const LibraryView: React.FC<LibraryViewProps> = ({ onOpenDetail }) => {
  const {
    likedItems,
    recentItems,
    downloads,
    userPlaylists,
    playItem,
    playShuffled,
    clearRecent,
    downloadItem,
    cancelDownload,
    removeDownload,
    clearAllDownloads,
    createUserPlaylist,
    renameUserPlaylist,
    deleteUserPlaylist,
    removeTrackFromUserPlaylist,
    moveTrackInUserPlaylist,
  } = usePlayer();

  const [subTab, setSubTab] = useState<LibrarySubTab>('liked');
  const [newPlaylistName, setNewPlaylistName] = useState('');
  const [selectedPlaylistId, setSelectedPlaylistId] = useState<string | null>(null);
  const [renamingId, setRenamingId] = useState<string | null>(null);
  const [renameText, setRenameText] = useState('');
  const [offlineQuery, setOfflineQuery] = useState('');
  const [likedQuery, setLikedQuery] = useState('');
  const [recentQuery, setRecentQuery] = useState('');
  const [confirmDeletePlId, setConfirmDeletePlId] = useState<string | null>(null);
  const [confirmClearDownloads, setConfirmClearDownloads] = useState(false);
  const [confirmClearRecent, setConfirmClearRecent] = useState(false);

  const filteredLiked = useMemo(() => {
    const q = likedQuery.trim().toLowerCase();
    if (!q) return likedItems;
    return likedItems.filter((item) =>
      `${item.title} ${item.artist} ${item.subtitle || ''}`.toLowerCase().includes(q)
    );
  }, [likedItems, likedQuery]);

  const filteredRecent = useMemo(() => {
    const q = recentQuery.trim().toLowerCase();
    if (!q) return recentItems;
    return recentItems.filter((item) =>
      `${item.title} ${item.artist} ${item.subtitle || ''}`.toLowerCase().includes(q)
    );
  }, [recentItems, recentQuery]);

  const likedSlice = useLazySlice(filteredLiked, 25, 25, `${subTab}:${likedQuery}`);
  const recentSlice = useLazySlice(filteredRecent, 25, 25, `${subTab}:${recentQuery}`);

  const completedDownloads = useMemo(
    () => downloads.filter((d) => d.status === 'completed'),
    [downloads]
  );
  const activeOrFailedDownloads = useMemo(
    () => downloads.filter((d) => d.status !== 'completed'),
    [downloads]
  );

  const totalOfflineBytes = useMemo(
    () => completedDownloads.reduce((sum, d) => sum + (d.bytes || 0), 0),
    [completedDownloads]
  );

  const filteredOffline = useMemo(() => {
    const q = offlineQuery.trim().toLowerCase();
    if (!q) return completedDownloads;
    return completedDownloads.filter((d) =>
      `${d.item.title} ${d.item.artist} ${d.item.subtitle || ''}`.toLowerCase().includes(q)
    );
  }, [completedDownloads, offlineQuery]);

  const activePlaylist = useMemo(
    () => userPlaylists.find((p) => p.id === selectedPlaylistId) || userPlaylists[0] || null,
    [selectedPlaylistId, userPlaylists]
  );

  const handleCreatePlaylist = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = newPlaylistName.trim();
    if (!trimmed) return;
    const id = createUserPlaylist(trimmed);
    setSelectedPlaylistId(id);
    setNewPlaylistName('');
  };

  return (
    <div className="space-y-6">
      <header className="space-y-1.5">
        <h1 className="text-2xl sm:text-3xl font-extrabold text-[#22242B] dark:text-zinc-50">
          کتابخانه من
        </h1>
        <p className="text-sm text-[#9297A3] dark:text-zinc-400">
          علاقه‌مندی‌ها، پلی‌لیست‌های شخصی، دانلودها و موسیقی آفلاین radiosali.
        </p>
      </header>

      {/* Sub-navigation Tabs */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1 no-scrollbar">
        {[
          {
            id: 'liked' as const,
            label: `علاقه‌مندی‌ها (${formatPersianCount(likedItems.length)})`,
            icon: Heart,
          },
          {
            id: 'playlists' as const,
            label: `پلی‌لیست‌های من (${formatPersianCount(userPlaylists.length)})`,
            icon: ListMusic,
          },
          {
            id: 'offline' as const,
            label: `آفلاین و دانلودها (${formatPersianCount(downloads.length)})`,
            icon: DownloadCloud,
          },
          {
            id: 'recent' as const,
            label: `پخش‌های اخیر (${formatPersianCount(recentItems.length)})`,
            icon: Clock,
          },
        ].map(({ id, label, icon: Icon }) => {
          const active = subTab === id;
          return (
            <button
              key={id}
              type="button"
              onClick={() => setSubTab(id)}
              className={`min-h-[42px] px-4 py-2 rounded-full text-xs font-bold inline-flex items-center gap-2 transition-all whitespace-nowrap shrink-0 cursor-pointer ${
                active
                  ? 'bg-[#39C9AD] text-white shadow-sm shadow-[#39C9AD]/25'
                  : 'rs-card text-[#22242B] dark:text-zinc-300 hover:border-[#39C9AD]/50'
              }`}
            >
              <Icon className="w-4 h-4 shrink-0" />
              <span>{label}</span>
            </button>
          );
        })}
      </div>

      {/* TAB 1: LIKED TRACKS */}
      {subTab === 'liked' && (
        <section className="space-y-4">
          {likedItems.length === 0 ? (
            <div className="rounded-3xl rs-card p-12 text-center space-y-2">
              <span className="w-14 h-14 mx-auto rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#39C9AD] flex items-center justify-center">
                <Heart className="w-6 h-6" />
              </span>
              <p className="text-sm font-bold text-[#22242B] dark:text-zinc-200 pt-2">
                هنوز قطعه‌ای را به علاقه‌مندی‌ها اضافه نکرده‌اید.
              </p>
              <p className="text-xs text-[#9297A3]">
                با لمس آیکون قلب کنار هر آهنگ یا رادیو زنده، آن را اینجا ذخیره کنید.
              </p>
            </div>
          ) : (
            <>
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="relative flex-1 max-w-md">
                  <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="search"
                    value={likedQuery}
                    onChange={(e) => setLikedQuery(e.target.value)}
                    placeholder="جستجو در علاقه‌مندی‌ها..."
                    className="w-full min-h-[44px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 pr-10 pl-10 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
                  />
                  {likedQuery && (
                    <button
                      type="button"
                      onClick={() => setLikedQuery('')}
                      aria-label="پاک کردن"
                      className="absolute left-1.5 top-1/2 -translate-y-1/2 min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full text-[#9297A3] cursor-pointer"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  )}
                </div>
                {filteredLiked.length > 0 && (
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => playItem(filteredLiked[0], filteredLiked)}
                      className="min-h-[40px] px-4 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] text-white text-xs font-bold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                    >
                      <Play className="w-3.5 h-3.5 fill-white" />
                      <span>پخش همه</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => playShuffled(filteredLiked)}
                      className="min-h-[40px] px-4 rounded-full rs-card text-[#22242B] dark:text-zinc-200 hover:border-[#8171D9]/60 text-xs font-bold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                    >
                      <Shuffle className="w-3.5 h-3.5 text-[#8171D9]" />
                      <span>تصادفی</span>
                    </button>
                  </div>
                )}
              </div>

              {filteredLiked.length === 0 ? (
                <div className="rounded-3xl rs-card p-10 text-center text-xs font-semibold text-[#9297A3]">
                  موردی در علاقه‌مندی‌ها با عبارت «{likedQuery}» پیدا نشد.
                </div>
              ) : (
                <>
                  <div className="rounded-3xl rs-card p-3 sm:p-5 space-y-1">
                    {likedSlice.visibleItems.map((item, idx) => (
                      <TrackRow
                        key={item.uid}
                        item={item}
                        index={idx}
                        queue={filteredLiked}
                        onArtistClick={(slug, name) =>
                          onOpenDetail({ type: 'artist', slug, title: name })
                        }
                      />
                    ))}
                  </div>
                  <LazySentinel
                    hasMore={likedSlice.hasMore}
                    onLoadMore={likedSlice.loadMore}
                    label="نمایش موارد بیشتر"
                  />
                </>
              )}
            </>
          )}
        </section>
      )}

      {/* TAB 2: PERSONAL PLAYLISTS MANAGER */}
      {subTab === 'playlists' && (
        <section className="space-y-6">
          <form onSubmit={handleCreatePlaylist} className="flex items-center gap-2 max-w-md">
            <input
              type="text"
              value={newPlaylistName}
              onChange={(e) => setNewPlaylistName(e.target.value)}
              placeholder="ساخت پلی‌لیست جدید..."
              className="flex-1 min-h-[46px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 px-4 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
            />
            <button
              type="submit"
              disabled={!newPlaylistName.trim()}
              className="min-h-[46px] px-5 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] disabled:opacity-45 text-white text-xs font-bold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Plus className="w-4 h-4" />
              <span>ساخت پلی‌لیست</span>
            </button>
          </form>

          {userPlaylists.length === 0 ? (
            <div className="rounded-3xl rs-card p-12 text-center space-y-2">
              <span className="w-14 h-14 mx-auto rounded-full bg-[#F0EDFC] dark:bg-[#8171D9]/20 text-[#8171D9] flex items-center justify-center">
                <ListMusic className="w-6 h-6" />
              </span>
              <p className="text-sm font-bold text-[#22242B] dark:text-zinc-200 pt-2">
                هنوز پلی‌لیست شخصی نساخته‌اید.
              </p>
              <p className="text-xs text-[#9297A3]">
                یک پلی‌لیست بسازید یا از آیکون پوشه کنار هر آهنگ، قطعات را اضافه کنید.
              </p>
            </div>
          ) : (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
              {/* Playlist List */}
              <div className="lg:col-span-4 space-y-2">
                {userPlaylists.map((pl) => {
                  const selected = activePlaylist?.id === pl.id;
                  return (
                    <div
                      key={pl.id}
                      className={`rounded-2xl p-3 rs-card transition-all ${
                        selected ? 'ring-2 ring-[#39C9AD]' : 'hover:border-[#39C9AD]/50'
                      }`}
                    >
                      {renamingId === pl.id ? (
                        <form
                          onSubmit={(e) => {
                            e.preventDefault();
                            renameUserPlaylist(pl.id, renameText);
                            setRenamingId(null);
                          }}
                          className="flex items-center gap-2"
                        >
                          <input
                            type="text"
                            value={renameText}
                            onChange={(e) => setRenameText(e.target.value)}
                            className="flex-1 min-h-[38px] rounded-xl bg-[#F7F8FA] dark:bg-zinc-900 px-3 text-xs font-bold text-[#22242B] dark:text-zinc-100 focus:outline-none"
                            autoFocus
                          />
                          <button
                            type="submit"
                            className="px-3 min-h-[38px] rounded-xl bg-[#39C9AD] text-white text-xs font-bold cursor-pointer"
                          >
                            ثبت
                          </button>
                        </form>
                      ) : (
                        <div className="flex items-center justify-between gap-2">
                          <button
                            type="button"
                            onClick={() => setSelectedPlaylistId(pl.id)}
                            className="flex items-center gap-3 min-w-0 flex-1 text-right cursor-pointer"
                          >
                            <span className="w-10 h-10 rounded-xl bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#39C9AD] flex items-center justify-center shrink-0">
                              <ListMusic className="w-5 h-5" />
                            </span>
                            <div className="min-w-0">
                              <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                                {pl.name}
                              </p>
                              <p className="text-xs text-[#9297A3]">
                                {formatPersianCount(pl.items.length)} قطعه
                              </p>
                            </div>
                          </button>

                          <div className="flex items-center gap-1 shrink-0">
                            <button
                              type="button"
                              onClick={() => {
                                setRenamingId(pl.id);
                                setRenameText(pl.name);
                              }}
                              aria-label="تغییر نام"
                              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg text-[#9297A3] hover:text-[#39C9AD] cursor-pointer"
                            >
                              <Edit3 className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                if (confirmDeletePlId === pl.id) {
                                  deleteUserPlaylist(pl.id);
                                  setConfirmDeletePlId(null);
                                } else {
                                  setConfirmDeletePlId(pl.id);
                                }
                              }}
                              aria-label={confirmDeletePlId === pl.id ? 'تأیید حذف' : 'حذف پلی‌لیست'}
                              className={`min-h-[36px] flex items-center justify-center rounded-lg cursor-pointer transition-colors ${
                                confirmDeletePlId === pl.id
                                  ? 'px-2.5 bg-red-500 text-white text-[11px] font-bold'
                                  : 'min-w-[36px] text-[#9297A3] hover:text-red-500'
                              }`}
                            >
                              {confirmDeletePlId === pl.id ? 'تأیید حذف' : <Trash2 className="w-4 h-4" />}
                            </button>
                          </div>
                        </div>
                      )}
                    </div>
                  );
                })}
              </div>

              {/* Active Playlist Tracks */}
              {activePlaylist && (
                <div className="lg:col-span-8 rounded-3xl rs-card p-5 space-y-4">
                  <div className="flex flex-wrap items-center justify-between gap-3 pb-3 border-b border-[#EEEEF2] dark:border-zinc-800">
                    <div>
                      <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
                        {activePlaylist.name}
                      </h2>
                      <p className="text-xs text-[#9297A3]">
                        {formatPersianCount(activePlaylist.items.length)} قطعه ذخیره شده
                      </p>
                    </div>
                    {activePlaylist.items.length > 0 && (
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() =>
                            playItem(activePlaylist.items[0], activePlaylist.items)
                          }
                          className="min-h-[40px] px-4 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] text-white text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer"
                        >
                          <Play className="w-3.5 h-3.5 fill-white" />
                          <span>پخش همه</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => playShuffled(activePlaylist.items)}
                          className="min-h-[40px] px-4 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#F0EDFC] dark:hover:bg-[#8171D9]/20 text-[#22242B] dark:text-zinc-200 text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer"
                        >
                          <Shuffle className="w-3.5 h-3.5 text-[#8171D9]" />
                          <span>تصادفی</span>
                        </button>
                      </div>
                    )}
                  </div>

                  {activePlaylist.items.length === 0 ? (
                    <p className="py-10 text-center text-xs text-[#9297A3]">
                      این پلی‌لیست خالی است. با آیکون پوشه کنار هر آهنگ به آن قطعه اضافه کنید.
                    </p>
                  ) : (
                    <div className="space-y-1">
                      {activePlaylist.items.map((item, idx) => (
                        <div
                          key={`${activePlaylist.id}-${item.uid}`}
                          className="flex items-center gap-2 p-2 rounded-2xl hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/50"
                        >
                          <button
                            type="button"
                            onClick={() => playItem(item, activePlaylist.items)}
                            className="flex items-center gap-3 min-w-0 flex-1 text-right cursor-pointer"
                          >
                            <Artwork
                              src={item.coverUrl}
                              alt={item.title}
                              className="w-11 h-11 shrink-0"
                              rounded="rounded-xl"
                            />
                            <div className="min-w-0 flex-1">
                              <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                                {item.title}
                              </p>
                              <p className="text-xs text-[#9297A3] truncate">{item.artist}</p>
                            </div>
                          </button>

                          <div className="flex items-center gap-1 shrink-0">
                            <button
                              type="button"
                              disabled={idx === 0}
                              onClick={() =>
                                moveTrackInUserPlaylist(activePlaylist.id, idx, idx - 1)
                              }
                              aria-label="انتقال به بالا"
                              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 disabled:opacity-30 cursor-pointer"
                            >
                              <ArrowUp className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              disabled={idx === activePlaylist.items.length - 1}
                              onClick={() =>
                                moveTrackInUserPlaylist(activePlaylist.id, idx, idx + 1)
                              }
                              aria-label="انتقال به پایین"
                              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 disabled:opacity-30 cursor-pointer"
                            >
                              <ArrowDown className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() =>
                                removeTrackFromUserPlaylist(activePlaylist.id, item.uid)
                              }
                              aria-label="حذف از پلی‌لیست"
                              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg text-[#9297A3] hover:text-red-500 cursor-pointer"
                            >
                              <Trash2 className="w-4 h-4" />
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </div>
          )}
        </section>
      )}

      {/* TAB 3: OFFLINE MUSIC & DOWNLOAD MANAGER */}
      {subTab === 'offline' && (
        <section className="space-y-6">
          {/* Storage Summary */}
          <div className="rounded-3xl rs-card p-5 flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <span className="w-11 h-11 rounded-2xl bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#39C9AD] flex items-center justify-center shrink-0">
                <WifiOff className="w-5 h-5" />
              </span>
              <div>
                <p className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                  موسیقی آفلاین و مدیریت دانلودها
                </p>
                <p className="text-xs text-[#9297A3] mt-0.5">
                  {formatPersianCount(completedDownloads.length)} فایل آماده پخش بدون اینترنت · فضای
                  اشغال‌شده: {formatBytes(totalOfflineBytes)}
                </p>
              </div>
            </div>

            {downloads.length > 0 && (
              <div className="flex flex-wrap items-center gap-2">
                {completedDownloads.length > 0 && (
                  <>
                    <button
                      type="button"
                      onClick={() =>
                        playItem(
                          completedDownloads[0].item,
                          completedDownloads.map((d) => d.item)
                        )
                      }
                      className="min-h-[40px] px-4 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] text-white text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer"
                    >
                      <Play className="w-3.5 h-3.5 fill-white" />
                      <span>پخش آفلاین</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => playShuffled(completedDownloads.map((d) => d.item))}
                      className="min-h-[40px] px-4 rounded-full bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#F0EDFC] dark:hover:bg-[#8171D9]/20 text-xs font-bold text-[#22242B] dark:text-zinc-200 inline-flex items-center gap-1.5 cursor-pointer"
                    >
                      <Shuffle className="w-3.5 h-3.5 text-[#8171D9]" />
                      <span>تصادفی</span>
                    </button>
                  </>
                )}
                <button
                  type="button"
                  onClick={() => {
                    if (confirmClearDownloads) {
                      void clearAllDownloads();
                      setConfirmClearDownloads(false);
                    } else {
                      setConfirmClearDownloads(true);
                    }
                  }}
                  className={`min-h-[40px] px-4 rounded-full text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer transition-colors ${
                    confirmClearDownloads
                      ? 'bg-red-500 text-white'
                      : 'bg-[#F7F8FA] dark:bg-zinc-800 hover:text-red-500 text-[#9297A3]'
                  }`}
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>{confirmClearDownloads ? 'تأیید پاک‌سازی' : 'پاک‌سازی همه'}</span>
                </button>
              </div>
            )}
          </div>

          {/* Active & Failed Downloads Queue */}
          {activeOrFailedDownloads.length > 0 && (
            <div className="rounded-3xl rs-card p-5 space-y-3">
              <h2 className="text-sm font-extrabold text-[#22242B] dark:text-zinc-100">
                صف دانلود و وضعیت ({formatPersianCount(activeOrFailedDownloads.length)})
              </h2>
              <div className="space-y-2.5">
                {activeOrFailedDownloads.map((dl) => (
                  <div
                    key={dl.uid}
                    className="flex items-center justify-between gap-3 p-3 rounded-2xl bg-[#F7F8FA] dark:bg-zinc-900"
                  >
                    <div className="flex items-center gap-3 min-w-0 flex-1">
                      <Artwork
                        src={dl.item.coverUrl}
                        alt={dl.item.title}
                        className="w-11 h-11 shrink-0"
                        rounded="rounded-xl"
                      />
                      <div className="min-w-0 flex-1 space-y-1">
                        <p className="text-xs font-bold text-[#22242B] dark:text-zinc-100 truncate">
                          {dl.item.title}
                        </p>
                        {dl.status === 'downloading' ? (
                          <div className="space-y-1">
                            <div className="h-1.5 w-full rounded-full bg-[#EEEEF2] dark:bg-zinc-800 overflow-hidden">
                              <div
                                className="h-full bg-[#39C9AD] transition-[width]"
                                style={{ width: `${dl.progress}%` }}
                              />
                            </div>
                            <p className="text-[11px] font-mono-num text-[#39C9AD]">
                              در حال دریافت · {dl.progress}%
                            </p>
                          </div>
                        ) : (
                          <p className="text-[11px] text-red-500 truncate">
                            {dl.error || 'خطا در دانلود'}
                          </p>
                        )}
                      </div>
                    </div>

                    <div className="flex items-center gap-1 shrink-0">
                      {dl.status === 'failed' && (
                        <button
                          type="button"
                          onClick={() => downloadItem(dl.item)}
                          aria-label="تلاش مجدد"
                          className="min-h-[38px] min-w-[38px] rounded-xl flex items-center justify-center text-[#39C9AD] hover:bg-[#E5F8F3] dark:hover:bg-[#39C9AD]/15 cursor-pointer"
                        >
                          <RefreshCw className="w-4 h-4" />
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() =>
                          dl.status === 'downloading'
                            ? cancelDownload(dl.uid)
                            : removeDownload(dl.uid)
                        }
                        aria-label="لغو و حذف"
                        className="min-h-[38px] min-w-[38px] rounded-xl flex items-center justify-center text-[#9297A3] hover:text-red-500 cursor-pointer"
                      >
                        <X className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Completed Offline Tracks */}
          {completedDownloads.length === 0 ? (
            <div className="rounded-3xl rs-card p-12 text-center space-y-2">
              <span className="w-14 h-14 mx-auto rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#39C9AD] flex items-center justify-center">
                <DownloadCloud className="w-6 h-6" />
              </span>
              <p className="text-sm font-bold text-[#22242B] dark:text-zinc-200 pt-2">
                هنوز آهنگی برای پخش آفلاین دانلود نشده است.
              </p>
              <p className="text-xs text-[#9297A3]">
                با لمس آیکون دانلود کنار هر آهنگ یا اپیزود، آن را برای شنیدن بدون اینترنت ذخیره کنید.
              </p>
            </div>
          ) : (
            <div className="space-y-4">
              <div className="relative max-w-md">
                <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                <input
                  type="search"
                  value={offlineQuery}
                  onChange={(e) => setOfflineQuery(e.target.value)}
                  placeholder="جستجو در موسیقی‌های آفلاین..."
                  className="w-full min-h-[44px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 pr-10 pl-10 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
                />
              </div>

              <div className="rounded-3xl rs-card p-3 sm:p-5 space-y-1">
                {filteredOffline.map((dl) => (
                  <div
                    key={dl.uid}
                    className="flex items-center justify-between gap-3 p-2.5 rounded-2xl hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/50"
                  >
                    <button
                      type="button"
                      onClick={() =>
                        playItem(
                          dl.item,
                          filteredOffline.map((x) => x.item)
                        )
                      }
                      className="flex items-center gap-3 min-w-0 flex-1 text-right cursor-pointer"
                    >
                      <Artwork
                        src={dl.item.coverUrl}
                        alt={dl.item.title}
                        className="w-12 h-12 shrink-0"
                        rounded="rounded-xl"
                      />
                      <div className="min-w-0 flex-1">
                        <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                          {dl.item.title}
                        </p>
                        <p className="text-xs text-[#9297A3] truncate mt-0.5">
                          {dl.item.artist} · {formatBytes(dl.bytes)}
                        </p>
                      </div>
                    </button>

                    <div className="flex items-center gap-1 shrink-0">
                      <CheckCircle2 className="w-4 h-4 text-[#39C9AD]" />
                      <button
                        type="button"
                        onClick={() => removeDownload(dl.uid)}
                        aria-label="حذف فایل آفلاین"
                        className="min-h-[38px] min-w-[38px] rounded-xl flex items-center justify-center text-[#9297A3] hover:text-red-500 cursor-pointer"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </section>
      )}

      {/* TAB 4: RECENTLY PLAYED */}
      {subTab === 'recent' && (
        <section className="space-y-4">
          {recentItems.length === 0 ? (
            <div className="rounded-3xl rs-card p-12 text-center space-y-2">
              <span className="w-14 h-14 mx-auto rounded-full bg-[#F0EDFC] dark:bg-[#8171D9]/20 text-[#8171D9] flex items-center justify-center">
                <Clock className="w-6 h-6" />
              </span>
              <p className="text-sm font-bold text-[#22242B] dark:text-zinc-200 pt-2">
                تاریخچه پخش شما خالی است.
              </p>
              <p className="text-xs text-[#9297A3]">
                آهنگ‌ها و کانال‌هایی که گوش می‌دهید به‌صورت خودکار اینجا ثبت می‌شوند.
              </p>
            </div>
          ) : (
            <>
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="relative flex-1 max-w-md">
                  <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                  <input
                    type="search"
                    value={recentQuery}
                    onChange={(e) => setRecentQuery(e.target.value)}
                    placeholder="جستجو در پخش‌های اخیر..."
                    className="w-full min-h-[44px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 pr-10 pl-10 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
                  />
                  {recentQuery && (
                    <button
                      type="button"
                      onClick={() => setRecentQuery('')}
                      aria-label="پاک کردن"
                      className="absolute left-1.5 top-1/2 -translate-y-1/2 min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full text-[#9297A3] cursor-pointer"
                    >
                      <X className="w-4 h-4" />
                    </button>
                  )}
                </div>
                <div className="flex flex-wrap items-center gap-2">
                  {filteredRecent.length > 0 && (
                    <>
                      <button
                        type="button"
                        onClick={() => playItem(filteredRecent[0], filteredRecent)}
                        className="min-h-[40px] px-4 rounded-full bg-[#39C9AD] hover:bg-[#54D5BD] text-white text-xs font-bold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                      >
                        <Play className="w-3.5 h-3.5 fill-white" />
                        <span>پخش همه</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => playShuffled(filteredRecent)}
                        className="min-h-[40px] px-4 rounded-full rs-card text-[#22242B] dark:text-zinc-200 hover:border-[#8171D9]/60 text-xs font-bold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
                      >
                        <Shuffle className="w-3.5 h-3.5 text-[#8171D9]" />
                        <span>تصادفی</span>
                      </button>
                    </>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      if (confirmClearRecent) {
                        clearRecent();
                        setConfirmClearRecent(false);
                      } else {
                        setConfirmClearRecent(true);
                      }
                    }}
                    className={`min-h-[40px] px-4 rounded-full text-xs font-bold inline-flex items-center gap-1.5 cursor-pointer transition-colors ${
                      confirmClearRecent
                        ? 'bg-red-500 text-white'
                        : 'rs-card text-[#9297A3] hover:text-red-500'
                    }`}
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                    <span>{confirmClearRecent ? 'تأیید پاک‌سازی' : 'پاک‌سازی تاریخچه'}</span>
                  </button>
                </div>
              </div>

              {filteredRecent.length === 0 ? (
                <div className="rounded-3xl rs-card p-10 text-center text-xs font-semibold text-[#9297A3]">
                  موردی در تاریخچه با عبارت «{recentQuery}» پیدا نشد.
                </div>
              ) : (
                <>
                  <div className="rounded-3xl rs-card p-3 sm:p-5 space-y-1">
                    {recentSlice.visibleItems.map((item, idx) => (
                      <TrackRow
                        key={`${item.uid}-${idx}`}
                        item={item}
                        index={idx}
                        queue={filteredRecent}
                        onArtistClick={(slug, name) =>
                          onOpenDetail({ type: 'artist', slug, title: name })
                        }
                      />
                    ))}
                  </div>
                  <LazySentinel
                    hasMore={recentSlice.hasMore}
                    onLoadMore={recentSlice.loadMore}
                    label="نمایش موارد بیشتر"
                  />
                </>
              )}
            </>
          )}
        </section>
      )}
    </div>
  );
};
