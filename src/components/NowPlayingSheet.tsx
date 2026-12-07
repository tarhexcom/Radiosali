import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ChevronDown,
  Gauge,
  Heart,
  ListMusic,
  Loader2,
  MicVocal,
  Moon,
  Pause,
  Play,
  Radio,
  Repeat,
  Repeat1,
  RotateCcw,
  RotateCw,
  Shuffle,
  SkipBack,
  SkipForward,
  Trash2,
} from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import { formatDuration, parseLrcLyrics } from '../utils/lyrics';
import { Artwork } from './Artwork';

type SheetTab = 'player' | 'lyrics' | 'queue';

const SLEEP_PRESETS = [
  { label: 'خاموش', minutes: null },
  { label: '۱۵ دقیقه', minutes: 15 },
  { label: '۳۰ دقیقه', minutes: 30 },
  { label: '۴۵ دقیقه', minutes: 45 },
  { label: '۶۰ دقیقه', minutes: 60 },
];

const SPEED_PRESETS = [0.75, 1, 1.25, 1.5, 2];

export const NowPlayingSheet: React.FC = () => {
  const {
    currentItem,
    queue,
    currentIndex,
    isPlaying,
    isBuffering,
    currentTime,
    duration,
    playbackRate,
    shuffle,
    repeatMode,
    sleepSecondsLeft,
    isNowPlayingOpen,
    setIsNowPlayingOpen,
    togglePlay,
    nextTrack,
    prevTrack,
    seek,
    skipBy,
    setPlaybackRate,
    toggleShuffle,
    cycleRepeatMode,
    setSleepTimer,
    toggleLike,
    isLiked,
    playItem,
    removeFromQueue,
  } = usePlayer();

  const [activeTab, setActiveTab] = useState<SheetTab>('player');
  const [showSleepMenu, setShowSleepMenu] = useState(false);
  const [showSpeedMenu, setShowSpeedMenu] = useState(false);
  const activeLyricRef = useRef<HTMLButtonElement | null>(null);

  const lyrics = useMemo(() => parseLrcLyrics(currentItem?.lyrics), [currentItem?.lyrics]);

  const activeLyricIndex = useMemo(() => {
    if (lyrics.length === 0) return -1;
    let idx = -1;
    for (let i = 0; i < lyrics.length; i++) {
      if (lyrics[i].time >= 0 && currentTime >= lyrics[i].time - 0.25) {
        idx = i;
      }
    }
    return idx;
  }, [lyrics, currentTime]);

  useEffect(() => {
    if (activeTab === 'lyrics' && activeLyricRef.current) {
      activeLyricRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [activeLyricIndex, activeTab]);

  useEffect(() => {
    if (!isNowPlayingOpen) {
      setShowSleepMenu(false);
      setShowSpeedMenu(false);
    }
  }, [isNowPlayingOpen]);

  if (!isNowPlayingOpen || !currentItem) return null;

  const isLive = currentItem.kind === 'live';
  const isSpoken = currentItem.kind === 'podcast' || currentItem.kind === 'audiobook';
  const liked = isLiked(currentItem.uid);
  const progressPct = !isLive && duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;

  return (
    <div className="fixed inset-0 z-50 bg-[#F6F6F8] dark:bg-[#0B0D11] flex flex-col overflow-hidden">
      {/* Subtle ambient glow derived from warm studio palette */}
      <div
        className="pointer-events-none absolute inset-x-0 top-0 h-72 opacity-20 dark:opacity-25"
        style={{
          background: 'radial-gradient(ellipse at 50% 0%, rgba(245, 158, 11, 0.45), transparent 72%)',
        }}
      />

      {/* Top Bar */}
      <div className="relative z-10 flex items-center justify-between px-4 sm:px-8 h-16 shrink-0 border-b border-zinc-200/70 dark:border-zinc-800/70">
        <button
          type="button"
          onClick={() => setIsNowPlayingOpen(false)}
          aria-label="بستن صفحه پخش"
          className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-zinc-600 dark:text-zinc-300 hover:bg-zinc-200/70 dark:hover:bg-zinc-800 transition-colors cursor-pointer"
        >
          <ChevronDown className="w-6 h-6" />
        </button>

        {/* Segmented tabs for Player / Lyrics / Queue */}
        <div className="flex items-center gap-1 p-1 rounded-xl bg-zinc-200/80 dark:bg-zinc-900">
          <button
            type="button"
            onClick={() => setActiveTab('player')}
            className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              activeTab === 'player'
                ? 'bg-white dark:bg-[#1A1E27] text-zinc-900 dark:text-zinc-100 shadow-xs'
                : 'text-zinc-500 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
            }`}
          >
            در حال پخش
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('lyrics')}
            className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer flex items-center gap-1.5 ${
              activeTab === 'lyrics'
                ? 'bg-white dark:bg-[#1A1E27] text-zinc-900 dark:text-zinc-100 shadow-xs'
                : 'text-zinc-500 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
            }`}
          >
            <MicVocal className="w-3.5 h-3.5" />
            <span>متن آهنگ</span>
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('queue')}
            className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer flex items-center gap-1.5 ${
              activeTab === 'queue'
                ? 'bg-white dark:bg-[#1A1E27] text-zinc-900 dark:text-zinc-100 shadow-xs'
                : 'text-zinc-500 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
            }`}
          >
            <ListMusic className="w-3.5 h-3.5" />
            <span>صف پخش</span>
          </button>
        </div>

        <button
          type="button"
          onClick={() => {
            setShowSleepMenu((s) => !s);
            setShowSpeedMenu(false);
          }}
          aria-label="تایمر خواب"
          className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
            sleepSecondsLeft !== null
              ? 'text-amber-500 bg-amber-500/12'
              : 'text-zinc-600 dark:text-zinc-300 hover:bg-zinc-200/70 dark:hover:bg-zinc-800'
          }`}
        >
          <Moon className="w-5 h-5" />
        </button>
      </div>

      {/* Sleep Timer Popover */}
      {showSleepMenu && (
        <div className="relative z-20 mx-auto mt-3 px-4 w-full max-w-md">
          <div className="rounded-2xl bg-white dark:bg-[#151922] border border-zinc-200 dark:border-zinc-800 p-4 shadow-xl">
            <div className="flex items-center justify-between mb-3">
              <span className="text-xs font-bold text-zinc-900 dark:text-zinc-100">
                تایمر خواب خودکار
              </span>
              {sleepSecondsLeft !== null && (
                <span className="text-xs font-mono-num text-amber-500">
                  باقیمانده: {formatDuration(sleepSecondsLeft)}
                </span>
              )}
            </div>
            <div className="grid grid-cols-5 gap-1.5">
              {SLEEP_PRESETS.map((preset) => (
                <button
                  key={preset.label}
                  type="button"
                  onClick={() => {
                    setSleepTimer(preset.minutes);
                    setShowSleepMenu(false);
                  }}
                  className="min-h-[40px] rounded-xl text-xs font-medium bg-zinc-100 dark:bg-zinc-800 text-zinc-800 dark:text-zinc-200 hover:bg-amber-500 hover:text-zinc-950 transition-colors cursor-pointer whitespace-nowrap"
                >
                  {preset.label}
                </button>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* Main Content */}
      <div className="relative z-10 flex-1 overflow-y-auto px-5 sm:px-8 py-6 flex flex-col items-center">
        {activeTab === 'player' && (
          <div className="w-full max-w-md my-auto flex flex-col items-center">
            <div className="w-64 h-64 sm:w-80 sm:h-80 rounded-3xl overflow-hidden shadow-2xl shadow-black/30 ring-1 ring-black/10 dark:ring-white/10">
              <Artwork
                src={currentItem.coverUrl}
                alt={currentItem.title}
                className="w-full h-full"
                rounded="rounded-3xl"
              />
            </div>

            <div className="w-full mt-7 flex items-start justify-between gap-4">
              <div className="min-w-0 flex-1">
                <h2 className="text-xl sm:text-2xl font-extrabold text-zinc-900 dark:text-zinc-100 truncate">
                  {currentItem.title}
                </h2>
                <p className="text-sm text-zinc-500 dark:text-zinc-400 mt-1 truncate">
                  {currentItem.artist}
                  {currentItem.channelName ? ` · ${currentItem.channelName}` : ''}
                </p>
              </div>
              <button
                type="button"
                onClick={() => toggleLike(currentItem)}
                aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
                className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                  liked ? 'text-amber-500' : 'text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
                }`}
              >
                <Heart className={`w-6 h-6 ${liked ? 'fill-amber-500' : ''}`} />
              </button>
            </div>

            {/* Scrubber or Live Indicator */}
            <div className="w-full mt-6">
              {isLive ? (
                <div className="flex items-center justify-between py-3 px-4 rounded-2xl bg-zinc-200/70 dark:bg-[#141820] border border-zinc-200 dark:border-zinc-800/80">
                  <div className="flex items-center gap-2.5 text-sm font-semibold text-amber-600 dark:text-amber-400">
                    <Radio className="w-4 h-4" />
                    <span>پخش زنده رادیو صالح‌بازار</span>
                  </div>
                  {isPlaying && (
                    <span className="inline-flex items-end gap-[3px] h-4" aria-hidden="true">
                      <span className="w-[3px] h-full bg-amber-500 rounded-full eq-bar" />
                      <span
                        className="w-[3px] h-full bg-amber-500 rounded-full eq-bar"
                        style={{ animationDelay: '0.2s' }}
                      />
                      <span
                        className="w-[3px] h-full bg-amber-500 rounded-full eq-bar"
                        style={{ animationDelay: '0.4s' }}
                      />
                    </span>
                  )}
                </div>
              ) : (
                <div dir="ltr">
                  <input
                    type="range"
                    min={0}
                    max={duration || 100}
                    step={0.5}
                    value={Math.min(currentTime, duration || 100)}
                    onChange={(e) => seek(Number(e.target.value))}
                    aria-label="موقعیت پخش"
                    className="studio-slider w-full h-1.5 rounded-full"
                    style={{
                      background: `linear-gradient(to right, #f59e0b ${progressPct}%, rgba(161,161,170,0.3) ${progressPct}%)`,
                    }}
                  />
                  <div className="flex items-center justify-between mt-2 text-xs font-mono-num text-zinc-500 dark:text-zinc-400">
                    <span>{formatDuration(currentTime)}</span>
                    <span>{formatDuration(duration)}</span>
                  </div>
                </div>
              )}
            </div>

            {/* Primary Transport Controls */}
            <div className="w-full mt-6 flex items-center justify-between gap-2">
              {!isLive ? (
                <button
                  type="button"
                  onClick={toggleShuffle}
                  aria-label="پخش تصادفی"
                  className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                    shuffle ? 'text-amber-500' : 'text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
                  }`}
                >
                  <Shuffle className="w-5 h-5" />
                </button>
              ) : (
                <div className="w-11" />
              )}

              {!isLive && (
                <button
                  type="button"
                  onClick={isSpoken ? () => skipBy(-15) : prevTrack}
                  aria-label={isSpoken ? '۱۵ ثانیه به عقب' : 'قبلی'}
                  className="min-h-[48px] min-w-[48px] flex items-center justify-center rounded-2xl text-zinc-800 dark:text-zinc-200 hover:bg-zinc-200/70 dark:hover:bg-zinc-800 transition-colors cursor-pointer"
                >
                  {isSpoken ? <RotateCcw className="w-6 h-6" /> : <SkipForward className="w-6 h-6" />}
                </button>
              )}

              <button
                type="button"
                onClick={togglePlay}
                aria-label={isPlaying ? 'توقف' : 'پخش'}
                className="w-16 h-16 rounded-full bg-amber-500 text-zinc-950 flex items-center justify-center hover:bg-amber-400 active:scale-95 transition-all shadow-xl shadow-amber-500/25 cursor-pointer"
              >
                {isBuffering ? (
                  <Loader2 className="w-7 h-7 animate-spin" />
                ) : isPlaying ? (
                  <Pause className="w-7 h-7 fill-zinc-950" />
                ) : (
                  <Play className="w-7 h-7 fill-zinc-950" />
                )}
              </button>

              {!isLive && (
                <button
                  type="button"
                  onClick={isSpoken ? () => skipBy(15) : nextTrack}
                  aria-label={isSpoken ? '۱۵ ثانیه به جلو' : 'بعدی'}
                  className="min-h-[48px] min-w-[48px] flex items-center justify-center rounded-2xl text-zinc-800 dark:text-zinc-200 hover:bg-zinc-200/70 dark:hover:bg-zinc-800 transition-colors cursor-pointer"
                >
                  {isSpoken ? <RotateCw className="w-6 h-6" /> : <SkipBack className="w-6 h-6" />}
                </button>
              )}

              {!isLive ? (
                <button
                  type="button"
                  onClick={cycleRepeatMode}
                  aria-label="تکرار"
                  className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                    repeatMode !== 'off'
                      ? 'text-amber-500'
                      : 'text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
                  }`}
                >
                  {repeatMode === 'one' ? (
                    <Repeat1 className="w-5 h-5" />
                  ) : (
                    <Repeat className="w-5 h-5" />
                  )}
                </button>
              ) : (
                <div className="w-11" />
              )}
            </div>

            {/* Playback Speed Control for Podcasts & Audiobooks (or any non-live audio) */}
            {!isLive && (
              <div className="w-full mt-6 pt-5 border-t border-zinc-200 dark:border-zinc-800/80 flex items-center justify-between">
                <button
                  type="button"
                  onClick={() => {
                    setShowSpeedMenu((s) => !s);
                    setShowSleepMenu(false);
                  }}
                  className="min-h-[40px] px-3 rounded-xl flex items-center gap-2 text-xs font-semibold text-zinc-600 dark:text-zinc-300 hover:bg-zinc-200/70 dark:hover:bg-zinc-800 transition-colors cursor-pointer"
                >
                  <Gauge className="w-4 h-4 text-amber-500" />
                  <span>سرعت پخش: {playbackRate}×</span>
                </button>

                {lyrics.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setActiveTab('lyrics')}
                    className="min-h-[40px] px-3 rounded-xl flex items-center gap-2 text-xs font-semibold text-amber-600 dark:text-amber-400 hover:bg-amber-500/10 transition-colors cursor-pointer"
                  >
                    <MicVocal className="w-4 h-4" />
                    <span>نمایش متن آهنگ</span>
                  </button>
                )}
              </div>
            )}

            {showSpeedMenu && !isLive && (
              <div className="w-full mt-2 grid grid-cols-5 gap-1.5">
                {SPEED_PRESETS.map((rate) => (
                  <button
                    key={rate}
                    type="button"
                    onClick={() => {
                      setPlaybackRate(rate);
                      setShowSpeedMenu(false);
                    }}
                    className={`min-h-[38px] rounded-xl text-xs font-mono-num font-semibold transition-colors cursor-pointer ${
                      playbackRate === rate
                        ? 'bg-amber-500 text-zinc-950'
                        : 'bg-zinc-200/80 dark:bg-zinc-800 text-zinc-700 dark:text-zinc-200 hover:bg-zinc-300 dark:hover:bg-zinc-700'
                    }`}
                  >
                    {rate}×
                  </button>
                ))}
              </div>
            )}
          </div>
        )}

        {activeTab === 'lyrics' && (
          <div className="w-full max-w-2xl py-4">
            <div className="flex items-center gap-3 mb-6 pb-4 border-b border-zinc-200 dark:border-zinc-800">
              <Artwork
                src={currentItem.coverUrl}
                alt={currentItem.title}
                className="w-12 h-12 shrink-0"
                rounded="rounded-xl"
              />
              <div className="min-w-0">
                <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100 truncate">
                  {currentItem.title}
                </h3>
                <p className="text-xs text-zinc-500 dark:text-zinc-400 truncate">
                  {currentItem.artist}
                </p>
              </div>
            </div>

            {lyrics.length === 0 ? (
              <div className="py-20 text-center">
                <MicVocal className="w-10 h-10 mx-auto text-zinc-400 dark:text-zinc-600 mb-3" />
                <p className="text-sm font-semibold text-zinc-700 dark:text-zinc-300">
                  متن هماهنگ‌شده برای این قطعه ثبت نشده است.
                </p>
                {currentItem.description && (
                  <p className="mt-4 max-w-lg mx-auto text-sm text-zinc-500 dark:text-zinc-400 leading-relaxed whitespace-pre-line">
                    {currentItem.description}
                  </p>
                )}
              </div>
            ) : (
              <div className="space-y-3 pb-16">
                {lyrics.map((line, idx) => {
                  const isActive = idx === activeLyricIndex;
                  const isPast = activeLyricIndex >= 0 && idx < activeLyricIndex;
                  return (
                    <button
                      key={`${line.time}-${idx}`}
                      ref={isActive ? activeLyricRef : null}
                      type="button"
                      onClick={() => {
                        if (line.time >= 0) seek(line.time);
                      }}
                      className={`block w-full text-right py-1.5 px-3 rounded-xl transition-all cursor-pointer ${
                        isActive
                          ? 'text-xl sm:text-2xl font-extrabold text-amber-500 bg-amber-500/8'
                          : isPast
                          ? 'text-base sm:text-lg font-medium text-zinc-400 dark:text-zinc-500 hover:text-zinc-700 dark:hover:text-zinc-300'
                          : 'text-base sm:text-lg font-medium text-zinc-700 dark:text-zinc-300 hover:text-zinc-950 dark:hover:text-white'
                      }`}
                    >
                      {line.text}
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {activeTab === 'queue' && (
          <div className="w-full max-w-2xl py-2">
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-base font-bold text-zinc-900 dark:text-zinc-100">
                صف پخش ({queue.length})
              </h3>
              <span className="text-xs text-zinc-500 dark:text-zinc-400">
                برای پخش هر قطعه روی آن کلیک کنید
              </span>
            </div>

            {queue.length === 0 ? (
              <p className="py-16 text-center text-sm text-zinc-500 dark:text-zinc-400">
                صف پخش خالی است.
              </p>
            ) : (
              <div className="divide-y divide-zinc-200/70 dark:divide-zinc-800/70">
                {queue.map((item, idx) => {
                  const isCurrent = idx === currentIndex;
                  return (
                    <div
                      key={`${item.uid}-${idx}`}
                      className={`flex items-center gap-3 py-2.5 px-2 rounded-xl ${
                        isCurrent ? 'bg-amber-500/10' : ''
                      }`}
                    >
                      <button
                        type="button"
                        onClick={() => playItem(item, queue)}
                        className="flex items-center gap-3 min-w-0 flex-1 text-right cursor-pointer"
                      >
                        <Artwork
                          src={item.coverUrl}
                          alt={item.title}
                          className="w-11 h-11 shrink-0"
                          rounded="rounded-lg"
                        />
                        <div className="min-w-0 flex-1">
                          <p
                            className={`text-sm font-semibold truncate ${
                              isCurrent
                                ? 'text-amber-600 dark:text-amber-400'
                                : 'text-zinc-900 dark:text-zinc-100'
                            }`}
                          >
                            {item.title}
                          </p>
                          <p className="text-xs text-zinc-500 dark:text-zinc-400 truncate">
                            {item.artist}
                          </p>
                        </div>
                      </button>

                      {item.durationSeconds ? (
                        <span className="text-xs font-mono-num text-zinc-400 shrink-0">
                          {formatDuration(item.durationSeconds)}
                        </span>
                      ) : null}

                      {!isCurrent && (
                        <button
                          type="button"
                          onClick={() => removeFromQueue(idx)}
                          aria-label="حذف از صف"
                          className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg text-zinc-400 hover:text-red-500 transition-colors cursor-pointer"
                        >
                          <Trash2 className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
};
