import React, { useMemo, useState } from 'react';
import { Radio } from 'lucide-react';
import { ChannelBannerCard } from '../components/ChannelBanner';
import { InternationalRadioSection } from '../components/InternationalRadioSection';
import { usePlayer } from '../context/PlayerContext';
import type { RadioChannel } from '../types/radio';

interface LiveRadioViewProps {
  channels: RadioChannel[];
}

export const LiveRadioView: React.FC<LiveRadioViewProps> = ({ channels }) => {
  const { currentItem, isPlaying, isBuffering, playLiveChannel, togglePlay } = usePlayer();
  const [selectedStyle, setSelectedStyle] = useState<string>('همه');

  const styles = useMemo(() => {
    const unique = new Set<string>();
    for (const ch of channels) {
      if (ch.style && ch.style.trim()) unique.add(ch.style.trim());
    }
    return ['همه', ...Array.from(unique)];
  }, [channels]);

  const filtered = useMemo(() => {
    if (selectedStyle === 'همه') return channels;
    return channels.filter((c) => c.style?.trim() === selectedStyle);
  }, [channels, selectedStyle]);

  return (
    <div className="space-y-6">
      <header className="space-y-2">
        <div className="flex items-center gap-2 text-xs font-bold text-[#39C9AD]">
          <Radio className="w-4 h-4" />
          <span>پخش ۲۴ ساعته آنلاین</span>
        </div>
        <h1 className="text-2xl sm:text-3xl font-extrabold text-[#22242B] dark:text-zinc-50">
          کانال‌های رادیو زنده
        </h1>
        <p className="text-sm text-[#9297A3] dark:text-zinc-400">
          موزیک بی نهایت با پخش رادیویی زنده رادیوسالی. با یک لمس به جریان مداوم موسیقی متصل شوید.
        </p>
      </header>

      {/* Interactive Style Filter Buttons */}
      {styles.length > 2 && (
        <div className="flex items-center gap-2 overflow-x-auto pb-1 no-scrollbar">
          {styles.map((style) => {
            const active = selectedStyle === style;
            return (
              <button
                key={style}
                type="button"
                onClick={() => setSelectedStyle(style)}
                className={`min-h-[40px] px-4 py-1.5 rounded-full text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  active
                    ? 'bg-[#39C9AD] text-white shadow-sm shadow-[#39C9AD]/25'
                    : 'rs-card text-[#22242B] dark:text-zinc-300 hover:border-[#39C9AD]/50'
                }`}
              >
                {style}
              </button>
            );
          })}
        </div>
      )}

      {filtered.length === 0 ? (
        <div className="rounded-3xl rs-card p-10 text-center text-sm text-[#9297A3] dark:text-zinc-400">
          کانال زنده‌ای در این دسته‌بندی یافت نشد.
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
          {filtered.map((channel) => {
            const isCurrent = currentItem?.uid === `live:${channel.slug}`;
            const isThisPlaying = isCurrent && isPlaying;
            const isThisBuffering = isCurrent && isBuffering;
            const nowText =
              isCurrent && currentItem?.title
                ? `${currentItem.title}${currentItem.artist ? ` — ${currentItem.artist}` : ''}`
                : null;

            return (
              <ChannelBannerCard
                key={channel.id}
                channel={channel}
                layout="wide"
                isLive
                isActive={isCurrent}
                isPlaying={isThisPlaying}
                isBuffering={isThisBuffering}
                nowPlayingText={nowText}
                onClick={() => (isCurrent ? togglePlay() : playLiveChannel(channel))}
              />
            );
          })}
        </div>
      )}

      <InternationalRadioSection />
    </div>
  );
};
