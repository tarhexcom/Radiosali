import React, { useMemo, useState } from 'react';
import { Loader2, Pause, Play, Radio } from 'lucide-react';
import { Artwork } from '../components/Artwork';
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
        <div className="flex items-center gap-2 text-xs font-semibold text-amber-600 dark:text-amber-400">
          <Radio className="w-4 h-4" />
          <span>پخش ۲۴ ساعته آنلاین</span>
        </div>
        <h1 className="text-2xl sm:text-3xl font-extrabold text-zinc-900 dark:text-zinc-50">
          کانال‌های رادیو زنده
        </h1>
        <p className="text-sm text-zinc-500 dark:text-zinc-400">
          با یک لمس به استریم زنده هر کانال از رادیو صالح‌بازار متصل شوید.
        </p>
      </header>

      {/* Interactive Style Filter Buttons */}
      {styles.length > 2 && (
        <div className="flex items-center gap-1.5 overflow-x-auto pb-1 no-scrollbar">
          {styles.map((style) => {
            const active = selectedStyle === style;
            return (
              <button
                key={style}
                type="button"
                onClick={() => setSelectedStyle(style)}
                className={`min-h-[40px] px-4 py-1.5 rounded-xl text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  active
                    ? 'bg-amber-500 text-zinc-950'
                    : 'bg-zinc-200/75 dark:bg-[#151922] text-zinc-700 dark:text-zinc-300 hover:bg-zinc-300/70 dark:hover:bg-zinc-800'
                }`}
              >
                {style}
              </button>
            );
          })}
        </div>
      )}

      {filtered.length === 0 ? (
        <div className="rounded-2xl bg-white dark:bg-[#13161D] border border-zinc-200 dark:border-zinc-800 p-10 text-center text-sm text-zinc-500 dark:text-zinc-400">
          کانال زنده‌ای در این دسته‌بندی یافت نشد.
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
          {filtered.map((channel) => {
            const isCurrent = currentItem?.uid === `live:${channel.slug}`;
            const isThisPlaying = isCurrent && isPlaying;
            const isThisBuffering = isCurrent && isBuffering;

            return (
              <div
                key={channel.id}
                className={`flex items-center gap-4 p-4 rounded-2xl border transition-colors ${
                  isCurrent
                    ? 'bg-amber-500/10 border-amber-500/45'
                    : 'bg-white dark:bg-[#13161D] border-zinc-200/80 dark:border-zinc-800/80 hover:border-zinc-300 dark:hover:border-zinc-700'
                }`}
              >
                <Artwork
                  src={channel.banner_url}
                  mosaic={channel.banner_covers}
                  alt={channel.name}
                  className="w-20 h-20 shrink-0"
                  rounded="rounded-xl"
                />

                <div className="min-w-0 flex-1 space-y-1">
                  <div className="flex items-center gap-2">
                    {isThisPlaying && (
                      <span className="inline-flex items-end gap-[2px] h-3.5 shrink-0" aria-hidden="true">
                        <span className="w-[2px] h-full bg-amber-500 rounded-full eq-bar" />
                        <span
                          className="w-[2px] h-full bg-amber-500 rounded-full eq-bar"
                          style={{ animationDelay: '0.2s' }}
                        />
                        <span
                          className="w-[2px] h-full bg-amber-500 rounded-full eq-bar"
                          style={{ animationDelay: '0.4s' }}
                        />
                      </span>
                    )}
                    <h2 className="text-base font-bold text-zinc-900 dark:text-zinc-100 truncate">
                      {channel.name}
                    </h2>
                  </div>

                  <p className="text-xs text-zinc-500 dark:text-zinc-400 truncate">
                    {isThisPlaying && currentItem?.title
                      ? `در حال پخش: ${currentItem.title}`
                      : channel.style || 'رادیو زنده'}
                  </p>

                  {channel.description && (
                    <p className="text-xs text-zinc-500 dark:text-zinc-400 line-clamp-2 leading-relaxed">
                      {channel.description}
                    </p>
                  )}
                </div>

                <button
                  type="button"
                  onClick={() => (isCurrent ? togglePlay() : playLiveChannel(channel))}
                  aria-label={isThisPlaying ? `توقف ${channel.name}` : `پخش ${channel.name}`}
                  className="min-h-[48px] min-w-[48px] rounded-full bg-amber-500 text-zinc-950 flex items-center justify-center hover:bg-amber-400 active:scale-95 transition-all shrink-0 shadow-md shadow-amber-500/20 cursor-pointer"
                >
                  {isThisBuffering ? (
                    <Loader2 className="w-5 h-5 animate-spin" />
                  ) : isThisPlaying ? (
                    <Pause className="w-5 h-5 fill-zinc-950" />
                  ) : (
                    <Play className="w-5 h-5 fill-zinc-950" />
                  )}
                </button>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
};
