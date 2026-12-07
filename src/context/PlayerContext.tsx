import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { FALLBACK_ARTWORK, fetchChannelNow } from '../services/radioApi';
import type { PlayableItem, RadioChannel } from '../types/radio';

export type RepeatMode = 'off' | 'all' | 'one';

interface PlayerContextValue {
  currentItem: PlayableItem | null;
  queue: PlayableItem[];
  currentIndex: number;
  isPlaying: boolean;
  isBuffering: boolean;
  errorMessage: string | null;
  currentTime: number;
  duration: number;
  volume: number;
  isMuted: boolean;
  playbackRate: number;
  shuffle: boolean;
  repeatMode: RepeatMode;
  sleepSecondsLeft: number | null;
  likedItems: PlayableItem[];
  recentItems: PlayableItem[];
  isNowPlayingOpen: boolean;
  setIsNowPlayingOpen: (open: boolean) => void;
  playItem: (item: PlayableItem, newQueue?: PlayableItem[]) => void;
  playLiveChannel: (channel: RadioChannel) => Promise<void>;
  togglePlay: () => void;
  nextTrack: () => void;
  prevTrack: () => void;
  seek: (seconds: number) => void;
  skipBy: (deltaSeconds: number) => void;
  setVolume: (v: number) => void;
  toggleMute: () => void;
  setPlaybackRate: (rate: number) => void;
  toggleShuffle: () => void;
  cycleRepeatMode: () => void;
  addToQueue: (item: PlayableItem) => void;
  removeFromQueue: (index: number) => void;
  setSleepTimer: (minutes: number | null) => void;
  toggleLike: (item: PlayableItem) => void;
  isLiked: (uid: string) => boolean;
  clearRecent: () => void;
  clearError: () => void;
}

const PlayerContext = createContext<PlayerContextValue | null>(null);

const STORAGE_LIKED = 'radiosali_liked_v1';
const STORAGE_RECENT = 'radiosali_recent_v1';
const STORAGE_VOLUME = 'radiosali_volume_v1';

function readStoredList(key: string): PlayableItem[] {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function getCandidateUrls(item: PlayableItem): string[] {
  const candidates: string[] = [];
  if (item.url) candidates.push(item.url);
  if (item.directUrl && !candidates.includes(item.directUrl)) {
    candidates.push(item.directUrl);
  }
  if (item.mirrors) {
    for (const m of item.mirrors) {
      if (m && !candidates.includes(m)) candidates.push(m);
    }
  }
  return candidates;
}

export const PlayerProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const candidatesRef = useRef<string[]>([]);
  const candidateIdxRef = useRef<number>(0);
  const playTokenRef = useRef<number>(0);

  const [queue, setQueue] = useState<PlayableItem[]>([]);
  const [currentIndex, setCurrentIndex] = useState<number>(-1);
  const [currentItem, setCurrentItem] = useState<PlayableItem | null>(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [isBuffering, setIsBuffering] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(0);

  const [volume, setVolumeState] = useState<number>(() => {
    try {
      const v = Number(localStorage.getItem(STORAGE_VOLUME));
      return Number.isFinite(v) && v >= 0 && v <= 1 ? v : 0.85;
    } catch {
      return 0.85;
    }
  });
  const [isMuted, setIsMuted] = useState(false);
  const [playbackRate, setPlaybackRateState] = useState(1);
  const [shuffle, setShuffle] = useState(false);
  const [repeatMode, setRepeatMode] = useState<RepeatMode>('off');
  const [sleepSecondsLeft, setSleepSecondsLeft] = useState<number | null>(null);
  const [isNowPlayingOpen, setIsNowPlayingOpen] = useState(false);

  const [likedItems, setLikedItems] = useState<PlayableItem[]>(() => readStoredList(STORAGE_LIKED));
  const [recentItems, setRecentItems] = useState<PlayableItem[]>(() => readStoredList(STORAGE_RECENT));

  const queueRef = useRef(queue);
  queueRef.current = queue;
  const currentIndexRef = useRef(currentIndex);
  currentIndexRef.current = currentIndex;
  const shuffleRef = useRef(shuffle);
  shuffleRef.current = shuffle;
  const repeatRef = useRef(repeatMode);
  repeatRef.current = repeatMode;
  const currentItemRef = useRef(currentItem);
  currentItemRef.current = currentItem;

  // Ensure singleton audio element
  if (!audioRef.current && typeof Audio !== 'undefined') {
    const a = new Audio();
    a.preload = 'auto';
    audioRef.current = a;
  }

  const recordRecent = useCallback((item: PlayableItem) => {
    setRecentItems((prev) => {
      const next = [item, ...prev.filter((x) => x.uid !== item.uid)].slice(0, 30);
      try {
        localStorage.setItem(STORAGE_RECENT, JSON.stringify(next));
      } catch {
        // Ignore storage quota errors
      }
      return next;
    });
  }, []);

  const startPlayback = useCallback(
    (item: PlayableItem) => {
      const audio = audioRef.current;
      if (!audio) return;

      const token = ++playTokenRef.current;
      const urls = getCandidateUrls(item);
      candidatesRef.current = urls;
      candidateIdxRef.current = 0;

      setCurrentItem(item);
      setErrorMessage(null);
      setCurrentTime(0);
      setDuration(item.kind === 'live' ? 0 : item.durationSeconds ?? 0);
      setIsBuffering(true);
      recordRecent(item);

      if (urls.length === 0) {
        setIsBuffering(false);
        setIsPlaying(false);
        setErrorMessage('لینک پخش صوتی برای این مورد یافت نشد.');
        return;
      }

      audio.pause();
      audio.src = urls[0];
      audio.playbackRate = item.kind === 'live' ? 1 : playbackRate;
      audio.volume = isMuted ? 0 : volume;
      audio.load();

      audio
        .play()
        .then(() => {
          if (playTokenRef.current !== token) return;
          setIsPlaying(true);
          setIsBuffering(false);
        })
        .catch((err) => {
          if (playTokenRef.current !== token) return;
          if (err?.name === 'AbortError') return;
          if (err?.name === 'NotAllowedError') {
            setIsBuffering(false);
            setIsPlaying(false);
            setErrorMessage('برای شروع پخش، دوباره دکمه پخش را لمس کنید.');
          }
        });
    },
    [isMuted, playbackRate, recordRecent, volume]
  );

  const playItem = useCallback(
    (item: PlayableItem, newQueue?: PlayableItem[]) => {
      if (newQueue && newQueue.length > 0) {
        const idx = newQueue.findIndex((q) => q.uid === item.uid);
        if (idx >= 0) {
          setQueue(newQueue);
          setCurrentIndex(idx);
        } else {
          setQueue([item, ...newQueue]);
          setCurrentIndex(0);
        }
      } else {
        const existingIdx = queueRef.current.findIndex((q) => q.uid === item.uid);
        if (existingIdx >= 0) {
          setCurrentIndex(existingIdx);
        } else {
          setQueue([item]);
          setCurrentIndex(0);
        }
      }
      startPlayback(item);
    },
    [startPlayback]
  );

  const playLiveChannel = useCallback(
    async (channel: RadioChannel) => {
      setIsBuffering(true);
      setErrorMessage(null);
      try {
        const { playable } = await fetchChannelNow(channel.slug);
        const enriched: PlayableItem = {
          ...playable,
          coverUrl: playable.coverUrl || channel.banner_url || null,
          channelName: channel.name || playable.channelName,
          style: channel.style || playable.style,
          description: channel.description || playable.description,
        };
        setQueue([enriched]);
        setCurrentIndex(0);
        startPlayback(enriched);
      } catch (err) {
        setIsBuffering(false);
        setIsPlaying(false);
        setErrorMessage(
          err instanceof Error ? err.message : 'امکان اتصال به کانال زنده وجود ندارد.'
        );
      }
    },
    [startPlayback]
  );

  const nextTrack = useCallback(() => {
    const q = queueRef.current;
    const idx = currentIndexRef.current;
    if (q.length <= 1) {
      if (repeatRef.current === 'one' && currentItemRef.current) {
        startPlayback(currentItemRef.current);
      }
      return;
    }

    let nextIdx = idx + 1;
    if (shuffleRef.current) {
      const candidates = q.map((_, i) => i).filter((i) => i !== idx);
      nextIdx = candidates[Math.floor(Math.random() * candidates.length)] ?? 0;
    } else if (nextIdx >= q.length) {
      if (repeatRef.current === 'all') {
        nextIdx = 0;
      } else {
        setIsPlaying(false);
        return;
      }
    }

    setCurrentIndex(nextIdx);
    startPlayback(q[nextIdx]);
  }, [startPlayback]);

  const prevTrack = useCallback(() => {
    const audio = audioRef.current;
    const item = currentItemRef.current;
    if (audio && item && item.kind !== 'live' && audio.currentTime > 4) {
      audio.currentTime = 0;
      setCurrentTime(0);
      return;
    }
    const q = queueRef.current;
    const idx = currentIndexRef.current;
    if (q.length <= 1) return;
    const prevIdx = idx - 1 < 0 ? q.length - 1 : idx - 1;
    setCurrentIndex(prevIdx);
    startPlayback(q[prevIdx]);
  }, [startPlayback]);

  const togglePlay = useCallback(() => {
    const audio = audioRef.current;
    const item = currentItemRef.current;
    if (!audio || !item) return;

    if (!audio.paused) {
      audio.pause();
      setIsPlaying(false);
      return;
    }

    setErrorMessage(null);
    // For live streams, reload to jump back to live edge
    if (item.kind === 'live' && item.channelSlug) {
      startPlayback(item);
      return;
    }

    setIsBuffering(true);
    audio
      .play()
      .then(() => {
        setIsPlaying(true);
        setIsBuffering(false);
      })
      .catch(() => {
        setIsBuffering(false);
        setIsPlaying(false);
        setErrorMessage('خطا در ادامه پخش. لطفا دوباره تلاش کنید.');
      });
  }, [startPlayback]);

  const seek = useCallback((seconds: number) => {
    const audio = audioRef.current;
    if (!audio || currentItemRef.current?.kind === 'live') return;
    const clamped = Math.max(0, Math.min(seconds, audio.duration || seconds));
    audio.currentTime = clamped;
    setCurrentTime(clamped);
  }, []);

  const skipBy = useCallback(
    (deltaSeconds: number) => {
      const audio = audioRef.current;
      if (!audio || currentItemRef.current?.kind === 'live') return;
      seek((audio.currentTime || 0) + deltaSeconds);
    },
    [seek]
  );

  const setVolume = useCallback((v: number) => {
    const clamped = Math.max(0, Math.min(1, v));
    setVolumeState(clamped);
    setIsMuted(clamped === 0);
    if (audioRef.current) {
      audioRef.current.volume = clamped;
    }
    try {
      localStorage.setItem(STORAGE_VOLUME, String(clamped));
    } catch {
      // ignore
    }
  }, []);

  const toggleMute = useCallback(() => {
    setIsMuted((prev) => {
      const next = !prev;
      if (audioRef.current) {
        audioRef.current.volume = next ? 0 : volume;
      }
      return next;
    });
  }, [volume]);

  const setPlaybackRate = useCallback((rate: number) => {
    setPlaybackRateState(rate);
    if (audioRef.current && currentItemRef.current?.kind !== 'live') {
      audioRef.current.playbackRate = rate;
    }
  }, []);

  const toggleShuffle = useCallback(() => setShuffle((s) => !s), []);

  const cycleRepeatMode = useCallback(() => {
    setRepeatMode((prev) => (prev === 'off' ? 'all' : prev === 'all' ? 'one' : 'off'));
  }, []);

  const addToQueue = useCallback((item: PlayableItem) => {
    setQueue((prev) => {
      if (prev.some((q) => q.uid === item.uid)) return prev;
      return [...prev, item];
    });
  }, []);

  const removeFromQueue = useCallback((index: number) => {
    setQueue((prev) => {
      if (index < 0 || index >= prev.length || index === currentIndexRef.current) return prev;
      const next = prev.filter((_, i) => i !== index);
      if (index < currentIndexRef.current) {
        setCurrentIndex((ci) => Math.max(0, ci - 1));
      }
      return next;
    });
  }, []);

  const setSleepTimer = useCallback((minutes: number | null) => {
    if (minutes === null) {
      setSleepSecondsLeft(null);
    } else {
      setSleepSecondsLeft(minutes * 60);
    }
  }, []);

  const toggleLike = useCallback((item: PlayableItem) => {
    setLikedItems((prev) => {
      const exists = prev.some((x) => x.uid === item.uid);
      const next = exists ? prev.filter((x) => x.uid !== item.uid) : [item, ...prev];
      try {
        localStorage.setItem(STORAGE_LIKED, JSON.stringify(next));
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  const isLiked = useCallback(
    (uid: string) => likedItems.some((item) => item.uid === uid),
    [likedItems]
  );

  const clearRecent = useCallback(() => {
    setRecentItems([]);
    try {
      localStorage.removeItem(STORAGE_RECENT);
    } catch {
      // ignore
    }
  }, []);

  const clearError = useCallback(() => setErrorMessage(null), []);

  // Wire HTMLAudioElement event listeners
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;

    const onTimeUpdate = () => {
      setCurrentTime(audio.currentTime || 0);
      if (Number.isFinite(audio.duration) && audio.duration > 0) {
        setDuration(audio.duration);
      }
    };

    const onLoadedMetadata = () => {
      if (Number.isFinite(audio.duration) && audio.duration > 0) {
        setDuration(audio.duration);
      }
    };

    const onPlaying = () => {
      setIsPlaying(true);
      setIsBuffering(false);
      setErrorMessage(null);
    };

    const onPause = () => {
      setIsPlaying(false);
    };

    const onWaiting = () => {
      setIsBuffering(true);
    };

    const onCanPlay = () => {
      setIsBuffering(false);
    };

    const onEnded = () => {
      const item = currentItemRef.current;
      if (item?.kind === 'live') {
        startPlayback(item);
        return;
      }
      if (repeatRef.current === 'one' && item) {
        audio.currentTime = 0;
        audio.play().catch(() => {});
        return;
      }
      nextTrack();
    };

    const onError = () => {
      const nextIdx = candidateIdxRef.current + 1;
      if (nextIdx < candidatesRef.current.length) {
        candidateIdxRef.current = nextIdx;
        audio.src = candidatesRef.current[nextIdx];
        audio.load();
        audio.play().catch(() => {});
      } else {
        setIsBuffering(false);
        setIsPlaying(false);
        setErrorMessage('امکان پخش این استریم در حال حاضر وجود ندارد.');
      }
    };

    audio.addEventListener('timeupdate', onTimeUpdate);
    audio.addEventListener('loadedmetadata', onLoadedMetadata);
    audio.addEventListener('playing', onPlaying);
    audio.addEventListener('pause', onPause);
    audio.addEventListener('waiting', onWaiting);
    audio.addEventListener('canplay', onCanPlay);
    audio.addEventListener('ended', onEnded);
    audio.addEventListener('error', onError);

    return () => {
      audio.removeEventListener('timeupdate', onTimeUpdate);
      audio.removeEventListener('loadedmetadata', onLoadedMetadata);
      audio.removeEventListener('playing', onPlaying);
      audio.removeEventListener('pause', onPause);
      audio.removeEventListener('waiting', onWaiting);
      audio.removeEventListener('canplay', onCanPlay);
      audio.removeEventListener('ended', onEnded);
      audio.removeEventListener('error', onError);
    };
  }, [nextTrack, startPlayback]);

  // Live channel Now-Playing metadata polling (every 25s)
  useEffect(() => {
    if (!currentItem || currentItem.kind !== 'live' || !currentItem.channelSlug || !isPlaying) {
      return;
    }

    const slug = currentItem.channelSlug;
    const timer = window.setInterval(async () => {
      try {
        const { playable } = await fetchChannelNow(slug);
        setCurrentItem((prev) => {
          if (!prev || prev.channelSlug !== slug) return prev;
          return {
            ...prev,
            title: playable.title || prev.title,
            artist: playable.artist || prev.artist,
            coverUrl: playable.coverUrl || prev.coverUrl,
          };
        });
      } catch {
        // Keep current metadata silently on transient network blip
      }
    }, 25_000);

    return () => window.clearInterval(timer);
  }, [currentItem?.uid, currentItem?.channelSlug, currentItem?.kind, isPlaying]);

  // Sleep timer countdown
  useEffect(() => {
    if (sleepSecondsLeft === null) return;
    if (sleepSecondsLeft <= 0) {
      if (audioRef.current) {
        audioRef.current.pause();
      }
      setIsPlaying(false);
      setSleepSecondsLeft(null);
      return;
    }
    const id = window.setInterval(() => {
      setSleepSecondsLeft((prev) => (prev === null ? null : Math.max(0, prev - 1)));
    }, 1000);
    return () => window.clearInterval(id);
  }, [sleepSecondsLeft]);

  // OS Media Session API for lock-screen & Bluetooth controls
  useEffect(() => {
    if (!('mediaSession' in navigator) || !currentItem) return;

    const artUrl = currentItem.coverUrl || `${window.location.origin}${FALLBACK_ARTWORK}`;
    navigator.mediaSession.metadata = new MediaMetadata({
      title: currentItem.title,
      artist: currentItem.artist,
      album: currentItem.channelName || currentItem.subtitle || 'رادیو صالح‌بازار',
      artwork: [
        { src: artUrl, sizes: '512x512', type: 'image/jpeg' },
      ],
    });

    navigator.mediaSession.playbackState = isPlaying ? 'playing' : 'paused';

    const setHandler = (action: MediaSessionAction, fn: MediaSessionActionHandler | null) => {
      try {
        navigator.mediaSession.setActionHandler(action, fn);
      } catch {
        // Some browsers don't support every action
      }
    };

    setHandler('play', () => togglePlay());
    setHandler('pause', () => togglePlay());
    setHandler('nexttrack', currentItem.kind !== 'live' ? () => nextTrack() : null);
    setHandler('previoustrack', currentItem.kind !== 'live' ? () => prevTrack() : null);
    setHandler('seekbackward', currentItem.kind !== 'live' ? () => skipBy(-15) : null);
    setHandler('seekforward', currentItem.kind !== 'live' ? () => skipBy(15) : null);
    setHandler(
      'seekto',
      currentItem.kind !== 'live'
        ? (details) => {
            if (details.seekTime != null) seek(details.seekTime);
          }
        : null
    );
  }, [currentItem, isPlaying, nextTrack, prevTrack, seek, skipBy, togglePlay]);

  const value = useMemo<PlayerContextValue>(
    () => ({
      currentItem,
      queue,
      currentIndex,
      isPlaying,
      isBuffering,
      errorMessage,
      currentTime,
      duration,
      volume,
      isMuted,
      playbackRate,
      shuffle,
      repeatMode,
      sleepSecondsLeft,
      likedItems,
      recentItems,
      isNowPlayingOpen,
      setIsNowPlayingOpen,
      playItem,
      playLiveChannel,
      togglePlay,
      nextTrack,
      prevTrack,
      seek,
      skipBy,
      setVolume,
      toggleMute,
      setPlaybackRate,
      toggleShuffle,
      cycleRepeatMode,
      addToQueue,
      removeFromQueue,
      setSleepTimer,
      toggleLike,
      isLiked,
      clearRecent,
      clearError,
    }),
    [
      currentItem,
      queue,
      currentIndex,
      isPlaying,
      isBuffering,
      errorMessage,
      currentTime,
      duration,
      volume,
      isMuted,
      playbackRate,
      shuffle,
      repeatMode,
      sleepSecondsLeft,
      likedItems,
      recentItems,
      isNowPlayingOpen,
      playItem,
      playLiveChannel,
      togglePlay,
      nextTrack,
      prevTrack,
      seek,
      skipBy,
      setVolume,
      toggleMute,
      setPlaybackRate,
      toggleShuffle,
      cycleRepeatMode,
      addToQueue,
      removeFromQueue,
      setSleepTimer,
      toggleLike,
      isLiked,
      clearRecent,
      clearError,
    ]
  );

  return <PlayerContext.Provider value={value}>{children}</PlayerContext.Provider>;
};

export function usePlayer() {
  const ctx = useContext(PlayerContext);
  if (!ctx) throw new Error('usePlayer must be used within PlayerProvider');
  return ctx;
}
