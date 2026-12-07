import React from 'react';
import {
  ChevronUp,
  Heart,
  Loader2,
  Moon,
  Pause,
  Play,
  Repeat,
  Repeat1,
  Shuffle,
  SkipBack,
  SkipForward,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import { formatDuration } from '../utils/lyrics';
import { Artwork } from './Artwork';

export const PlayerBar: React.FC = () => {
  const {
    currentItem,
    isPlaying,
    isBuffering,
    errorMessage,
    currentTime,
    duration,
    volume,
    isMuted,
    shuffle,
    repeatMode,
    sleepSecondsLeft,
    togglePlay,
    nextTrack,
    prevTrack,
    seek,
    setVolume,
    toggleMute,
    toggleShuffle,
    cycleRepeatMode,
    toggleLike,
    isLiked,
    setIsNowPlayingOpen,
    clearError,
  } = usePlayer();

  if (!currentItem) return null;

  const isLive = currentItem.kind === 'live';
  const liked = isLiked(currentItem.uid);
  const progressPct = !isLive && duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;

  return (
    <>
      {errorMessage && (
        <div className="fixed bottom-[126px] lg:bottom-[92px] left-4 right-4 lg:right-72 z-40 flex items-center justify-between gap-3 rounded-xl bg-red-600 px-4 py-2.5 text-xs font-medium text-white shadow-xl">
          <span>{errorMessage}</span>
          <button
            type="button"
            onClick={clearError}
            aria-label="بستن پیام خطا"
            className="p-1 hover:bg-white/15 rounded-lg cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Mobile Mini Player (compact 56px floating above bottom tab bar) */}
      <div className="lg:hidden fixed bottom-[58px] left-2 right-2 z-30 rounded-2xl bg-white/95 dark:bg-[#161A23]/95 backdrop-blur-xl border border-zinc-200 dark:border-zinc-800 shadow-lg overflow-hidden">
        {!isLive && (
          <div className="h-[2px] w-full bg-zinc-200 dark:bg-zinc-800" dir="ltr">
            <div
              className="h-full bg-amber-500 transition-[width] duration-200"
              style={{ width: `${progressPct}%` }}
            />
          </div>
        )}
        <div className="flex items-center gap-2.5 px-2.5 h-14">
          <button
            type="button"
            onClick={() => setIsNowPlayingOpen(true)}
            className="flex items-center gap-2.5 min-w-0 flex-1 text-right cursor-pointer"
          >
            <Artwork
              src={currentItem.coverUrl}
              alt={currentItem.title}
              className="w-10 h-10 shrink-0"
              rounded="rounded-lg"
            />
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5">
                {isLive && isPlaying && (
                  <span className="inline-flex items-end gap-[2px] h-3 shrink-0" aria-hidden="true">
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
                <p className="text-xs font-bold text-zinc-900 dark:text-zinc-100 truncate">
                  {currentItem.title}
                </p>
              </div>
              <p className="text-[11px] text-zinc-500 dark:text-zinc-400 truncate">
                {isLive ? `پخش زنده · ${currentItem.channelName || currentItem.artist}` : currentItem.artist}
              </p>
            </div>
          </button>

          <button
            type="button"
            onClick={() => toggleLike(currentItem)}
            aria-label="علاقه‌مندی"
            className={`min-h-[44px] min-w-[40px] flex items-center justify-center cursor-pointer ${
              liked ? 'text-amber-500' : 'text-zinc-400'
            }`}
          >
            <Heart className={`w-4 h-4 ${liked ? 'fill-amber-500' : ''}`} />
          </button>

          <button
            type="button"
            onClick={togglePlay}
            aria-label={isPlaying ? 'توقف' : 'پخش'}
            className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bg-amber-500 text-zinc-950 active:scale-95 transition-transform cursor-pointer"
          >
            {isBuffering ? (
              <Loader2 className="w-5 h-5 animate-spin" />
            ) : isPlaying ? (
              <Pause className="w-5 h-5 fill-zinc-950" />
            ) : (
              <Play className="w-5 h-5 fill-zinc-950" />
            )}
          </button>
        </div>
      </div>

      {/* Desktop Studio Player Bar */}
      <div className="hidden lg:flex fixed bottom-0 left-0 right-0 z-40 h-20 bg-white/95 dark:bg-[#11141B]/95 backdrop-blur-xl border-t border-zinc-200 dark:border-zinc-800/90 px-6 items-center justify-between gap-6">
        {/* Right Zone (RTL start): Track info */}
        <div className="flex items-center gap-3.5 w-[28%] min-w-0">
          <button
            type="button"
            onClick={() => setIsNowPlayingOpen(true)}
            className="relative group shrink-0 cursor-pointer"
            title="نمایش تمام‌صفحه و متن آهنگ"
          >
            <Artwork
              src={currentItem.coverUrl}
              alt={currentItem.title}
              className="w-13 h-13"
              rounded="rounded-xl"
            />
            <div className="absolute inset-0 rounded-xl bg-black/45 opacity-0 group-hover:opacity-100 transition-opacity flex items-center justify-center">
              <ChevronUp className="w-5 h-5 text-white" />
            </div>
          </button>

          <div className="min-w-0 flex-1">
            <button
              type="button"
              onClick={() => setIsNowPlayingOpen(true)}
              className="block w-full text-right text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate hover:text-amber-500 transition-colors cursor-pointer"
            >
              {currentItem.title}
            </button>
            <div className="flex items-center gap-1.5 text-xs text-zinc-500 dark:text-zinc-400 mt-0.5 truncate">
              {isLive && (
                <span className="font-semibold text-amber-600 dark:text-amber-400 shrink-0">
                  پخش زنده
                </span>
              )}
              {isLive && <span aria-hidden="true">·</span>}
              <span className="truncate">{currentItem.artist}</span>
            </div>
          </div>

          <button
            type="button"
            onClick={() => toggleLike(currentItem)}
            aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
            className={`min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
              liked
                ? 'text-amber-500'
                : 'text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
            }`}
          >
            <Heart className={`w-4 h-4 ${liked ? 'fill-amber-500' : ''}`} />
          </button>
        </div>

        {/* Center Zone: Transport controls + progress bar */}
        <div className="flex flex-col items-center gap-1.5 flex-1 max-w-xl">
          <div className="flex items-center gap-3">
            {!isLive && (
              <button
                type="button"
                onClick={toggleShuffle}
                aria-label="پخش تصادفی"
                className={`p-2 rounded-lg transition-colors cursor-pointer ${
                  shuffle
                    ? 'text-amber-500'
                    : 'text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
                }`}
              >
                <Shuffle className="w-4 h-4" />
              </button>
            )}

            {!isLive && (
              <button
                type="button"
                onClick={prevTrack}
                aria-label="قطعه قبلی"
                className="p-2 rounded-lg text-zinc-600 dark:text-zinc-300 hover:text-zinc-950 dark:hover:text-white transition-colors cursor-pointer"
              >
                <SkipForward className="w-4 h-4" />
              </button>
            )}

            <button
              type="button"
              onClick={togglePlay}
              aria-label={isPlaying ? 'توقف' : 'پخش'}
              className="w-10 h-10 rounded-full bg-amber-500 text-zinc-950 flex items-center justify-center hover:bg-amber-400 active:scale-95 transition-all shadow-md shadow-amber-500/20 cursor-pointer"
            >
              {isBuffering ? (
                <Loader2 className="w-5 h-5 animate-spin" />
              ) : isPlaying ? (
                <Pause className="w-5 h-5 fill-zinc-950" />
              ) : (
                <Play className="w-5 h-5 fill-zinc-950" />
              )}
            </button>

            {!isLive && (
              <button
                type="button"
                onClick={nextTrack}
                aria-label="قطعه بعدی"
                className="p-2 rounded-lg text-zinc-600 dark:text-zinc-300 hover:text-zinc-950 dark:hover:text-white transition-colors cursor-pointer"
              >
                <SkipBack className="w-4 h-4" />
              </button>
            )}

            {!isLive && (
              <button
                type="button"
                onClick={cycleRepeatMode}
                aria-label="تکرار"
                className={`p-2 rounded-lg transition-colors cursor-pointer ${
                  repeatMode !== 'off'
                    ? 'text-amber-500'
                    : 'text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
                }`}
              >
                {repeatMode === 'one' ? (
                  <Repeat1 className="w-4 h-4" />
                ) : (
                  <Repeat className="w-4 h-4" />
                )}
              </button>
            )}
          </div>

          {isLive ? (
            <div className="flex items-center gap-2 text-[11px] text-zinc-500 dark:text-zinc-400">
              {isPlaying && (
                <span className="inline-flex items-end gap-[2px] h-3" aria-hidden="true">
                  <span className="w-[2px] h-full bg-amber-500 rounded-full eq-bar" />
                  <span
                    className="w-[2px] h-full bg-amber-500 rounded-full eq-bar"
                    style={{ animationDelay: '0.25s' }}
                  />
                  <span
                    className="w-[2px] h-full bg-amber-500 rounded-full eq-bar"
                    style={{ animationDelay: '0.45s' }}
                  />
                </span>
              )}
              <span>
                {isPlaying
                  ? `در حال پخش زنده از ${currentItem.channelName || 'رادیو صالح‌بازار'}`
                  : 'پخش زنده متوقف شده است'}
              </span>
            </div>
          ) : (
            <div className="w-full flex items-center gap-2.5" dir="ltr">
              <span className="text-[11px] font-mono-num text-zinc-500 dark:text-zinc-400 w-10 text-right">
                {formatDuration(currentTime)}
              </span>
              <input
                type="range"
                min={0}
                max={duration || 100}
                step={0.5}
                value={Math.min(currentTime, duration || 100)}
                onChange={(e) => seek(Number(e.target.value))}
                aria-label="موقعیت پخش"
                className="studio-slider flex-1 h-1.5 rounded-full"
                style={{
                  background: `linear-gradient(to right, #f59e0b ${progressPct}%, rgba(161,161,170,0.3) ${progressPct}%)`,
                }}
              />
              <span className="text-[11px] font-mono-num text-zinc-500 dark:text-zinc-400 w-10">
                {formatDuration(duration)}
              </span>
            </div>
          )}
        </div>

        {/* Left Zone (RTL end): Sleep timer, volume, expand */}
        <div className="flex items-center justify-end gap-3 w-[28%]">
          {sleepSecondsLeft !== null && (
            <button
              type="button"
              onClick={() => setIsNowPlayingOpen(true)}
              className="flex items-center gap-1 text-xs font-mono-num text-amber-600 dark:text-amber-400 hover:underline cursor-pointer whitespace-nowrap shrink-0"
              title="تایمر خواب فعال"
            >
              <Moon className="w-3.5 h-3.5" />
              <span>{formatDuration(sleepSecondsLeft)}</span>
            </button>
          )}

          <div className="flex items-center gap-2" dir="ltr">
            <button
              type="button"
              onClick={toggleMute}
              aria-label={isMuted ? 'وصل صدا' : 'قطع صدا'}
              className="p-2 rounded-lg text-zinc-500 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100 cursor-pointer"
            >
              {isMuted || volume === 0 ? (
                <VolumeX className="w-4 h-4" />
              ) : (
                <Volume2 className="w-4 h-4" />
              )}
            </button>
            <input
              type="range"
              min={0}
              max={1}
              step={0.02}
              value={isMuted ? 0 : volume}
              onChange={(e) => setVolume(Number(e.target.value))}
              aria-label="تنظیم صدا"
              className="studio-slider w-24 h-1.5 rounded-full"
              style={{
                background: `linear-gradient(to right, #f59e0b ${(isMuted ? 0 : volume) * 100}%, rgba(161,161,170,0.3) ${(isMuted ? 0 : volume) * 100}%)`,
              }}
            />
          </div>

          <button
            type="button"
            onClick={() => setIsNowPlayingOpen(true)}
            className="px-3 py-1.5 rounded-lg text-xs font-medium text-zinc-600 dark:text-zinc-300 hover:bg-zinc-100 dark:hover:bg-zinc-800 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            {currentItem.lyrics ? 'متن و صف' : 'صف پخش'}
          </button>
        </div>
      </div>
    </>
  );
};
