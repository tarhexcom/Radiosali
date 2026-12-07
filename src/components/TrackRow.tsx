import React from 'react';
import { Heart, ListPlus, Pause, Play } from 'lucide-react';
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
  const { currentItem, isPlaying, playItem, togglePlay, toggleLike, isLiked, addToQueue } =
    usePlayer();

  const isCurrent = currentItem?.uid === item.uid;
  const liked = isLiked(item.uid);

  const handleRowPlay = () => {
    if (isCurrent) {
      togglePlay();
    } else {
      playItem(item, queue);
    }
  };

  return (
    <div
      className={`group flex items-center gap-3 px-3 py-2 rounded-xl transition-colors ${
        isCurrent
          ? 'bg-amber-500/10 dark:bg-amber-500/12'
          : 'hover:bg-zinc-200/60 dark:hover:bg-zinc-800/50'
      }`}
    >
      {index !== undefined && (
        <span className="hidden sm:inline-block w-6 text-center text-xs font-mono-num text-zinc-400 dark:text-zinc-500 shrink-0">
          {String(index + 1).padStart(2, '0')}
        </span>
      )}

      <button
        type="button"
        onClick={handleRowPlay}
        aria-label={isCurrent && isPlaying ? `توقف ${item.title}` : `پخش ${item.title}`}
        className="relative w-12 h-12 shrink-0 rounded-lg overflow-hidden cursor-pointer focus-visible:outline-2 focus-visible:outline-amber-500"
      >
        <Artwork src={item.coverUrl} alt={item.title} className="w-12 h-12" rounded="rounded-lg" />
        <div
          className={`absolute inset-0 flex items-center justify-center bg-black/45 transition-opacity ${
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
          className={`block w-full text-right text-sm font-semibold truncate cursor-pointer ${
            isCurrent
              ? 'text-amber-600 dark:text-amber-400'
              : 'text-zinc-900 dark:text-zinc-100'
          }`}
        >
          {item.title}
        </button>
        <div className="flex items-center gap-1.5 text-xs text-zinc-500 dark:text-zinc-400 mt-0.5 truncate">
          {item.artistSlug && onArtistClick ? (
            <button
              type="button"
              onClick={() => onArtistClick(item.artistSlug!, item.artist)}
              className="hover:text-zinc-900 dark:hover:text-zinc-200 hover:underline truncate cursor-pointer"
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
        </div>
      </div>

      {item.durationSeconds ? (
        <span className="hidden xs:inline-block text-xs font-mono-num text-zinc-400 dark:text-zinc-500 shrink-0">
          {formatDuration(item.durationSeconds)}
        </span>
      ) : null}

      <div className="flex items-center gap-0.5 shrink-0">
        <button
          type="button"
          onClick={() => addToQueue(item)}
          title="افزودن به صف پخش"
          aria-label="افزودن به صف پخش"
          className="hidden sm:flex min-h-[40px] min-w-[40px] items-center justify-center rounded-lg text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100 hover:bg-zinc-200/70 dark:hover:bg-zinc-800 transition-colors cursor-pointer"
        >
          <ListPlus className="w-4 h-4" />
        </button>
        <button
          type="button"
          onClick={() => toggleLike(item)}
          title={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
          aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
          className={`min-h-[44px] min-w-[44px] sm:min-h-[40px] sm:min-w-[40px] flex items-center justify-center rounded-lg transition-colors cursor-pointer ${
            liked
              ? 'text-amber-500'
              : 'text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
          }`}
        >
          <Heart className={`w-4 h-4 ${liked ? 'fill-amber-500' : ''}`} />
        </button>
      </div>
    </div>
  );
};
