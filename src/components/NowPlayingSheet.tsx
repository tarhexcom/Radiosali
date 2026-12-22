import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronLeft,
  Download,
  ExternalLink,
  FolderPlus,
  Gauge,
  Heart,
  ListMusic,
  Loader2,
  Megaphone,
  MicVocal,
  Moon,
  Pause,
  Play,
  Radio,
  Repeat,
  Repeat1,
  RotateCcw,
  RotateCw,
  Share2,
  Shuffle,
  SkipBack,
  SkipForward,
  Trash2,
  User,
} from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import { reportAdClick } from '../services/radioApi';
import { formatDuration, hasTimedLyrics, parseLrcLyrics } from '../utils/lyrics';
import { buildPlayableSharePayload, shareContent } from '../utils/shareAndLinks';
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
    sleepAtEndOfTrack,
    isNowPlayingOpen,
    lyricsLoading,
    setIsNowPlayingOpen,
    openArtistProfile,
    togglePlay,
    nextTrack,
    prevTrack,
    seek,
    skipBy,
    setPlaybackRate,
    toggleShuffle,
    cycleRepeatMode,
    setSleepTimer,
    setSleepAtEndOfTrack,
    toggleLike,
    isLiked,
    playItem,
    moveQueueItem,
    clearQueue,
    removeFromQueue,
    downloadItem,
    getDownloadRecord,
    setPlaylistPickerItem,
  } = usePlayer();

  const [activeTab, setActiveTab] = useState<SheetTab>('player');
  const [showSleepMenu, setShowSleepMenu] = useState(false);
  const [showSpeedMenu, setShowSpeedMenu] = useState(false);
  const [shareCopied, setShareCopied] = useState(false);
  const activeLyricRef = useRef<HTMLButtonElement | null>(null);

  const lyrics = useMemo(() => parseLrcLyrics(currentItem?.lyrics), [currentItem?.lyrics]);
  const isTimed = useMemo(() => hasTimedLyrics(lyrics), [lyrics]);

  const activeLyricIndex = useMemo(() => {
    if (lyrics.length === 0 || !isTimed) return -1;
    let idx = -1;
    for (let i = 0; i < lyrics.length; i++) {
      if (lyrics[i].time >= 0 && currentTime >= lyrics[i].time - 0.15) {
        idx = i;
      }
    }
    return idx;
  }, [lyrics, isTimed, currentTime]);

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

  const previewLines = useMemo(() => {
    if (lyrics.length === 0) return [];
    if (!isTimed) return lyrics.slice(0, 3).map((l, idx) => ({ ...l, isCurrent: idx === 0 }));
    const focusIdx = activeLyricIndex >= 0 ? activeLyricIndex : 0;
    const start = Math.max(0, focusIdx - 1);
    const end = Math.min(lyrics.length, start + 3);
    return lyrics.slice(start, end).map((l, i) => ({
      ...l,
      isCurrent: activeLyricIndex >= 0 ? start + i === activeLyricIndex : i === 0,
    }));
  }, [lyrics, isTimed, activeLyricIndex]);

  if (!isNowPlayingOpen || !currentItem) return null;

  const isLive = currentItem.kind === 'live';
  const isAd = currentItem.kind === 'ad';
  const isSpoken = currentItem.kind === 'podcast' || currentItem.kind === 'audiobook';
  const liked = isLiked(currentItem.uid);
  const downloadRec = !isLive && !isAd ? getDownloadRecord(currentItem.uid) : undefined;
  const progressPct = !isLive && duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;

  const canClickArtist = !isAd && currentItem.kind !== 'podcast' && currentItem.kind !== 'audiobook';

  const renderClickableArtists = (className = '') => {
    if (currentItem.artists && currentItem.artists.length > 0 && canClickArtist) {
      return (
        <div className={`flex flex-wrap items-center gap-1.5 ${className}`}>
          {currentItem.artists.map((art, i) => (
            <React.Fragment key={`${art.slug}-${i}`}>
              {i > 0 && <span className="text-[#9297A3]">،</span>}
              <button
                type="button"
                onClick={() => openArtistProfile(art.name, art.slug)}
                className="inline-flex items-center gap-1 text-sm font-semibold text-[#28A88F] dark:text-[#54D5BD] hover:underline cursor-pointer"
              >
                <User className="w-3.5 h-3.5 shrink-0 opacity-80" />
                <span>{art.name}</span>
              </button>
            </React.Fragment>
          ))}
          {currentItem.channelName ? (
            <span className="text-xs text-[#9297A3]">· {currentItem.channelName}</span>
          ) : null}
        </div>
      );
    }

    if (canClickArtist && currentItem.artist) {
      return (
        <div className={`flex items-center gap-1.5 min-w-0 ${className}`}>
          <button
            type="button"
            onClick={() => openArtistProfile(currentItem.artist, currentItem.artistSlug)}
            className="inline-flex items-center gap-1 text-sm font-semibold text-[#28A88F] dark:text-[#54D5BD] hover:underline truncate cursor-pointer"
          >
            <User className="w-3.5 h-3.5 shrink-0 opacity-80" />
            <span className="truncate">{currentItem.artist}</span>
          </button>
          {currentItem.channelName ? (
            <span className="text-xs text-[#9297A3] truncate shrink-0">
              · {currentItem.channelName}
            </span>
          ) : null}
        </div>
      );
    }

    return (
      <p className={`text-sm text-[#9297A3] dark:text-zinc-400 truncate ${className}`}>
        {currentItem.artist}
        {currentItem.channelName ? ` · ${currentItem.channelName}` : ''}
      </p>
    );
  };

  return (
    <div className="fixed inset-0 z-50 bg-[#F7F8FA] dark:bg-[#0B0D11] flex flex-col overflow-hidden">
      {/* Subtle ambient glow derived from Mint & Purple palette */}
      <div
        className="pointer-events-none absolute inset-x-0 top-0 h-80 opacity-30 dark:opacity-20"
        style={{
          background:
            'radial-gradient(ellipse at 50% 0%, rgba(57, 201, 173, 0.35), rgba(129, 113, 217, 0.12) 45%, transparent 75%)',
        }}
      />

      {/* Top Bar */}
      <div className="relative z-10 flex items-center justify-between px-4 sm:px-8 h-16 shrink-0 border-b border-[#EEEEF2] dark:border-zinc-800/70 bg-white/80 dark:bg-[#0F1218]/80 backdrop-blur-md">
        <button
          type="button"
          onClick={() => setIsNowPlayingOpen(false)}
          aria-label="بستن صفحه پخش"
          className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[#22242B] dark:text-zinc-300 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
        >
          <ChevronDown className="w-6 h-6" />
        </button>

        {/* Segmented tabs for Player / Lyrics / Queue */}
        <div className="flex items-center gap-1 p-1 rounded-full bg-[#F7F8FA] dark:bg-zinc-900 border border-[#EEEEF2] dark:border-zinc-800">
          <button
            type="button"
            onClick={() => setActiveTab('player')}
            className={`px-3.5 py-1.5 rounded-full text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              activeTab === 'player'
                ? 'bg-[#39C9AD] text-white shadow-xs'
                : 'text-[#9297A3] dark:text-zinc-400 hover:text-[#22242B] dark:hover:text-zinc-100'
            }`}
          >
            در حال پخش
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('lyrics')}
            className={`px-3.5 py-1.5 rounded-full text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer flex items-center gap-1.5 ${
              activeTab === 'lyrics'
                ? 'bg-[#39C9AD] text-white shadow-xs'
                : 'text-[#9297A3] dark:text-zinc-400 hover:text-[#22242B] dark:hover:text-zinc-100'
            }`}
          >
            <MicVocal className="w-3.5 h-3.5" />
            <span>متن</span>
            {isTimed && activeTab !== 'lyrics' && (
              <span className="w-1.5 h-1.5 rounded-full bg-[#39C9AD]" aria-hidden="true" />
            )}
          </button>
          <button
            type="button"
            onClick={() => setActiveTab('queue')}
            className={`px-3.5 py-1.5 rounded-full text-xs font-bold transition-colors whitespace-nowrap shrink-0 cursor-pointer flex items-center gap-1.5 ${
              activeTab === 'queue'
                ? 'bg-[#39C9AD] text-white shadow-xs'
                : 'text-[#9297A3] dark:text-zinc-400 hover:text-[#22242B] dark:hover:text-zinc-100'
            }`}
          >
            <ListMusic className="w-3.5 h-3.5" />
            <span>صف</span>
          </button>
        </div>

        <div className="flex items-center gap-1">
          {!isAd && (
            <button
              type="button"
              onClick={async () => {
                const payload = buildPlayableSharePayload(currentItem);
                const res = await shareContent(payload);
                if (res === 'copied') {
                  setShareCopied(true);
                  window.setTimeout(() => setShareCopied(false), 1800);
                }
              }}
              aria-label="اشتراک‌گذاری"
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[#22242B] dark:text-zinc-300 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
            >
              {shareCopied ? (
                <Check className="w-5 h-5 text-[#39C9AD]" />
              ) : (
                <Share2 className="w-5 h-5" />
              )}
            </button>
          )}
          <button
            type="button"
            onClick={() => {
              setShowSleepMenu((s) => !s);
              setShowSpeedMenu(false);
            }}
            aria-label="تایمر خواب"
            className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
              sleepSecondsLeft !== null || sleepAtEndOfTrack
                ? 'text-[#8171D9] bg-[#F0EDFC] dark:bg-[#8171D9]/20'
                : 'text-[#22242B] dark:text-zinc-300 hover:bg-[#F7F8FA] dark:hover:bg-zinc-800'
            }`}
          >
            <Moon className="w-5 h-5" />
          </button>
        </div>
      </div>

      {/* Sleep Timer Popover */}
      {showSleepMenu && (
        <div className="relative z-20 mx-auto mt-3 px-4 w-full max-w-md">
          <div className="rs-card rounded-2xl p-4">
            <div className="flex items-center justify-between mb-3">
              <span className="text-xs font-extrabold text-[#22242B] dark:text-zinc-100">
                تایمر خواب خودکار
              </span>
              {sleepAtEndOfTrack ? (
                <span className="text-xs font-bold text-[#8171D9]">
                  توقف پس از پایان قطعه
                </span>
              ) : sleepSecondsLeft !== null ? (
                <span className="text-xs font-mono-num font-bold text-[#8171D9]">
                  باقیمانده: {formatDuration(sleepSecondsLeft)}
                </span>
              ) : null}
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
                  className={`min-h-[40px] rounded-xl text-xs font-bold transition-colors cursor-pointer whitespace-nowrap ${
                    preset.minutes === null && sleepSecondsLeft === null && !sleepAtEndOfTrack
                      ? 'bg-[#8171D9] text-white'
                      : 'bg-[#F7F8FA] dark:bg-zinc-800 text-[#22242B] dark:text-zinc-200 hover:bg-[#8171D9] hover:text-white'
                  }`}
                >
                  {preset.label}
                </button>
              ))}
            </div>
            {!isLive && !isAd && (
              <button
                type="button"
                onClick={() => {
                  setSleepAtEndOfTrack(!sleepAtEndOfTrack);
                  setShowSleepMenu(false);
                }}
                className={`mt-2 w-full min-h-[40px] rounded-xl text-xs font-bold transition-colors cursor-pointer ${
                  sleepAtEndOfTrack
                    ? 'bg-[#8171D9] text-white'
                    : 'bg-[#F0EDFC] dark:bg-[#8171D9]/18 text-[#8171D9] hover:bg-[#8171D9] hover:text-white'
                }`}
              >
                {sleepAtEndOfTrack
                  ? 'لغو توقف پس از پایان این قطعه'
                  : 'توقف پس از پایان این قطعه'}
              </button>
            )}
          </div>
        </div>
      )}

      {/* Main Content */}
      <div className="relative z-10 flex-1 overflow-y-auto px-5 sm:px-8 py-5 flex flex-col items-center">
        {activeTab === 'player' && (
          <div className="w-full max-w-md my-auto flex flex-col items-center">
            <div className="w-56 h-56 sm:w-72 sm:h-72 rounded-3xl overflow-hidden shadow-[0_18px_48px_rgba(34,36,43,0.14)] ring-1 ring-[#EEEEF2] dark:ring-white/10 bg-white dark:bg-[#141821]">
              <Artwork
                src={currentItem.coverUrl}
                alt={currentItem.title}
                className="w-full h-full"
                rounded="rounded-3xl"
              />
            </div>

            <div className="w-full mt-6 flex items-start justify-between gap-3">
              <div className="min-w-0 flex-1 space-y-1">
                <h2 className="text-xl sm:text-2xl font-extrabold text-[#22242B] dark:text-zinc-100 truncate">
                  {currentItem.title}
                </h2>
                {renderClickableArtists()}
              </div>

              <div className="flex items-center gap-1 shrink-0">
                {!isLive && !isAd && (
                  <>
                    <button
                      type="button"
                      onClick={() => {
                        if (
                          downloadRec?.status !== 'completed' &&
                          downloadRec?.status !== 'downloading'
                        ) {
                          downloadItem(currentItem);
                        }
                      }}
                      aria-label="ذخیره آفلاین"
                      className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                        downloadRec?.status === 'completed'
                          ? 'text-[#39C9AD] bg-[#E5F8F3] dark:bg-[#39C9AD]/15'
                          : downloadRec?.status === 'downloading'
                          ? 'text-[#39C9AD]'
                          : 'text-[#9297A3] hover:text-[#39C9AD] hover:bg-white dark:hover:bg-zinc-800'
                      }`}
                    >
                      {downloadRec?.status === 'downloading' ? (
                        <Loader2 className="w-5 h-5 animate-spin" />
                      ) : downloadRec?.status === 'completed' ? (
                        <CheckCircle2 className="w-5 h-5" />
                      ) : (
                        <Download className="w-5 h-5" />
                      )}
                    </button>

                    <button
                      type="button"
                      onClick={() => setPlaylistPickerItem(currentItem)}
                      aria-label="افزودن به پلی‌لیست"
                      className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl text-[#9297A3] hover:text-[#8171D9] hover:bg-[#F0EDFC] dark:hover:bg-zinc-800 transition-colors cursor-pointer"
                    >
                      <FolderPlus className="w-5 h-5" />
                    </button>
                  </>
                )}

                {!isAd && (
                  <button
                    type="button"
                    onClick={() => toggleLike(currentItem)}
                    aria-label={liked ? 'حذف از علاقه‌مندی‌ها' : 'افزودن به علاقه‌مندی‌ها'}
                    className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                      liked
                        ? 'text-[#8171D9] bg-[#F0EDFC] dark:bg-[#8171D9]/20'
                        : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 hover:bg-white dark:hover:bg-zinc-800'
                    }`}
                  >
                    <Heart className={`w-5 h-5 ${liked ? 'fill-[#8171D9]' : ''}`} />
                  </button>
                )}
              </div>
            </div>

            {/* Ad / Voleh companion banner & badge */}
            {isAd && (
              <div className="w-full mt-4 rounded-2xl bg-[#F0EDFC] dark:bg-[#8171D9]/15 border border-[#8171D9]/25 p-3.5 flex items-center justify-between gap-3">
                <div className="flex items-center gap-2 text-xs font-bold text-[#8171D9]">
                  <Megaphone className="w-4 h-4 shrink-0" />
                  <span>
                    {currentItem.adKind === 'voleh'
                      ? 'پخش وله معرفی رادیو تا پایان'
                      : 'پخش پیام بازرگانی'}
                  </span>
                </div>
                {currentItem.ctaUrl && (
                  <a
                    href={currentItem.ctaUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    onClick={() => reportAdClick(currentItem.telemetryToken)}
                    className="px-3 py-1.5 rounded-full bg-[#39C9AD] text-white text-xs font-bold inline-flex items-center gap-1 whitespace-nowrap shrink-0"
                  >
                    <span>{currentItem.ctaText || 'مشاهده'}</span>
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                )}
              </div>
            )}

            {/* Scrubber or Live Indicator */}
            <div className="w-full mt-5">
              {isLive ? (
                <div className="rs-card flex items-center justify-between py-3.5 px-4 rounded-2xl">
                  <div className="flex items-center gap-2.5 text-sm font-bold text-[#28A88F] dark:text-[#54D5BD]">
                    <Radio className="w-4 h-4" />
                    <span>پخش زنده radiosali</span>
                  </div>
                  {isPlaying && (
                    <span className="inline-flex items-end gap-[3px] h-4" aria-hidden="true">
                      <span className="w-[3px] h-full bg-[#39C9AD] rounded-full eq-bar" />
                      <span
                        className="w-[3px] h-full bg-[#39C9AD] rounded-full eq-bar"
                        style={{ animationDelay: '0.2s' }}
                      />
                      <span
                        className="w-[3px] h-full bg-[#39C9AD] rounded-full eq-bar"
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
                    disabled={isAd}
                    value={Math.min(currentTime, duration || 100)}
                    onChange={(e) => seek(Number(e.target.value))}
                    aria-label="موقعیت پخش"
                    className="studio-slider w-full h-1.5 rounded-full"
                    style={{
                      background: `linear-gradient(to right, #39C9AD ${progressPct}%, rgba(146,151,163,0.28) ${progressPct}%)`,
                    }}
                  />
                  <div className="flex items-center justify-between mt-2 text-xs font-mono-num text-[#9297A3] dark:text-zinc-400">
                    <span>{formatDuration(currentTime)}</span>
                    <span>{formatDuration(duration)}</span>
                  </div>
                </div>
              )}
            </div>

            {/* Primary Transport Controls (strictly LTR) */}
            <div dir="ltr" className="w-full mt-5 flex items-center justify-between gap-2">
              {!isLive && !isAd ? (
                <button
                  type="button"
                  onClick={toggleShuffle}
                  aria-label="پخش تصادفی"
                  className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                    shuffle
                      ? 'text-[#39C9AD] bg-[#E5F8F3] dark:bg-[#39C9AD]/15'
                      : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
                  }`}
                >
                  <Shuffle className="w-5 h-5" />
                </button>
              ) : (
                <div className="w-11" />
              )}

              {!isLive && !isAd && (
                <button
                  type="button"
                  onClick={isSpoken ? () => skipBy(-15) : prevTrack}
                  aria-label={isSpoken ? '۱۵ ثانیه به عقب' : 'قبلی'}
                  className="min-h-[48px] min-w-[48px] flex items-center justify-center rounded-2xl text-[#22242B] dark:text-zinc-200 hover:bg-white dark:hover:bg-zinc-800 transition-colors cursor-pointer"
                >
                  {isSpoken ? (
                    <RotateCcw className="w-6 h-6" />
                  ) : (
                    <SkipBack className="w-6 h-6" />
                  )}
                </button>
              )}

              <button
                type="button"
                onClick={togglePlay}
                aria-label={isPlaying ? 'توقف' : 'پخش'}
                className="w-16 h-16 rounded-full bg-[#39C9AD] text-white flex items-center justify-center hover:bg-[#54D5BD] active:scale-95 transition-all shadow-xl shadow-[#39C9AD]/30 cursor-pointer"
              >
                {isBuffering ? (
                  <Loader2 className="w-7 h-7 animate-spin" />
                ) : isPlaying ? (
                  <Pause className="w-7 h-7 fill-white" />
                ) : (
                  <Play className="w-7 h-7 fill-white" />
                )}
              </button>

              {!isLive && !isAd && (
                <button
                  type="button"
                  onClick={isSpoken ? () => skipBy(15) : nextTrack}
                  aria-label={isSpoken ? '۱۵ ثانیه به جلو' : 'بعدی'}
                  className="min-h-[48px] min-w-[48px] flex items-center justify-center rounded-2xl text-[#22242B] dark:text-zinc-200 hover:bg-white dark:hover:bg-zinc-800 transition-colors cursor-pointer"
                >
                  {isSpoken ? (
                    <RotateCw className="w-6 h-6" />
                  ) : (
                    <SkipForward className="w-6 h-6" />
                  )}
                </button>
              )}

              {!isLive && !isAd ? (
                <button
                  type="button"
                  onClick={cycleRepeatMode}
                  aria-label="تکرار"
                  className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition-colors cursor-pointer ${
                    repeatMode !== 'off'
                      ? 'text-[#39C9AD] bg-[#E5F8F3] dark:bg-[#39C9AD]/15'
                      : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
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

            {/* Live Synced Lyrics Preview Card directly on Player Screen */}
            {!isLive && (lyricsLoading || previewLines.length > 0) && (
              <button
                type="button"
                onClick={() => setActiveTab('lyrics')}
                className="w-full mt-5 rs-card rounded-2xl p-4 text-right hover:border-[#39C9AD]/60 transition-colors cursor-pointer space-y-2"
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="inline-flex items-center gap-1.5 text-[11px] font-bold text-[#28A88F] dark:text-[#54D5BD]">
                    <MicVocal className="w-3.5 h-3.5" />
                    <span>
                      {lyricsLoading
                        ? 'در حال بررسی متن هماهنگ...'
                        : isTimed
                        ? 'متن هماهنگ با موزیک'
                        : 'متن آهنگ'}
                    </span>
                  </span>
                  <span className="inline-flex items-center gap-0.5 text-[11px] font-bold text-[#9297A3]">
                    <span>نمای کامل</span>
                    <ChevronLeft className="w-3.5 h-3.5" />
                  </span>
                </div>

                {lyricsLoading ? (
                  <div className="flex items-center gap-2 py-2 text-xs text-[#9297A3]">
                    <Loader2 className="w-3.5 h-3.5 animate-spin text-[#39C9AD]" />
                    <span>در حال دریافت شعر از آرشیو...</span>
                  </div>
                ) : (
                  <div className="space-y-1.5">
                    {previewLines.map((line, i) => (
                      <p
                        key={`${line.time}-${i}`}
                        className={`truncate transition-all duration-200 ${
                          line.isCurrent
                            ? 'text-sm font-extrabold text-[#22242B] dark:text-white'
                            : 'text-xs font-medium text-[#9297A3] dark:text-zinc-500'
                        }`}
                      >
                        {line.text}
                      </p>
                    ))}
                  </div>
                )}
              </button>
            )}

            {/* Playback Speed Control & Lyrics shortcut */}
            {!isLive && (
              <div className="w-full mt-5 pt-4 border-t border-[#EEEEF2] dark:border-zinc-800/80 flex items-center justify-between">
                <button
                  type="button"
                  onClick={() => {
                    setShowSpeedMenu((s) => !s);
                    setShowSleepMenu(false);
                  }}
                  className="min-h-[40px] px-3.5 rounded-full bg-white dark:bg-zinc-900 border border-[#EEEEF2] dark:border-zinc-800 flex items-center gap-2 text-xs font-bold text-[#22242B] dark:text-zinc-300 hover:border-[#39C9AD] transition-colors cursor-pointer"
                >
                  <Gauge className="w-4 h-4 text-[#39C9AD]" />
                  <span>سرعت پخش: {playbackRate}×</span>
                </button>

                {lyrics.length > 0 && (
                  <button
                    type="button"
                    onClick={() => setActiveTab('lyrics')}
                    className="min-h-[40px] px-3.5 rounded-full bg-[#F0EDFC] dark:bg-[#8171D9]/15 flex items-center gap-2 text-xs font-bold text-[#8171D9] hover:opacity-90 transition-opacity cursor-pointer"
                  >
                    <MicVocal className="w-4 h-4" />
                    <span>نمایش کامل متن</span>
                  </button>
                )}
              </div>
            )}

            {showSpeedMenu && !isLive && (
              <div className="w-full mt-2.5 grid grid-cols-5 gap-1.5">
                {SPEED_PRESETS.map((rate) => (
                  <button
                    key={rate}
                    type="button"
                    onClick={() => {
                      setPlaybackRate(rate);
                      setShowSpeedMenu(false);
                    }}
                    className={`min-h-[38px] rounded-xl text-xs font-mono-num font-bold transition-colors cursor-pointer ${
                      playbackRate === rate
                        ? 'bg-[#39C9AD] text-white'
                        : 'bg-white dark:bg-zinc-800 border border-[#EEEEF2] dark:border-zinc-700 text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD]'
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
            <div className="flex items-center justify-between gap-3 mb-6 pb-4 border-b border-[#EEEEF2] dark:border-zinc-800">
              <div className="flex items-center gap-3 min-w-0">
                <Artwork
                  src={currentItem.coverUrl}
                  alt={currentItem.title}
                  className="w-12 h-12 shrink-0"
                  rounded="rounded-xl"
                />
                <div className="min-w-0">
                  <h3 className="text-base font-extrabold text-[#22242B] dark:text-zinc-100 truncate">
                    {currentItem.title}
                  </h3>
                  {renderClickableArtists('mt-0.5')}
                </div>
              </div>

              {isTimed && (
                <span className="px-3 py-1 rounded-full bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[11px] font-bold text-[#28A88F] dark:text-[#54D5BD] whitespace-nowrap shrink-0">
                  هماهنگ با پخش
                </span>
              )}
            </div>

            {lyricsLoading ? (
              <div className="py-20 flex flex-col items-center justify-center gap-3 text-sm text-[#9297A3]">
                <Loader2 className="w-7 h-7 animate-spin text-[#39C9AD]" />
                <span>در حال بارگذاری متن شعر...</span>
              </div>
            ) : lyrics.length === 0 ? (
              <div className="py-20 text-center">
                <MicVocal className="w-10 h-10 mx-auto text-[#9297A3] dark:text-zinc-600 mb-3" />
                <p className="text-sm font-bold text-[#22242B] dark:text-zinc-300">
                  متن شعر برای این قطعه ثبت نشده است.
                </p>
                {currentItem.description && (
                  <p className="mt-4 max-w-lg mx-auto text-sm text-[#9297A3] dark:text-zinc-400 leading-relaxed whitespace-pre-line">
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
                      className={`w-full text-right py-2.5 px-4 rounded-2xl transition-all flex items-center justify-between gap-3 ${
                        line.time >= 0 ? 'cursor-pointer' : 'cursor-default'
                      } ${
                        isActive
                          ? 'text-xl sm:text-2xl font-extrabold text-[#28A88F] dark:text-[#54D5BD] bg-[#E5F8F3] dark:bg-[#39C9AD]/12 shadow-xs'
                          : isPast
                          ? 'text-base sm:text-lg font-medium text-[#9297A3] dark:text-zinc-500 hover:text-[#22242B] dark:hover:text-zinc-300'
                          : 'text-base sm:text-lg font-semibold text-[#22242B] dark:text-zinc-300 hover:text-black dark:hover:text-white'
                      }`}
                    >
                      <span className="leading-relaxed">{line.text}</span>
                      {line.time >= 0 && (
                        <span className="text-[11px] font-mono-num text-[#9297A3] shrink-0">
                          {formatDuration(line.time)}
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {activeTab === 'queue' && (
          <div className="w-full max-w-2xl py-2">
            <div className="flex items-center justify-between gap-3 mb-4">
              <div>
                <h3 className="text-base font-extrabold text-[#22242B] dark:text-zinc-100">
                  صف پخش ({queue.length})
                </h3>
                <p className="text-xs text-[#9297A3] dark:text-zinc-400">
                  ترتیب قطعات را جابه‌جا کنید یا برای پخش لمس نمایید
                </p>
              </div>
              {queue.length > 1 && (
                <button
                  type="button"
                  onClick={clearQueue}
                  className="min-h-[38px] px-3.5 rounded-full bg-white dark:bg-zinc-800 border border-[#EEEEF2] dark:border-zinc-700 text-xs font-bold text-[#9297A3] hover:text-red-500 inline-flex items-center gap-1.5 shrink-0 cursor-pointer transition-colors"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                  <span>پاک‌سازی صف</span>
                </button>
              )}
            </div>

            {queue.length === 0 ? (
              <p className="py-16 text-center text-sm text-[#9297A3] dark:text-zinc-400">
                صف پخش خالی است.
              </p>
            ) : (
              <div className="rs-card rounded-2xl divide-y divide-[#EEEEF2] dark:divide-zinc-800/70 p-2">
                {queue.map((item, idx) => {
                  const isCurrent = idx === currentIndex;
                  return (
                    <div
                      key={`${item.uid}-${idx}`}
                      className={`flex items-center gap-2 py-2.5 px-2.5 rounded-xl ${
                        isCurrent ? 'bg-[#E5F8F3] dark:bg-[#39C9AD]/12' : ''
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
                          rounded="rounded-xl"
                        />
                        <div className="min-w-0 flex-1">
                          <p
                            className={`text-sm font-bold truncate ${
                              isCurrent
                                ? 'text-[#28A88F] dark:text-[#54D5BD]'
                                : 'text-[#22242B] dark:text-zinc-100'
                            }`}
                          >
                            {item.title}
                          </p>
                          <p className="text-xs text-[#9297A3] dark:text-zinc-400 truncate">
                            {item.artist}
                          </p>
                        </div>
                      </button>

                      {item.durationSeconds ? (
                        <span className="hidden sm:inline text-xs font-mono-num text-[#9297A3] shrink-0">
                          {formatDuration(item.durationSeconds)}
                        </span>
                      ) : null}

                      <div className="flex items-center gap-0.5 shrink-0">
                        {queue.length > 1 && (
                          <>
                            <button
                              type="button"
                              disabled={idx === 0}
                              onClick={() => moveQueueItem(idx, idx - 1)}
                              aria-label="انتقال به بالا"
                              className="min-h-[36px] min-w-[34px] flex items-center justify-center rounded-lg text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 disabled:opacity-30 cursor-pointer"
                            >
                              <ArrowUp className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              disabled={idx === queue.length - 1}
                              onClick={() => moveQueueItem(idx, idx + 1)}
                              aria-label="انتقال به پایین"
                              className="min-h-[36px] min-w-[34px] flex items-center justify-center rounded-lg text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 disabled:opacity-30 cursor-pointer"
                            >
                              <ArrowDown className="w-4 h-4" />
                            </button>
                          </>
                        )}
                        {!isCurrent && (
                          <button
                            type="button"
                            onClick={() => removeFromQueue(idx)}
                            aria-label="حذف از صف"
                            className="min-h-[36px] min-w-[34px] flex items-center justify-center rounded-lg text-[#9297A3] hover:text-red-500 transition-colors cursor-pointer"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        )}
                      </div>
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
