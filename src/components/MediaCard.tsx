import React from 'react';
import { Pause, Play } from 'lucide-react';
import { Artwork } from './Artwork';

/**
 * Single unified sizing & spacing rules for all cards across radiosali (Web):
 * - Playlist/Channel banner cards: 16:10 header + fixed 44px footer, 16px (gap-4) grid/rail gap
 * - Square media cards (Albums, Recently Played, Podcasts, Audiobooks): p-3, aspect-square, rounded-xl art, fixed 42px two-line footer
 * - Track/Music rows: fixed 64px height
 */
export const PLAYLIST_GRID_CLASS = 'grid grid-cols-2 sm:grid-cols-2 lg:grid-cols-4 gap-3 sm:gap-4 items-stretch';
export const MEDIA_GRID_CLASS = 'grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-3 sm:gap-4 items-stretch';
export const PLAYLIST_RAIL_ITEM_CLASS = 'w-[252px] sm:w-[272px] shrink-0 snap-start';
export const MEDIA_RAIL_ITEM_CLASS = 'w-[152px] sm:w-[164px] shrink-0 snap-start';

interface MediaCardProps {
  image?: string | null;
  title: string;
  subtitle: string;
  onClick: () => void;
  active?: boolean;
  isPlaying?: boolean;
  showPlayButton?: boolean;
  accent?: 'mint' | 'purple';
  className?: string;
}

export const MediaCard: React.FC<MediaCardProps> = ({
  image,
  title,
  subtitle,
  onClick,
  active = false,
  isPlaying = false,
  showPlayButton = false,
  accent = 'mint',
  className = '',
}) => {
  const hoverBorder =
    accent === 'purple' ? 'hover:border-[#8171D9]/55' : 'hover:border-[#39C9AD]/55';

  return (
    <button
      type="button"
      onClick={onClick}
      className={`group w-full h-full text-right rounded-2xl p-3 rs-card transition-all cursor-pointer flex flex-col ${
        active ? 'border-[#39C9AD] ring-2 ring-[#39C9AD]/35' : hoverBorder
      } ${className}`}
    >
      <div className="relative w-full aspect-square overflow-hidden rounded-xl mb-2.5 bg-[#F7F8FA] dark:bg-[#1B202B] shrink-0">
        <Artwork
          src={image}
          alt={title}
          className="w-full h-full group-hover:scale-[1.04] transition-transform duration-200"
          rounded="rounded-xl"
        />
        {showPlayButton && (
          <span
            className={`absolute bottom-2 left-2 w-8 h-8 rounded-full bg-[#39C9AD] text-white flex items-center justify-center shadow-md transition-transform group-hover:scale-105 ${
              active ? 'opacity-100' : 'opacity-95'
            }`}
          >
            {active && isPlaying ? (
              <Pause className="w-3.5 h-3.5 fill-white" />
            ) : (
              <Play className="w-3.5 h-3.5 fill-white" />
            )}
          </span>
        )}
      </div>

      {/* Fixed 2-line footer so every card in every row shares the exact same height */}
      <div className="h-[42px] flex flex-col justify-between min-w-0 w-full mt-auto">
        <p className="text-[13px] leading-[19px] font-bold text-[#22242B] dark:text-zinc-100 truncate">
          {title}
        </p>
        <p className="text-[11px] leading-[16px] text-[#9297A3] dark:text-zinc-400 truncate">
          {subtitle}
        </p>
      </div>
    </button>
  );
};
