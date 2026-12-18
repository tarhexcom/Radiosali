import React from 'react';
import {
  Check,
  Download,
  FolderPlus,
  Heart,
  ListPlus,
  Loader2,
  Pause,
  Play,
} from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import type { PlayableItem } from '../types/radio';
import { formatDuration } from '../utils/lyrics';
import { Artwork } from './Artwork';

interface TrackRowProps {
  item: PlayableItem;
  index?: number;
  queue?: PlayableItem[];
  onArtistClick?: (slug: string, name: string) => void;
}

export const TrackRow: React.FC<TrackRowProps> = ({ item, index, queue, onArtistClick }) => {
  const {
    currentItem,
    isPlaying,
    playItem,
    togglePlay,
    toggleLike,
    isLiked,
    addToQueue,
    downloadItem,
    cancelDownload,
    getDownloadRecord,
    setPlaylistPickerItem,
    openArtistProfile,
  } = usePlayer();

  const isCurrent = currentItem?.uid === item.uid;
  const liked = isLiked(item.uid);
  const dlRecord = getDownloadRecord(item.uid);
  const isDownloaded = dlRecord?.status === 'completed';
  const isDownloading = dlRecord?.status === 'downloading';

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

  return (
    <div
      className={`group h-[64px] min-h-[64px] flex items-center gap-3 px-3 rounded-2xl transition-colors ${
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
          className={`block w-full text-right text-sm font-bold truncate cursor-pointer ${
            isCurrent
              ? 'text-[#28A88F] dark:text-[#54D5BD]'
              : 'text-[#22242B] dark:text-zinc-100'
          }`}
        >
          {item.title}
        </button>
        <div className="flex items-center gap-1.5 text-xs text-[#9297A3] dark:text-zinc-400 mt-0.5 truncate">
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
              className="hover:text-[#39C9AD] hover:underline truncate cursor-pointer font-medium"
            >
              {item.artist}
            </button>
          ) : (
            <span className="truncate">{item.artist}</span>
          )}
          {item.subtitle && (
            <>
              <span aria-hidden="true">·</span>
              <span className="truncate">{item.subtitle}</span>
            </>
          )}
          {isDownloaded && (
            <>
              <span aria-hidden="true">·</span>
              <span className="text-[#39C9AD] font-semibold">آفلاین</span>
            </>
          )}
        </div>
      </div>

      {item.durationSeconds ? (
        <span className="hidden xs:inline-block text-xs font-mono-num text-[#9297A3] dark:text-zinc-500 shrink-0">
          {formatDuration(item.durationSeconds)}
        </span>
      ) : null}

      <div className="flex items-center gap-1 shrink-0">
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

        {item.kind !== 'live' && (
          <>
            <button
              type="button"
              onClick={handleDownloadClick}
              title={
                isDownloaded
                  ? 'ذخیره شده برای پخش آفلاین'
                  : isDownloading
                  ? `در حال دانلود (${dlRecord?.progress ?? 0}%)`
                  : 'دانلود برای پخش آفلاین'
              }
              aria-label="دانلود آفلاین"
              className={`min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                isDownloaded
                  ? 'text-[#39C9AD]'
                  : isDownloading
                  ? 'text-[#8171D9]'
                  : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 hover:bg-[#EEEEF2] dark:hover:bg-zinc-800'
              }`}
            >
              {isDownloading ? (
                <Loader2 className="w-4 h-4 animate-spin" />
              ) : isDownloaded ? (
                <Check className="w-4 h-4" />
              ) : (
                <Download className="w-4 h-4" />
              )}
            </button>

            <button
              type="button"
              onClick={() => setPlaylistPickerItem(item)}
              title="افزودن به پلی‌لیست"
              aria-label="افزودن به پلی‌لیست"
              className="hidden sm:flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl text-[#9297A3] hover:text-[#8171D9] hover:bg-[#F0EDFC] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
            >
              <FolderPlus className="w-4 h-4" />
            </button>

            <button
              type="button"
              onClick={() => addToQueue(item)}
              title="افزودن به صف پخش"
              aria-label="افزودن به صف پخش"
              className="hidden md:flex min-h-[40px] min-w-[40px] items-center justify-center rounded-xl text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 hover:bg-[#EEEEF2] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
            >
              <ListPlus className="w-4 h-4" />
            </button>
          </>
        )}

        <button
          type="button"
          onClick={() => toggleLike(item)}
          title={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
          aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
          className={`min-h-[44px] min-w-[44px] sm:min-h-[40px] sm:min-w-[40px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
            liked
              ? 'text-[#39C9AD]'
              : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
          }`}
        >
          <Heart className={`w-4 h-4 ${liked ? 'fill-[#39C9AD]' : ''}`} />
        </button>
      </div>
    </div>
  );
};
