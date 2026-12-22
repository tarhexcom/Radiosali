import React from 'react';
import {
  ChevronUp,
  ExternalLink,
  Heart,
  Loader2,
  Megaphone,
  Moon,
  Pause,
  Play,
  RefreshCw,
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
import { reportAdClick } from '../services/radioApi';
import { formatDuration } from '../utils/lyrics';
import { Artwork } from './Artwork';

export const PlayerBar: React.FC = () => {
  const {
    currentItem,
    isPlaying,
    isBuffering,
    isReconnecting,
    errorMessage,
    streamNotice,
    currentTime,
    duration,
    volume,
    isMuted,
    shuffle,
    repeatMode,
    sleepSecondsLeft,
    sleepAtEndOfTrack,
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
    openArtistProfile,
    clearError,
    clearStreamNotice,
    retryCurrent,
  } = usePlayer();

  if (!currentItem) return null;

  const isLive = currentItem.kind === 'live';
  const isAd = currentItem.kind === 'ad';
  const liked = isLiked(currentItem.uid);
  const progressPct = !isLive && duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;

  return (
    <>
      {streamNotice && !errorMessage && (
        <div className="fixed bottom-[calc(142px+env(safe-area-inset-bottom))] lg:bottom-[92px] start-4 end-4 lg:start-72 lg:end-4 z-40 flex items-center justify-between gap-3 rounded-2xl bg-[#22242B]/95 dark:bg-zinc-900/95 border border-[#39C9AD]/40 px-4 py-2.5 text-xs font-medium text-white shadow-xl backdrop-blur-md">
          <span className="flex items-center gap-2 min-w-0">
            {isReconnecting && <Loader2 className="w-3.5 h-3.5 animate-spin text-[#39C9AD] shrink-0" />}
            <span dir="auto" className="truncate">{streamNotice}</span>
          </span>
          <button
            type="button"
            onClick={clearStreamNotice}
            aria-label="بستن اعلان"
            className="p-1 hover:bg-white/15 rounded-lg cursor-pointer shrink-0"
          >
            <X className="w-3.5 h-3.5" />
          </button>
        </div>
      )}

      {errorMessage && (
        <div className="fixed bottom-[calc(142px+env(safe-area-inset-bottom))] lg:bottom-[92px] start-4 end-4 lg:start-72 lg:end-4 z-40 flex items-center justify-between gap-3 rounded-2xl bg-red-600 px-4 py-2.5 text-xs font-medium text-white shadow-xl">
          <span dir="auto" className="min-w-0 truncate">{errorMessage}</span>
          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={retryCurrent}
              className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/20 hover:bg-white/30 text-[11px] font-bold transition-colors whitespace-nowrap cursor-pointer"
            >
              <RefreshCw className="w-3 h-3" />
              <span>تلاش مجدد</span>
            </button>
            <button
              type="button"
              onClick={clearError}
              aria-label="بستن پیام خطا"
              className="p-1 hover:bg-white/15 rounded-lg cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>
      )}

      {/* Mobile Floating Mini Player (strictly LTR, positioned cleanly above floating bottom navigation) */}
      <div
        dir="ltr"
        className="lg:hidden fixed bottom-[calc(72px+env(safe-area-inset-bottom))] left-3 right-3 z-30 rounded-2xl bg-white/95 dark:bg-[#161A23]/95 backdrop-blur-xl border border-[#EEEEF2] dark:border-zinc-800 shadow-[0_8px_28px_rgba(34,36,43,0.10)] overflow-hidden"
      >
        {!isLive && (
          <div className="h-[2.5px] w-full bg-[#EEEEF2] dark:bg-zinc-800" dir="ltr">
            <div
              className="h-full bg-[#39C9AD] transition-[width] duration-200"
              style={{ width: `${progressPct}%` }}
            />
          </div>
        )}
        <div className="flex items-center gap-2.5 px-3 h-14">
          <button
            type="button"
            onClick={() => setIsNowPlayingOpen(true)}
            className="flex items-center gap-2.5 min-w-0 flex-1 text-left cursor-pointer"
          >
            <Artwork
              src={currentItem.coverUrl}
              alt={currentItem.title}
              className="w-10 h-10 shrink-0"
              rounded="rounded-xl"
            />
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5">
                {isLive && isPlaying && (
                  <span className="inline-flex items-end gap-[2px] h-3 shrink-0" aria-hidden="true">
                    <span className="w-[2px] h-full bg-[#39C9AD] rounded-full eq-bar" />
                    <span
                      className="w-[2px] h-full bg-[#39C9AD] rounded-full eq-bar"
                      style={{ animationDelay: '0.2s' }}
                    />
                    <span
                      className="w-[2px] h-full bg-[#39C9AD] rounded-full eq-bar"
                      style={{ animationDelay: '0.4s' }}
                    />
                  </span>
                )}
                <p className="text-xs font-extrabold text-[#22242B] dark:text-zinc-100 truncate">
                  {currentItem.title}
                </p>
              </div>
              <p className="text-[11px] text-[#9297A3] dark:text-zinc-400 truncate">
                {isAd
                  ? currentItem.adKind === 'voleh'
                    ? 'وله معرفی رادیو سالی'
                    : 'پیام بازرگانی'
                  : isLive
                  ? `پخش زنده · ${currentItem.channelName || currentItem.artist}`
                  : currentItem.artist}
              </p>
            </div>
          </button>

          {!isAd && (
            <button
              type="button"
              onClick={() => toggleLike(currentItem)}
              aria-label="علاقه‌مندی"
              className={`min-h-[40px] min-w-[36px] flex items-center justify-center cursor-pointer ${
                liked ? 'text-[#39C9AD]' : 'text-[#9297A3]'
              }`}
            >
              <Heart className={`w-4 h-4 ${liked ? 'fill-[#39C9AD]' : ''}`} />
            </button>
          )}

          <button
            type="button"
            onClick={togglePlay}
            aria-label={isPlaying ? 'توقف' : 'پخش'}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-full bg-[#39C9AD] text-white active:scale-95 transition-transform cursor-pointer shadow-sm shadow-[#39C9AD]/30"
          >
            {isBuffering ? (
              <Loader2 className="w-4 h-4 animate-spin" />
            ) : isPlaying ? (
              <Pause className="w-4 h-4 fill-white" />
            ) : (
              <Play className="w-4 h-4 fill-white" />
            )}
          </button>

          {!isLive && !isAd && (
            <button
              type="button"
              onClick={nextTrack}
              aria-label="قطعه بعدی"
              className="min-h-[40px] min-w-[36px] flex items-center justify-center text-[#22242B] dark:text-zinc-200 cursor-pointer"
            >
              <SkipForward className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>

      {/* Desktop Studio Player Bar (strictly LTR) */}
      <div
        dir="ltr"
        className="hidden lg:flex fixed bottom-0 left-0 right-0 z-40 h-20 bg-white/95 dark:bg-[#11141B]/95 backdrop-blur-xl border-t border-[#EEEEF2] dark:border-zinc-800/90 px-6 items-center justify-between gap-6 shadow-[0_-4px_24px_rgba(34,36,43,0.04)]"
      >
        {/* Left Zone (LTR start): Track info */}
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
              className="block w-full text-left text-sm font-extrabold text-[#22242B] dark:text-zinc-100 truncate hover:text-[#39C9AD] transition-colors cursor-pointer"
            >
              {currentItem.title}
            </button>
            <div className="flex items-center gap-1.5 text-xs text-[#9297A3] dark:text-zinc-400 mt-0.5 truncate">
              {isAd && (
                <span className="inline-flex items-center gap-1 font-bold text-[#8171D9] shrink-0">
                  <Megaphone className="w-3 h-3" />
                  <span>{currentItem.adKind === 'voleh' ? 'وله رادیو' : 'تبلیغات'}</span>
                </span>
              )}
              {isLive && (
                <span className="font-bold text-[#39C9AD] shrink-0">پخش زنده</span>
              )}
              {(isLive || isAd) && <span aria-hidden="true">·</span>}
              {!isAd && currentItem.kind !== 'podcast' && currentItem.kind !== 'audiobook' ? (
                <button
                  type="button"
                  onClick={() => openArtistProfile(currentItem.artist, currentItem.artistSlug)}
                  className="truncate hover:text-[#39C9AD] hover:underline transition-colors cursor-pointer"
                >
                  {currentItem.artist}
                </button>
              ) : (
                <span className="truncate">{currentItem.subtitle || currentItem.artist}</span>
              )}
            </div>
          </div>

          {!isAd ? (
            <button
              type="button"
              onClick={() => toggleLike(currentItem)}
              aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
              className={`min-h-[40px] min-w-[40px] flex items-center justify-center rounded-full transition-colors cursor-pointer ${
                liked
                  ? 'text-[#39C9AD]'
                  : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
              }`}
            >
              <Heart className={`w-4 h-4 ${liked ? 'fill-[#39C9AD]' : ''}`} />
            </button>
          ) : currentItem.ctaUrl ? (
            <a
              href={currentItem.ctaUrl}
              target="_blank"
              rel="noopener noreferrer"
              onClick={() => reportAdClick(currentItem.telemetryToken)}
              className="px-3 py-1.5 rounded-full bg-[#F0EDFC] dark:bg-[#8171D9]/20 text-[#8171D9] text-[11px] font-bold inline-flex items-center gap-1 whitespace-nowrap shrink-0"
            >
              <span>{currentItem.ctaText || 'مشاهده'}</span>
              <ExternalLink className="w-3 h-3" />
            </a>
          ) : null}
        </div>

        {/* Center Zone: Transport controls + progress bar */}
        <div className="flex flex-col items-center gap-1.5 flex-1 max-w-xl">
          <div className="flex items-center gap-3">
            {!isLive && !isAd && (
              <button
                type="button"
                onClick={toggleShuffle}
                aria-label="پخش تصادفی"
                className={`p-2 rounded-full transition-colors cursor-pointer ${
                  shuffle
                    ? 'text-[#39C9AD] bg-[#E5F8F3] dark:bg-[#39C9AD]/15'
                    : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
                }`}
              >
                <Shuffle className="w-4 h-4" />
              </button>
            )}

            {!isLive && !isAd && (
              <button
                type="button"
                onClick={prevTrack}
                aria-label="قطعه قبلی"
                className="p-2 rounded-full text-[#22242B] dark:text-zinc-300 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
              >
                <SkipBack className="w-4 h-4" />
              </button>
            )}

            <button
              type="button"
              onClick={togglePlay}
              aria-label={isPlaying ? 'توقف' : 'پخش'}
              className="w-10 h-10 rounded-full bg-[#39C9AD] text-white flex items-center justify-center hover:bg-[#54D5BD] active:scale-95 transition-all shadow-md shadow-[#39C9AD]/25 cursor-pointer"
            >
              {isBuffering ? (
                <Loader2 className="w-5 h-5 animate-spin" />
              ) : isPlaying ? (
                <Pause className="w-5 h-5 fill-white" />
              ) : (
                <Play className="w-5 h-5 fill-white" />
              )}
            </button>

            {!isLive && !isAd && (
              <button
                type="button"
                onClick={nextTrack}
                aria-label="قطعه بعدی"
                className="p-2 rounded-full text-[#22242B] dark:text-zinc-300 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
              >
                <SkipForward className="w-4 h-4" />
              </button>
            )}

            {!isLive && !isAd && (
              <button
                type="button"
                onClick={cycleRepeatMode}
                aria-label="تکرار"
                className={`p-2 rounded-full transition-colors cursor-pointer ${
                  repeatMode !== 'off'
                    ? 'text-[#39C9AD] bg-[#E5F8F3] dark:bg-[#39C9AD]/15'
                    : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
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
            <div className="flex items-center gap-2 text-[11px] text-[#9297A3] dark:text-zinc-400">
              {isPlaying && (
                <span className="inline-flex items-end gap-[2px] h-3" aria-hidden="true">
                  <span className="w-[2px] h-full bg-[#39C9AD] rounded-full eq-bar" />
                  <span
                    className="w-[2px] h-full bg-[#39C9AD] rounded-full eq-bar"
                    style={{ animationDelay: '0.25s' }}
                  />
                  <span
                    className="w-[2px] h-full bg-[#39C9AD] rounded-full eq-bar"
                    style={{ animationDelay: '0.45s' }}
                  />
                </span>
              )}
              <span dir="auto">
                {isPlaying
                  ? `در حال پخش زنده از ${currentItem.channelName || 'radiosali'}`
                  : 'پخش زنده متوقف شده است'}
              </span>
            </div>
          ) : (
            <div className="w-full flex items-center gap-2.5" dir="ltr">
              <span className="text-[11px] font-mono-num text-[#9297A3] w-10 text-right">
                {formatDuration(currentTime)}
              </span>
              <input
                type="range"
                min={0}
                max={duration || 100}
                step={0.5}
                disabled={isAd}
                value={Math.min(currentTime, duration || 100)}
                onChange={(e) => seek(Number(e.target.value))}
                aria-label="موقعیت پخش"
                className="studio-slider flex-1 h-1.5 rounded-full"
                style={{
                  background: `linear-gradient(to right, #39C9AD ${progressPct}%, rgba(146,151,163,0.28) ${progressPct}%)`,
                }}
              />
              <span className="text-[11px] font-mono-num text-[#9297A3] w-10">
                {formatDuration(duration)}
              </span>
            </div>
          )}
        </div>

        {/* Left Zone (RTL end): Sleep timer, volume, expand */}
        <div className="flex items-center justify-end gap-3 w-[28%]">
          {(sleepSecondsLeft !== null || sleepAtEndOfTrack) && (
            <button
              type="button"
              onClick={() => setIsNowPlayingOpen(true)}
              className="flex items-center gap-1 text-xs font-mono-num text-[#8171D9] hover:underline cursor-pointer whitespace-nowrap shrink-0"
              title="تایمر خواب فعال"
            >
              <Moon className="w-3.5 h-3.5" />
              <span dir="auto">
                {sleepAtEndOfTrack ? 'پایان قطعه' : formatDuration(sleepSecondsLeft || 0)}
              </span>
            </button>
          )}

          <div className="flex items-center gap-2" dir="ltr">
            <button
              type="button"
              onClick={toggleMute}
              aria-label={isMuted ? 'وصل صدا' : 'قطع صدا'}
              className="p-2 rounded-full text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 cursor-pointer"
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
                background: `linear-gradient(to right, #39C9AD ${(isMuted ? 0 : volume) * 100}%, rgba(146,151,163,0.28) ${(isMuted ? 0 : volume) * 100}%)`,
              }}
            />
          </div>

          <button
            type="button"
            onClick={() => setIsNowPlayingOpen(true)}
            className="px-3.5 py-1.5 rounded-full text-xs font-bold text-[#22242B] dark:text-zinc-200 bg-[#F7F8FA] dark:bg-zinc-800 hover:bg-[#E5F8F3] hover:text-[#28A88F] transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            {currentItem.lyrics ? 'متن و صف' : 'صف پخش'}
          </button>
        </div>
      </div>
    </>
  );
};
