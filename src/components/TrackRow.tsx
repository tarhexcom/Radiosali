import React, { useEffect, useRef, useState } from 'react';
import {
  Check,
  Download,
  FolderPlus,
  Heart,
  ListPlus,
  ListStart,
  Loader2,
  MoreVertical,
  Pause,
  Play,
} from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import type { PlayableItem } from '../types/radio';
import { detectListDir, detectTextDir, formatDuration } from '../utils/lyrics';
import { Artwork } from './Artwork';

interface TrackRowProps {
  item: PlayableItem;
  index?: number;
  queue?: PlayableItem[];
  dir?: 'ltr' | 'rtl';
  onArtistClick?: (slug: string, name: string) => void;
}

export const TrackRow: React.FC<TrackRowProps> = ({
  item,
  index,
  queue,
  dir,
  onArtistClick,
}) => {
  const {
    currentItem,
    isPlaying,
    playItem,
    togglePlay,
    toggleLike,
    isLiked,
    addToQueue,
    playNext,
    downloadItem,
    cancelDownload,
    getDownloadRecord,
    setPlaylistPickerItem,
    openArtistProfile,
  } = usePlayer();

  const [menuOpen, setMenuOpen] = useState(false);
  const [openUpward, setOpenUpward] = useState(false);
  const menuRef = useRef<HTMLDivElement | null>(null);
  const triggerRef = useRef<HTMLButtonElement | null>(null);

  const isCurrent = currentItem?.uid === item.uid;
  const liked = isLiked(item.uid);
  const dlRecord = getDownloadRecord(item.uid);
  const isDownloaded = dlRecord?.status === 'completed';
  const isDownloading = dlRecord?.status === 'downloading';

  const rowDir = dir ?? detectListDir(queue, item);
  const itemDir = detectTextDir(`${item.title} ${item.artist}`);
  const isLtr = rowDir === 'ltr';

  useEffect(() => {
    if (!menuOpen) return;
    const handleOutside = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setMenuOpen(false);
      }
    };
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setMenuOpen(false);
    };
    document.addEventListener('mousedown', handleOutside);
    document.addEventListener('keydown', handleKey);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      document.removeEventListener('keydown', handleKey);
    };
  }, [menuOpen]);

  const handleRowPlay = () => {
    if (isCurrent) {
      togglePlay();
    } else {
      playItem(item, queue);
    }
  };

  const handleDownloadClick = () => {
    if (item.kind === 'live') return;
    if (isDownloading) {
      cancelDownload(item.uid);
    } else if (!isDownloaded) {
      downloadItem(item);
    }
  };

  const handleToggleMenu = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (!menuOpen && triggerRef.current) {
      const rect = triggerRef.current.getBoundingClientRect();
      setOpenUpward(rect.bottom + 255 > window.innerHeight);
    }
    setMenuOpen((prev) => !prev);
  };

  return (
    <div
      dir={rowDir}
      className={`group relative h-[64px] min-h-[64px] flex items-center gap-2.5 sm:gap-3 px-2 sm:px-3 rounded-2xl transition-colors ${
        isCurrent
          ? 'bg-[#E5F8F3] dark:bg-[#39C9AD]/14'
          : 'hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/50'
      }`}
    >
      {index !== undefined && (
        <span
          className={`hidden sm:inline-block w-6 text-center text-xs font-mono-num shrink-0 ${
            isCurrent ? 'text-[#39C9AD] font-bold' : 'text-[#9297A3] dark:text-zinc-500'
          }`}
        >
          {String(index + 1).padStart(2, '0')}
        </span>
      )}

      <button
        type="button"
        onClick={handleRowPlay}
        aria-label={isCurrent && isPlaying ? `توقف ${item.title}` : `پخش ${item.title}`}
        className="relative w-12 h-12 shrink-0 rounded-xl overflow-hidden cursor-pointer focus-visible:outline-2 focus-visible:outline-[#39C9AD]"
      >
        <Artwork src={item.coverUrl} alt={item.title} className="w-12 h-12" rounded="rounded-xl" />
        <div
          className={`absolute inset-0 flex items-center justify-center bg-[#22242B]/50 transition-opacity ${
            isCurrent ? 'opacity-100' : 'opacity-0 group-hover:opacity-100'
          }`}
        >
          {isCurrent && isPlaying ? (
            <Pause className="w-5 h-5 text-white fill-white" />
          ) : (
            <Play className="w-5 h-5 text-white fill-white" />
          )}
        </div>
      </button>

      <div className="min-w-0 flex-1">
        <button
          type="button"
          onClick={handleRowPlay}
          className={`block w-full text-sm font-bold truncate cursor-pointer ${
            isLtr ? 'text-left' : 'text-right'
          } ${
            isCurrent
              ? 'text-[#28A88F] dark:text-[#54D5BD]'
              : 'text-[#22242B] dark:text-zinc-100'
          }`}
        >
          <span dir={itemDir}>{item.title}</span>
        </button>
        <div className="flex items-center justify-start gap-1.5 text-xs text-[#9297A3] dark:text-zinc-400 mt-0.5 min-w-0 overflow-hidden">
          {item.kind === 'track' ? (
            <button
              type="button"
              onClick={() => {
                if (item.artistSlug && onArtistClick) {
                  onArtistClick(item.artistSlug, item.artist);
                } else {
                  openArtistProfile(item.artist, item.artistSlug);
                }
              }}
              dir={itemDir}
              className="hover:text-[#39C9AD] hover:underline truncate cursor-pointer font-medium min-w-0"
            >
              {item.artist}
            </button>
          ) : (
            <span dir={itemDir} className="truncate min-w-0">{item.artist}</span>
          )}
          {item.subtitle && (
            <>
              <span aria-hidden="true" className="hidden sm:inline shrink-0">·</span>
              <span className="hidden sm:inline truncate min-w-0">{item.subtitle}</span>
            </>
          )}
          {liked && (
            <Heart
              aria-label="علاقه‌مندی"
              className="w-3 h-3 shrink-0 fill-[#39C9AD] text-[#39C9AD] lg:hidden"
            />
          )}
          {isDownloading && (
            <Loader2
              aria-label="در حال دانلود"
              className="w-3 h-3 shrink-0 animate-spin text-[#8171D9]"
            />
          )}
          {isDownloaded && (
            <span className="text-[10px] text-[#39C9AD] font-semibold shrink-0">
              آفلاین
            </span>
          )}
        </div>
      </div>

      {item.durationSeconds ? (
        <span className="hidden sm:inline-block text-xs font-mono-num text-[#9297A3] dark:text-zinc-500 shrink-0">
          {formatDuration(item.durationSeconds)}
        </span>
      ) : null}

      <div className="flex items-center gap-0.5 sm:gap-1 shrink-0">
        <button
          type="button"
          onClick={handleRowPlay}
          title={isCurrent && isPlaying ? 'توقف' : 'پخش'}
          aria-label={isCurrent && isPlaying ? `توقف ${item.title}` : `پخش ${item.title}`}
          className={`min-h-[40px] min-w-[40px] w-10 h-10 flex items-center justify-center rounded-full transition-colors cursor-pointer ${
            isCurrent
              ? 'bg-[#39C9AD] text-white shadow-xs shadow-[#39C9AD]/30'
              : 'bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#28A88F] dark:text-[#54D5BD] hover:bg-[#39C9AD] hover:text-white'
          }`}
        >
          {isCurrent && isPlaying ? (
            <Pause className="w-4 h-4 fill-current" />
          ) : (
            <Play className="w-4 h-4 fill-current" />
          )}
        </button>

        <button
          type="button"
          onClick={() => toggleLike(item)}
          title={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
          aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
          className={`hidden lg:flex min-h-[36px] min-w-[36px] items-center justify-center rounded-full transition-colors cursor-pointer ${
            liked
              ? 'text-[#39C9AD]'
              : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 hover:bg-[#EEEEF2] dark:hover:bg-zinc-800'
          }`}
        >
          <Heart className={`w-4 h-4 ${liked ? 'fill-[#39C9AD]' : ''}`} />
        </button>

        <div ref={menuRef} className="relative">
          <button
            ref={triggerRef}
            type="button"
            onClick={handleToggleMenu}
            title="گزینه‌های بیشتر"
            aria-label="گزینه‌های بیشتر"
            aria-expanded={menuOpen}
            className="w-8 h-9 flex items-center justify-center rounded-full text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 hover:bg-[#EEEEF2] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
          >
            <MoreVertical className="w-4 h-4" />
          </button>

          {menuOpen && (
            <div
              dir="rtl"
              role="menu"
              className={`absolute z-40 w-48 rounded-2xl rs-card border border-[#EEEEF2] dark:border-zinc-700/80 shadow-xl py-1.5 ${
                isLtr ? 'right-0' : 'left-0'
              } ${openUpward ? 'bottom-full mb-1.5' : 'top-full mt-1.5'}`}
            >
              <button
                type="button"
                role="menuitem"
                onClick={() => {
                  toggleLike(item);
                  setMenuOpen(false);
                }}
                className="w-full flex items-center gap-2.5 px-3.5 py-2.5 text-xs font-semibold text-right text-[#22242B] dark:text-zinc-100 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/70 transition-colors cursor-pointer"
              >
                <Heart
                  className={`w-4 h-4 shrink-0 ${
                    liked ? 'fill-[#39C9AD] text-[#39C9AD]' : 'text-[#9297A3]'
                  }`}
                />
                <span className="truncate">
                  {liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
                </span>
              </button>

              {item.kind !== 'live' && (
                <>
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      handleDownloadClick();
                      setMenuOpen(false);
                    }}
                    className="w-full flex items-center gap-2.5 px-3.5 py-2.5 text-xs font-semibold text-right text-[#22242B] dark:text-zinc-100 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/70 transition-colors cursor-pointer"
                  >
                    {isDownloading ? (
                      <Loader2 className="w-4 h-4 shrink-0 animate-spin text-[#8171D9]" />
                    ) : isDownloaded ? (
                      <Check className="w-4 h-4 shrink-0 text-[#39C9AD]" />
                    ) : (
                      <Download className="w-4 h-4 shrink-0 text-[#9297A3]" />
                    )}
                    <span className="truncate">
                      {isDownloaded
                        ? 'ذخیره شده آفلاین'
                        : isDownloading
                        ? `لغو دانلود (${dlRecord?.progress ?? 0}%)`
                        : 'دانلود برای پخش آفلاین'}
                    </span>
                  </button>

                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      setPlaylistPickerItem(item);
                      setMenuOpen(false);
                    }}
                    className="w-full flex items-center gap-2.5 px-3.5 py-2.5 text-xs font-semibold text-right text-[#22242B] dark:text-zinc-100 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/70 transition-colors cursor-pointer"
                  >
                    <FolderPlus className="w-4 h-4 shrink-0 text-[#9297A3]" />
                    <span className="truncate">افزودن به پلی‌لیست</span>
                  </button>

                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      playNext(item);
                      setMenuOpen(false);
                    }}
                    className="w-full flex items-center gap-2.5 px-3.5 py-2.5 text-xs font-semibold text-right text-[#22242B] dark:text-zinc-100 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/70 transition-colors cursor-pointer"
                  >
                    <ListStart className="w-4 h-4 shrink-0 text-[#39C9AD]" />
                    <span className="truncate">پخش به‌عنوان بعدی</span>
                  </button>

                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      addToQueue(item);
                      setMenuOpen(false);
                    }}
                    className="w-full flex items-center gap-2.5 px-3.5 py-2.5 text-xs font-semibold text-right text-[#22242B] dark:text-zinc-100 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800/70 transition-colors cursor-pointer"
                  >
                    <ListPlus className="w-4 h-4 shrink-0 text-[#9297A3]" />
                    <span className="truncate">افزودن به صف پخش</span>
                  </button>
                </>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
