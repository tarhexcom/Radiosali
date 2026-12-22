import React, { useCallback, useContext, useEffect, useMemo, useRef, useState, createContext } from 'react';
import Hls from 'hls.js';
import {
  clearOfflineCache,
  deleteFromOfflineCache,
  getOfflineAudioObjectUrl,
  saveBlobToOfflineCache,
} from '../services/offlineCache';
import {
  FALLBACK_ARTWORK,
  fetchAdBreak,
  fetchAdPolicy,
  fetchChannelNow,
  fetchTrackLyricsFallback,
  reportAdComplete,
  reportAdQuartile,
} from '../services/radioApi';
import type {
  CentralAdPolicy,
  OfflineDownloadItem,
  PlayableItem,
  RadioChannel,
  UserPlaylist,
} from '../types/radio';

export type RepeatMode = 'off' | 'all' | 'one';

export interface ResumeEntry {
  uid: string;
  item: PlayableItem;
  position: number;
  duration: number;
  updatedAt: number;
}

interface PlayerContextValue {
  currentItem: PlayableItem | null;
  queue: PlayableItem[];
  currentIndex: number;
  isPlaying: boolean;
  isBuffering: boolean;
  isReconnecting: boolean;
  errorMessage: string | null;
  streamNotice: string | null;
  deadStreamIds: Set<string>;
  currentTime: number;
  duration: number;
  volume: number;
  isMuted: boolean;
  playbackRate: number;
  shuffle: boolean;
  repeatMode: RepeatMode;
  sleepSecondsLeft: number | null;
  sleepAtEndOfTrack: boolean;
  likedItems: PlayableItem[];
  recentItems: PlayableItem[];
  resumeItems: ResumeEntry[];
  recentPlaylistSlugs: string[];
  downloads: OfflineDownloadItem[];
  userPlaylists: UserPlaylist[];
  playlistPickerItem: PlayableItem | null;
  isNowPlayingOpen: boolean;
  lyricsLoading: boolean;
  adPolicy: CentralAdPolicy | null;
  isAdLocked: boolean;
  requestedArtist: { name: string; slug?: string | null } | null;
  setIsNowPlayingOpen: (open: boolean) => void;
  setPlaylistPickerItem: (item: PlayableItem | null) => void;
  setDefaultPolicySlug: (slug: string) => void;
  openArtistProfile: (name: string, slug?: string | null) => void;
  clearRequestedArtist: () => void;
  playItem: (item: PlayableItem, newQueue?: PlayableItem[]) => void;
  playShuffled: (items: PlayableItem[]) => void;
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
  playNext: (item: PlayableItem) => void;
  moveQueueItem: (fromIdx: number, toIdx: number) => void;
  clearQueue: () => void;
  removeFromQueue: (index: number) => void;
  setSleepTimer: (minutes: number | null) => void;
  setSleepAtEndOfTrack: (enabled: boolean) => void;
  toggleLike: (item: PlayableItem) => void;
  isLiked: (uid: string) => boolean;
  clearRecent: () => void;
  getResumePosition: (uid: string) => number;
  clearResumeItem: (uid: string) => void;
  recordRecentPlaylist: (slug: string) => void;
  clearError: () => void;
  clearStreamNotice: () => void;
  retryCurrent: () => void;
  downloadItem: (item: PlayableItem) => Promise<void>;
  cancelDownload: (uid: string) => void;
  removeDownload: (uid: string) => Promise<void>;
  clearAllDownloads: () => Promise<void>;
  getDownloadRecord: (uid: string) => OfflineDownloadItem | undefined;
  createUserPlaylist: (name: string, initialItem?: PlayableItem) => string;
  renameUserPlaylist: (id: string, name: string) => void;
  deleteUserPlaylist: (id: string) => void;
  addTrackToUserPlaylist: (playlistId: string, item: PlayableItem) => void;
  removeTrackFromUserPlaylist: (playlistId: string, uid: string) => void;
  moveTrackInUserPlaylist: (playlistId: string, fromIdx: number, toIdx: number) => void;
  importLibraryData: (payload: {
    likedItems: PlayableItem[];
    userPlaylists: UserPlaylist[];
    recentItems?: PlayableItem[];
    resumeItems?: ResumeEntry[];
  }) => { likedAdded: number; playlistsAdded: number; recentAdded: number };
}

const PlayerContext = createContext<PlayerContextValue | null>(null);

const STORAGE_LIKED = 'radiosali_liked_v1';
const STORAGE_RECENT = 'radiosali_recent_v1';
const STORAGE_RECENT_PLAYLISTS = 'radiosali_recent_playlists_v1';
const STORAGE_VOLUME = 'radiosali_vol_v2';
const STORAGE_DOWNLOADS = 'radiosali_downloads_v1';
const STORAGE_PLAYLISTS = 'radiosali_user_playlists_v1';
const STORAGE_DEAD_STREAMS = 'radiosali_dead_streams_v1';
const STORAGE_RESUME = 'radiosali_resume_v1';
const STORAGE_LAST_SESSION = 'radiosali_last_session_v1';
const DEAD_STREAM_TTL_MS = 30 * 60 * 1000;
const RESUME_MIN_SECONDS = 5;
const RESUME_END_MARGIN_SECONDS = 12;
const RESUME_MAX_ENTRIES = 16;
const MAX_LIVE_RECONNECTS = 2;
const MAX_INTL_AUTO_SKIPS = 5;

interface SavedSession {
  currentItem: PlayableItem;
  queue: PlayableItem[];
  currentIndex: number;
}

function readLastSession(): SavedSession | null {
  try {
    const raw = localStorage.getItem(STORAGE_LAST_SESSION);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<SavedSession>;
    if (!parsed || !parsed.currentItem || typeof parsed.currentItem.uid !== 'string') return null;
    if (parsed.currentItem.kind === 'ad') return null;
    const safeQueue = Array.isArray(parsed.queue)
      ? parsed.queue.filter((x) => x && typeof x.uid === 'string' && x.kind !== 'ad').slice(0, 60)
      : [parsed.currentItem];
    const resolvedQueue = safeQueue.length > 0 ? safeQueue : [parsed.currentItem];
    const foundIdx = resolvedQueue.findIndex((x) => x.uid === parsed.currentItem!.uid);
    return {
      currentItem: parsed.currentItem,
      queue: resolvedQueue,
      currentIndex: foundIdx >= 0 ? foundIdx : 0,
    };
  } catch {
    return null;
  }
}

function writeLastSession(session: SavedSession | null): void {
  try {
    if (!session || session.currentItem.kind === 'ad') return;
    const trimmedQueue = session.queue.filter((x) => x.kind !== 'ad').slice(0, 60);
    localStorage.setItem(
      STORAGE_LAST_SESSION,
      JSON.stringify({
        currentItem: session.currentItem,
        queue: trimmedQueue,
        currentIndex: session.currentIndex,
      })
    );
  } catch {
    // ignore quota errors
  }
}

function readResumeEntries(): ResumeEntry[] {
  try {
    const raw = localStorage.getItem(STORAGE_RESUME);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter(
        (e): e is ResumeEntry =>
          Boolean(
            e &&
              typeof e.uid === 'string' &&
              e.item &&
              (e.item.kind === 'podcast' || e.item.kind === 'audiobook') &&
              typeof e.position === 'number' &&
              Number.isFinite(e.position) &&
              e.position >= RESUME_MIN_SECONDS
          )
      )
      .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
      .slice(0, RESUME_MAX_ENTRIES);
  } catch {
    return [];
  }
}

function writeResumeEntries(list: ResumeEntry[]) {
  try {
    localStorage.setItem(STORAGE_RESUME, JSON.stringify(list.slice(0, RESUME_MAX_ENTRIES)));
  } catch {
    // ignore storage errors
  }
}

const SILENT_WAV_URI =
  'data:audio/wav;base64,UklGRigAAABXQVZFZm10IBIAAAABAAEARKwAAIhYAQACABAAAABkYXRhAgAAAAEA';

function readStoredList<T>(key: string): T[] {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function writeStoredList<T>(key: string, items: T[]): void {
  try {
    localStorage.setItem(key, JSON.stringify(items));
  } catch {
    // ignore storage quota errors
  }
}

function readDeadStreamsMap(): Map<string, number> {
  const map = new Map<string, number>();
  try {
    const raw = localStorage.getItem(STORAGE_DEAD_STREAMS);
    if (!raw) return map;
    const parsed = JSON.parse(raw) as Record<string, number>;
    if (!parsed || typeof parsed !== 'object') return map;
    const now = Date.now();
    for (const [uid, ts] of Object.entries(parsed)) {
      if (typeof ts === 'number' && now - ts < DEAD_STREAM_TTL_MS) {
        map.set(uid, ts);
      }
    }
  } catch {
    // ignore
  }
  return map;
}

function writeDeadStreamsMap(map: Map<string, number>): void {
  try {
    const obj: Record<string, number> = {};
    const now = Date.now();
    map.forEach((ts, uid) => {
      if (now - ts < DEAD_STREAM_TTL_MS) obj[uid] = ts;
    });
    localStorage.setItem(STORAGE_DEAD_STREAMS, JSON.stringify(obj));
  } catch {
    // ignore
  }
}

function getCandidateUrls(item: PlayableItem): string[] {
  const candidates: string[] = [];
  if (item.kind === 'live') {
    if (item.directUrl) candidates.push(item.directUrl);
    if (item.url && !candidates.includes(item.url)) candidates.push(item.url);
  } else {
    if (item.url) candidates.push(item.url);
    if (item.directUrl && !candidates.includes(item.directUrl)) {
      candidates.push(item.directUrl);
    }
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
  const hlsRef = useRef<Hls | null>(null);
  const candidatesRef = useRef<string[]>([]);
  const candidateIdxRef = useRef<number>(0);
  const playTokenRef = useRef<number>(0);
  const isUnlockingRef = useRef<boolean>(false);
  const stallTimerRef = useRef<number | null>(null);
  const reconnectTimerRef = useRef<number | null>(null);
  const noticeTimerRef = useRef<number | null>(null);
  const reconnectAttemptRef = useRef<number>(0);
  const autoSkipCountRef = useRef<number>(0);
  const deadMapRef = useRef<Map<string, number>>(readDeadStreamsMap());
  const pendingResumeSeekRef = useRef<{ token: number; seconds: number } | null>(null);
  const lastResumeSaveMsRef = useRef<number>(0);
  const handleStreamFailureRef = useRef<
    ((item: PlayableItem, reason: string) => void) | null
  >(null);
  const activeObjectUrlRef = useRef<string | null>(null);
  const downloadControllersRef = useRef<Map<string, AbortController>>(new Map());
  const defaultPolicySlugRef = useRef<string>('');
  const adPolicyRef = useRef<CentralAdPolicy | null>(null);
  const musicTracksCompletedRef = useRef<number>(0);
  const adBreakInFlightRef = useRef<boolean>(false);
  const lastAdAtMsRef = useRef<number>(0);
  const adQuartilesRef = useRef<Record<number, boolean>>({});
  const liveBreakTimerRef = useRef<number | null>(null);
  const adUnlockTimerRef = useRef<number | null>(null);
  const pendingAfterAdRef = useRef<
    | { type: 'direct'; item: PlayableItem }
    | { type: 'queueIndex'; index: number }
    | { type: 'live'; item: PlayableItem }
    | null
  >(null);

  const initialSessionRef = useRef<SavedSession | null | undefined>(undefined);
  if (initialSessionRef.current === undefined) {
    initialSessionRef.current = readLastSession();
  }
  const hasStartedAudioRef = useRef<boolean>(false);

  const [queue, setQueue] = useState<PlayableItem[]>(() => initialSessionRef.current?.queue ?? []);
  const [currentIndex, setCurrentIndex] = useState<number>(
    () => initialSessionRef.current?.currentIndex ?? -1
  );
  const [currentItem, setCurrentItem] = useState<PlayableItem | null>(
    () => initialSessionRef.current?.currentItem ?? null
  );
  const [isPlaying, setIsPlaying] = useState(false);
  const [isBuffering, setIsBuffering] = useState(false);
  const [isReconnecting, setIsReconnecting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [streamNotice, setStreamNotice] = useState<string | null>(null);
  const [deadStreamIds, setDeadStreamIds] = useState<Set<string>>(
    () => new Set(deadMapRef.current.keys())
  );
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration] = useState(
    () => initialSessionRef.current?.currentItem.durationSeconds ?? 0
  );

  const [volume, setVolumeState] = useState<number>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_VOLUME);
      if (raw === null || raw === '') return 0.85;
      const v = Number(raw);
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
  const [sleepAtEndOfTrack, setSleepAtEndOfTrackState] = useState(false);
  const sleepAtEndRef = useRef(false);
  sleepAtEndRef.current = sleepAtEndOfTrack;
  const [isNowPlayingOpen, setIsNowPlayingOpen] = useState(false);
  const [playlistPickerItem, setPlaylistPickerItem] = useState<PlayableItem | null>(null);
  const [lyricsLoading, setLyricsLoading] = useState(false);
  const [adPolicy, setAdPolicy] = useState<CentralAdPolicy | null>(null);
  const [requestedArtist, setRequestedArtist] = useState<{
    name: string;
    slug?: string | null;
  } | null>(null);

  const [likedItems, setLikedItems] = useState<PlayableItem[]>(() =>
    readStoredList<PlayableItem>(STORAGE_LIKED)
  );
  const [recentItems, setRecentItems] = useState<PlayableItem[]>(() =>
    readStoredList<PlayableItem>(STORAGE_RECENT)
  );
  const [resumeItems, setResumeItems] = useState<ResumeEntry[]>(() => readResumeEntries());
  const resumeItemsRef = useRef<ResumeEntry[]>(resumeItems);
  resumeItemsRef.current = resumeItems;
  const [recentPlaylistSlugs, setRecentPlaylistSlugs] = useState<string[]>(() =>
    readStoredList<string>(STORAGE_RECENT_PLAYLISTS)
  );
  const [downloads, setDownloads] = useState<OfflineDownloadItem[]>(() => {
    const stored = readStoredList<OfflineDownloadItem>(STORAGE_DOWNLOADS);
    // Reset any interrupted downloads from previous session to failed so user can retry
    return stored.map((d) =>
      d.status === 'downloading'
        ? { ...d, status: 'failed', error: 'دانلود در نشست قبلی متوقف شد.' }
        : d
    );
  });
  const [userPlaylists, setUserPlaylists] = useState<UserPlaylist[]>(() =>
    readStoredList<UserPlaylist>(STORAGE_PLAYLISTS)
  );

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
  const downloadsRef = useRef(downloads);
  downloadsRef.current = downloads;

  if (!audioRef.current && typeof Audio !== 'undefined') {
    const a = new Audio();
    a.preload = 'auto';
    audioRef.current = a;
  }

  const persistDownloads = useCallback((next: OfflineDownloadItem[]) => {
    writeStoredList(STORAGE_DOWNLOADS, next);
  }, []);

  const persistPlaylists = useCallback((next: UserPlaylist[]) => {
    writeStoredList(STORAGE_PLAYLISTS, next);
  }, []);

  const recordRecent = useCallback((item: PlayableItem) => {
    if (item.kind === 'ad') return;
    setRecentItems((prev) => {
      const next = [item, ...prev.filter((x) => x.uid !== item.uid)].slice(0, 30);
      writeStoredList(STORAGE_RECENT, next);
      return next;
    });
  }, []);

  const recordRecentPlaylist = useCallback((slug: string) => {
    const clean = slug.trim();
    if (!clean) return;
    setRecentPlaylistSlugs((prev) => {
      const next = [clean, ...prev.filter((s) => s !== clean)].slice(0, 20);
      writeStoredList(STORAGE_RECENT_PLAYLISTS, next);
      return next;
    });
  }, []);

  const clearStallWatchdog = useCallback(() => {
    if (stallTimerRef.current !== null) {
      window.clearTimeout(stallTimerRef.current);
      stallTimerRef.current = null;
    }
  }, []);

  const clearReconnectTimer = useCallback(() => {
    if (reconnectTimerRef.current !== null) {
      window.clearTimeout(reconnectTimerRef.current);
      reconnectTimerRef.current = null;
    }
  }, []);

  const showStreamNotice = useCallback((message: string, durationMs = 4500) => {
    if (noticeTimerRef.current !== null) {
      window.clearTimeout(noticeTimerRef.current);
      noticeTimerRef.current = null;
    }
    setStreamNotice(message);
    if (durationMs > 0) {
      noticeTimerRef.current = window.setTimeout(() => {
        setStreamNotice(null);
        noticeTimerRef.current = null;
      }, durationMs);
    }
  }, []);

  const clearStreamNotice = useCallback(() => {
    if (noticeTimerRef.current !== null) {
      window.clearTimeout(noticeTimerRef.current);
      noticeTimerRef.current = null;
    }
    setStreamNotice(null);
  }, []);

  const markStreamDead = useCallback((uid: string) => {
    if (!uid.startsWith('intl:')) return;
    deadMapRef.current.set(uid, Date.now());
    writeDeadStreamsMap(deadMapRef.current);
    setDeadStreamIds(new Set(deadMapRef.current.keys()));
  }, []);

  const markStreamHealthy = useCallback((uid: string) => {
    if (!deadMapRef.current.has(uid)) return;
    deadMapRef.current.delete(uid);
    writeDeadStreamsMap(deadMapRef.current);
    setDeadStreamIds(new Set(deadMapRef.current.keys()));
  }, []);

  const clearAdTimers = useCallback(() => {
    if (liveBreakTimerRef.current !== null) {
      window.clearTimeout(liveBreakTimerRef.current);
      liveBreakTimerRef.current = null;
    }
    if (adUnlockTimerRef.current !== null) {
      window.clearTimeout(adUnlockTimerRef.current);
      adUnlockTimerRef.current = null;
    }
  }, []);

  const updateAdPolicyState = useCallback((next: CentralAdPolicy | null) => {
    if (!next) return;
    adPolicyRef.current = next;
    setAdPolicy(next);
  }, []);

  const setDefaultPolicySlug = useCallback(
    (slug: string) => {
      if (!slug || defaultPolicySlugRef.current === slug) return;
      defaultPolicySlugRef.current = slug;
      fetchAdPolicy(slug).then((pol) => {
        if (pol) updateAdPolicyState(pol);
      });
    },
    [updateAdPolicyState]
  );

  const revokeActiveBlob = useCallback(() => {
    if (activeObjectUrlRef.current) {
      URL.revokeObjectURL(activeObjectUrlRef.current);
      activeObjectUrlRef.current = null;
    }
  }, []);

  const destroyHls = useCallback(() => {
    if (hlsRef.current) {
      try {
        hlsRef.current.destroy();
      } catch {
        // ignore cleanup error
      }
      hlsRef.current = null;
    }
  }, []);

  const startPlayback = useCallback(
    (item: PlayableItem, opts?: { isReconnect?: boolean; keepAutoSkip?: boolean }) => {
      const audio = audioRef.current;
      if (!audio) return;

      clearStallWatchdog();
      clearReconnectTimer();
      destroyHls();
      revokeActiveBlob();
      isUnlockingRef.current = false;
      adQuartilesRef.current = {};
      if (!opts?.isReconnect) {
        reconnectAttemptRef.current = 0;
        setIsReconnecting(false);
      }
      if (!opts?.keepAutoSkip) {
        autoSkipCountRef.current = 0;
      }

      hasStartedAudioRef.current = true;
      const token = ++playTokenRef.current;
      const remoteUrls = getCandidateUrls(item);

      setCurrentItem(item);
      setErrorMessage(null);
      const savedResume =
        item.kind === 'podcast' || item.kind === 'audiobook'
          ? resumeItemsRef.current.find((r) => r.uid === item.uid)?.position ?? 0
          : 0;
      pendingResumeSeekRef.current =
        savedResume >= RESUME_MIN_SECONDS ? { token, seconds: savedResume } : null;
      lastResumeSaveMsRef.current = 0;
      setCurrentTime(savedResume >= RESUME_MIN_SECONDS ? savedResume : 0);
      setDuration(item.kind === 'live' ? 0 : item.durationSeconds ?? 0);
      setIsBuffering(true);
      recordRecent(item);
      if (item.kind !== 'ad' && item.kind !== 'live' && item.channelSlug) {
        recordRecentPlaylist(item.channelSlug);
      }

      const failItem = (reason: string) => {
        if (playTokenRef.current !== token) return;
        const handler = handleStreamFailureRef.current;
        if (handler) {
          handler(item, reason);
        } else {
          setIsReconnecting(false);
          setIsBuffering(false);
          setIsPlaying(false);
          setErrorMessage(reason);
        }
      };

      const beginWithUrls = (rawUrls: string[]) => {
        if (playTokenRef.current !== token) return;
        const isHttpsPage =
          typeof window !== 'undefined' && window.location.protocol === 'https:';
        const urls = isHttpsPage
          ? rawUrls.filter((u) => !u.toLowerCase().startsWith('http://'))
          : rawUrls;
        const finalUrls = urls.length > 0 ? urls : rawUrls;

        candidatesRef.current = finalUrls;
        candidateIdxRef.current = 0;

        if (finalUrls.length === 0) {
          failItem('لینک پخش صوتی برای این مورد یافت نشد.');
          return;
        }

        const tryCandidate = (idx: number) => {
          if (playTokenRef.current !== token) return;
          candidateIdxRef.current = idx;
          destroyHls();
          audio.pause();
          audio.muted = isMuted;
          audio.volume = isMuted ? 0 : volume;
          const targetUrl = finalUrls[idx];
          audio.playbackRate = item.kind === 'live' ? 1 : playbackRate;

          clearStallWatchdog();
          stallTimerRef.current = window.setTimeout(() => {
            if (playTokenRef.current !== token) return;
            if (audio.readyState < 3) {
              destroyHls();
              if (idx + 1 < finalUrls.length) {
                tryCandidate(idx + 1);
              } else {
                failItem('امکان اتصال به این استریم در حال حاضر وجود ندارد.');
              }
            }
          }, idx + 1 < finalUrls.length ? 6500 : 12000);

          const isHlsUrl = /\.m3u8(\?|$)/i.test(targetUrl);
          if (isHlsUrl && !audio.canPlayType('application/vnd.apple.mpegurl') && Hls.isSupported()) {
            const hls = new Hls({
              enableWorker: true,
              lowLatencyMode: false,
              backBufferLength: 30,
            });
            hlsRef.current = hls;
            hls.on(Hls.Events.MANIFEST_PARSED, () => {
              if (playTokenRef.current !== token) return;
              audio
                .play()
                .then(() => {
                  if (playTokenRef.current !== token) return;
                  clearStallWatchdog();
                  reconnectAttemptRef.current = 0;
                  autoSkipCountRef.current = 0;
                  setIsReconnecting(false);
                  setIsPlaying(true);
                  setIsBuffering(false);
                  markStreamHealthy(item.uid);
                })
                .catch((err) => {
                  if (playTokenRef.current !== token) return;
                  clearStallWatchdog();
                  if (err?.name === 'AbortError') return;
                  if (err?.name === 'NotAllowedError') {
                    setIsReconnecting(false);
                    setIsBuffering(false);
                    setIsPlaying(false);
                    setErrorMessage('برای شروع پخش، دوباره دکمه پخش را لمس کنید.');
                  } else if (idx + 1 < finalUrls.length) {
                    tryCandidate(idx + 1);
                  } else {
                    failItem('امکان پخش این استریم در حال حاضر وجود ندارد.');
                  }
                });
            });
            hls.on(Hls.Events.ERROR, (_event, data) => {
              if (playTokenRef.current !== token) return;
              if (data.fatal) {
                clearStallWatchdog();
                destroyHls();
                if (idx + 1 < finalUrls.length) {
                  tryCandidate(idx + 1);
                } else {
                  failItem('امکان پخش این استریم در حال حاضر وجود ندارد.');
                }
              }
            });
            hls.loadSource(targetUrl);
            hls.attachMedia(audio);
            return;
          }

          audio.src = targetUrl;
          audio
            .play()
            .then(() => {
              if (playTokenRef.current !== token) return;
              clearStallWatchdog();
              reconnectAttemptRef.current = 0;
              autoSkipCountRef.current = 0;
              setIsReconnecting(false);
              setIsPlaying(true);
              setIsBuffering(false);
              markStreamHealthy(item.uid);
            })
            .catch((err) => {
              if (playTokenRef.current !== token) return;
              clearStallWatchdog();
              if (err?.name === 'AbortError') return;
              if (err?.name === 'NotAllowedError') {
                setIsReconnecting(false);
                setIsBuffering(false);
                setIsPlaying(false);
                setErrorMessage('برای شروع پخش، دوباره دکمه پخش را لمس کنید.');
              } else if (idx + 1 < finalUrls.length) {
                tryCandidate(idx + 1);
              } else {
                failItem('امکان پخش این استریم در حال حاضر وجود ندارد.');
              }
            });
        };

        tryCandidate(0);
      };

      // Check offline cache first for instant / offline playback
      if (item.kind !== 'live') {
        const downloaded = downloadsRef.current.some(
          (d) => d.uid === item.uid && d.status === 'completed'
        );
        if (downloaded) {
          getOfflineAudioObjectUrl(item.uid).then((blobUrl) => {
            if (playTokenRef.current !== token) {
              if (blobUrl) URL.revokeObjectURL(blobUrl);
              return;
            }
            if (blobUrl) {
              activeObjectUrlRef.current = blobUrl;
              beginWithUrls([blobUrl, ...remoteUrls]);
            } else {
              beginWithUrls(remoteUrls);
            }
          });
          return;
        }
      }

      beginWithUrls(remoteUrls);
    },
    [
      clearReconnectTimer,
      clearStallWatchdog,
      destroyHls,
      isMuted,
      markStreamHealthy,
      playbackRate,
      recordRecent,
      recordRecentPlaylist,
      revokeActiveBlob,
      volume,
    ]
  );

  const getDueAdKind = useCallback((): 'commercial' | 'voleh' | null => {
    const count = musicTracksCompletedRef.current;
    if (count <= 0) return null;
    // Commercial strictly takes precedence on every 6th track so voleh & commercial never overlap or run back-to-back
    if (count % 6 === 0) return 'commercial';
    if (count % 3 === 0) return 'voleh';
    return null;
  }, []);

  const bumpAdCounters = useCallback(() => {
    musicTracksCompletedRef.current += 1;
  }, []);

  const markAdPlayed = useCallback(() => {
    lastAdAtMsRef.current = Date.now();
  }, []);

  const resumePendingAfterAd = useCallback(() => {
    clearAdTimers();
    const pending = pendingAfterAdRef.current;
    pendingAfterAdRef.current = null;
    if (!pending) {
      setIsPlaying(false);
      setIsBuffering(false);
      return;
    }
    if (pending.type === 'queueIndex') {
      const q = queueRef.current;
      const target = q[pending.index];
      if (target) {
        setCurrentIndex(pending.index);
        startPlayback(target);
        return;
      }
    }
    if (pending.type === 'direct' || pending.type === 'live') {
      startPlayback(pending.item);
      return;
    }
    setIsPlaying(false);
  }, [clearAdTimers, startPlayback]);

  // Keep stream failure recovery centralized: auto-skip dead international stations or reconnect live channels
  handleStreamFailureRef.current = (item: PlayableItem, reason: string) => {
    clearStallWatchdog();
    clearReconnectTimer();

    if (item.kind === 'ad') {
      resumePendingAfterAd();
      return;
    }

    if (item.uid.startsWith('intl:')) {
      markStreamDead(item.uid);
      const q = queueRef.current;
      const curIdx = currentIndexRef.current;
      if (q.length > 1 && autoSkipCountRef.current < MAX_INTL_AUTO_SKIPS) {
        const now = Date.now();
        let foundIdx = -1;
        for (let step = 1; step < q.length; step++) {
          const candidateIdx = (curIdx + step) % q.length;
          const candidate = q[candidateIdx];
          if (!candidate || !candidate.uid.startsWith('intl:')) continue;
          const failedAt = deadMapRef.current.get(candidate.uid);
          if (failedAt && now - failedAt < DEAD_STREAM_TTL_MS) continue;
          foundIdx = candidateIdx;
          break;
        }
        if (foundIdx >= 0) {
          const nextStation = q[foundIdx];
          autoSkipCountRef.current += 1;
          setIsReconnecting(true);
          setIsBuffering(true);
          setErrorMessage(null);
          showStreamNotice(
            `استریم «${item.title}» در دسترس نبود؛ اتصال به ایستگاه بعدی...`,
            4500
          );
          const guardedToken = playTokenRef.current;
          reconnectTimerRef.current = window.setTimeout(() => {
            if (playTokenRef.current !== guardedToken) return;
            setCurrentIndex(foundIdx);
            startPlayback(nextStation, { keepAutoSkip: true });
          }, 600);
          return;
        }
      }
      setIsReconnecting(false);
      setIsBuffering(false);
      setIsPlaying(false);
      setErrorMessage(reason);
      return;
    }

    if (item.kind === 'live' && reconnectAttemptRef.current < MAX_LIVE_RECONNECTS) {
      const attempt = reconnectAttemptRef.current + 1;
      reconnectAttemptRef.current = attempt;
      const delayMs = attempt === 1 ? 1500 : 3000;
      setIsReconnecting(true);
      setIsBuffering(true);
      setErrorMessage(null);
      showStreamNotice(
        `ارتباط قطع شد؛ تلاش مجدد برای اتصال (${attempt} از ${MAX_LIVE_RECONNECTS})...`,
        delayMs + 1500
      );
      const guardedToken = playTokenRef.current;
      reconnectTimerRef.current = window.setTimeout(() => {
        if (playTokenRef.current !== guardedToken) return;
        startPlayback(item, { isReconnect: true });
      }, delayMs);
      return;
    }

    setIsReconnecting(false);
    setIsBuffering(false);
    setIsPlaying(false);
    setErrorMessage(reason);
  };

  const tryInsertAdBreakThen = useCallback(
    async (
      slug: string,
      pending: { type: 'direct'; item: PlayableItem } | { type: 'queueIndex'; index: number } | { type: 'live'; item: PlayableItem },
      fallbackStart: () => void,
      forcePreRoll = false,
      alwaysLiveVoleh = false
    ) => {
      const isPlayingAdNow = (): boolean => currentItemRef.current?.kind === 'ad';
      // Never overlap two ads or trigger concurrent ad-break requests
      if (isPlayingAdNow() || adBreakInFlightRef.current) {
        fallbackStart();
        return;
      }

      if (!slug) {
        fallbackStart();
        return;
      }

      let policy = adPolicyRef.current;
      if (!policy) {
        policy = await fetchAdPolicy(slug);
        if (policy) updateAdPolicyState(policy);
      }
      if (policy?.ads_disabled) {
        fallbackStart();
        return;
      }

      let preferredKind: 'voleh' | 'commercial' | undefined;
      if (forcePreRoll) {
        if (!alwaysLiveVoleh) {
          if (!policy || policy.enabled === false || (!policy.opening_ad && !policy.pre_roll)) {
            fallbackStart();
            return;
          }
          const preKey = `radiosali_preroll_done_${slug}`;
          try {
            if (policy.pre_roll_once_per_session !== false && sessionStorage.getItem(preKey) === '1') {
              fallbackStart();
              return;
            }
            sessionStorage.setItem(preKey, '1');
          } catch {
            // ignore
          }
        }
        preferredKind = 'voleh';
      } else if (pending.type === 'live') {
        if (!policy || policy.enabled === false) {
          fallbackStart();
          return;
        }
        preferredKind = 'commercial';
      } else {
        const due = getDueAdKind();
        if (!due) {
          fallbackStart();
          return;
        }
        preferredKind = due;
      }

      adBreakInFlightRef.current = true;
      try {
        const res = await fetchAdBreak(slug, false, preferredKind);
        if (res.ads) updateAdPolicyState(res.ads);
        if (
          res.item &&
          (res.item.url || res.item.directUrl) &&
          !isPlayingAdNow()
        ) {
          markAdPlayed();
          const adItem: PlayableItem = preferredKind
            ? { ...res.item, adKind: res.item.adKind || preferredKind }
            : res.item;
          pendingAfterAdRef.current = pending;
          startPlayback(adItem);
          return;
        }
      } catch {
        // Fallback immediately to music/podcast if ad endpoint fails
      } finally {
        adBreakInFlightRef.current = false;
      }
      fallbackStart();
    },
    [getDueAdKind, markAdPlayed, startPlayback, updateAdPolicyState]
  );

  const playItem = useCallback(
    (item: PlayableItem, newQueue?: PlayableItem[]) => {
      if (currentItemRef.current?.kind === 'ad') return;
      clearAdTimers();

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

      if (item.kind === 'ad') {
        startPlayback(item);
        return;
      }

      if (item.kind === 'live') {
        const livePolicySlug = item.channelSlug || defaultPolicySlugRef.current || 'pop';
        void tryInsertAdBreakThen(
          livePolicySlug,
          { type: 'live', item },
          () => startPlayback(item),
          true,
          true
        );
        return;
      }

      const policySlug = item.channelSlug || defaultPolicySlugRef.current;
      const hadPreviousTrack = currentItemRef.current !== null;
      if (hadPreviousTrack) {
        bumpAdCounters();
        void tryInsertAdBreakThen(
          policySlug,
          { type: 'direct', item },
          () => startPlayback(item),
          false
        );
      } else {
        void tryInsertAdBreakThen(
          policySlug,
          { type: 'direct', item },
          () => startPlayback(item),
          true
        );
      }
    },
    [bumpAdCounters, clearAdTimers, startPlayback, tryInsertAdBreakThen]
  );

  const playShuffled = useCallback(
    (items: PlayableItem[]) => {
      const clean = items.filter((it) => it && it.uid && it.kind !== 'ad');
      if (clean.length === 0) return;
      const shuffled = [...clean];
      for (let i = shuffled.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [shuffled[i], shuffled[j]] = [shuffled[j], shuffled[i]];
      }
      setShuffle(true);
      playItem(shuffled[0], shuffled);
    },
    [playItem]
  );

  const playLiveChannel = useCallback(
    async (channel: RadioChannel) => {
      clearAdTimers();
      const audio = audioRef.current;
      if (audio) {
        try {
          isUnlockingRef.current = true;
          audio.muted = true;
          audio.src = SILENT_WAV_URI;
          const p = audio.play();
          if (p && typeof p.catch === 'function') p.catch(() => {});
        } catch {
          // ignore
        }
      }

      setIsBuffering(true);
      setErrorMessage(null);
      try {
        const [{ playable }, pol] = await Promise.all([
          fetchChannelNow(channel.slug),
          fetchAdPolicy(channel.slug),
        ]);
        if (pol) updateAdPolicyState(pol);

        const enriched: PlayableItem = {
          ...playable,
          coverUrl: playable.coverUrl || channel.banner_url || null,
          channelName: channel.name || playable.channelName,
          style: channel.style || playable.style,
          description: channel.description || playable.description,
        };
        setQueue([enriched]);
        setCurrentIndex(0);

        await tryInsertAdBreakThen(
          channel.slug,
          { type: 'live', item: enriched },
          () => startPlayback(enriched),
          true,
          true
        );
      } catch (err) {
        isUnlockingRef.current = false;
        setIsBuffering(false);
        setIsPlaying(false);
        setErrorMessage(
          err instanceof Error ? err.message : 'امکان اتصال به کانال زنده وجود ندارد.'
        );
      }
    },
    [clearAdTimers, startPlayback, tryInsertAdBreakThen, updateAdPolicyState]
  );

  const nextTrack = useCallback(() => {
    if (currentItemRef.current?.kind === 'ad') return;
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

    const nextCandidate = q[nextIdx];
    const policySlug = nextCandidate?.channelSlug || currentItemRef.current?.channelSlug || defaultPolicySlugRef.current;
    bumpAdCounters();
    void tryInsertAdBreakThen(
      policySlug,
      { type: 'queueIndex', index: nextIdx },
      () => {
        setCurrentIndex(nextIdx);
        startPlayback(nextCandidate);
      },
      false
    );
  }, [bumpAdCounters, startPlayback, tryInsertAdBreakThen]);

  const prevTrack = useCallback(() => {
    if (currentItemRef.current?.kind === 'ad') return;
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
    if (item.kind === 'live' || !hasStartedAudioRef.current || !audio.src) {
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
    if (!audio || currentItemRef.current?.kind === 'live' || currentItemRef.current?.kind === 'ad') {
      return;
    }
    const clamped = Math.max(0, Math.min(seconds, audio.duration || seconds));
    audio.currentTime = clamped;
    setCurrentTime(clamped);
  }, []);

  const skipBy = useCallback(
    (deltaSeconds: number) => {
      const audio = audioRef.current;
      if (!audio || currentItemRef.current?.kind === 'live' || currentItemRef.current?.kind === 'ad') {
        return;
      }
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
    if (item.kind === 'ad') return;
    setQueue((prev) => {
      if (prev.some((q) => q.uid === item.uid)) {
        showStreamNotice('این قطعه در صف پخش وجود دارد.', 2200);
        return prev;
      }
      if (prev.length === 0) setCurrentIndex(0);
      showStreamNotice(`«${item.title}» به صف پخش اضافه شد.`, 2200);
      return [...prev, item];
    });
  }, [showStreamNotice]);

  const playNext = useCallback((item: PlayableItem) => {
    if (item.kind === 'ad') return;
    setQueue((prev) => {
      if (prev.length === 0) {
        setCurrentIndex(0);
        return [item];
      }
      const curIdx = Math.max(0, Math.min(currentIndexRef.current, prev.length - 1));
      const existingIdx = prev.findIndex((q) => q.uid === item.uid);
      if (existingIdx === curIdx) {
        return prev;
      }
      const copy = prev.filter((q) => q.uid !== item.uid);
      const adjustedCurIdx = existingIdx >= 0 && existingIdx < curIdx ? curIdx - 1 : curIdx;
      copy.splice(adjustedCurIdx + 1, 0, item);
      if (adjustedCurIdx !== currentIndexRef.current) {
        setCurrentIndex(adjustedCurIdx);
      }
      return copy;
    });
    showStreamNotice(`«${item.title}» به‌عنوان قطعه بعدی پخش می‌شود.`, 2400);
  }, [showStreamNotice]);

  const moveQueueItem = useCallback((fromIdx: number, toIdx: number) => {
    setQueue((prev) => {
      if (
        fromIdx < 0 ||
        toIdx < 0 ||
        fromIdx >= prev.length ||
        toIdx >= prev.length ||
        fromIdx === toIdx
      ) {
        return prev;
      }
      const copy = [...prev];
      const [moved] = copy.splice(fromIdx, 1);
      copy.splice(toIdx, 0, moved);
      const cur = currentIndexRef.current;
      if (cur === fromIdx) {
        setCurrentIndex(toIdx);
      } else if (fromIdx < cur && toIdx >= cur) {
        setCurrentIndex(cur - 1);
      } else if (fromIdx > cur && toIdx <= cur) {
        setCurrentIndex(cur + 1);
      }
      return copy;
    });
  }, []);

  const clearQueue = useCallback(() => {
    const cur = currentItemRef.current;
    if (cur && cur.kind !== 'ad') {
      setQueue([cur]);
      setCurrentIndex(0);
    } else {
      setQueue([]);
      setCurrentIndex(-1);
    }
    showStreamNotice('صف پخش پاک‌سازی شد.', 2200);
  }, [showStreamNotice]);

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
      setSleepAtEndOfTrackState(false);
    } else {
      setSleepAtEndOfTrackState(false);
      setSleepSecondsLeft(minutes * 60);
    }
  }, []);

  const setSleepAtEndOfTrack = useCallback((enabled: boolean) => {
    setSleepAtEndOfTrackState(enabled);
    if (enabled) {
      setSleepSecondsLeft(null);
    }
  }, []);

  const toggleLike = useCallback((item: PlayableItem) => {
    setLikedItems((prev) => {
      const exists = prev.some((x) => x.uid === item.uid);
      const next = exists ? prev.filter((x) => x.uid !== item.uid) : [item, ...prev];
      writeStoredList(STORAGE_LIKED, next);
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

  const saveResumePosition = useCallback(
    (item: PlayableItem, pos: number, dur: number, force = false) => {
      if (item.kind !== 'podcast' && item.kind !== 'audiobook') return;
      if (!Number.isFinite(pos)) return;
      const now = Date.now();
      if (!force && now - lastResumeSaveMsRef.current < 4000) return;

      const resolvedDur = dur > 0 ? dur : item.durationSeconds ?? 0;
      if (resolvedDur > 30 && pos >= resolvedDur - RESUME_END_MARGIN_SECONDS) {
        setResumeItems((prev) => {
          if (!prev.some((e) => e.uid === item.uid)) return prev;
          const next = prev.filter((e) => e.uid !== item.uid);
          writeResumeEntries(next);
          return next;
        });
        lastResumeSaveMsRef.current = now;
        return;
      }

      if (pos < RESUME_MIN_SECONDS) return;
      lastResumeSaveMsRef.current = now;
      setResumeItems((prev) => {
        const entry: ResumeEntry = {
          uid: item.uid,
          item,
          position: pos,
          duration: resolvedDur,
          updatedAt: now,
        };
        const rest = prev.filter((e) => e.uid !== item.uid);
        const next = [entry, ...rest].slice(0, RESUME_MAX_ENTRIES);
        writeResumeEntries(next);
        return next;
      });
    },
    []
  );

  const getResumePosition = useCallback(
    (uid: string) => resumeItemsRef.current.find((e) => e.uid === uid)?.position ?? 0,
    []
  );

  const clearResumeItem = useCallback((uid: string) => {
    setResumeItems((prev) => {
      if (!prev.some((e) => e.uid === uid)) return prev;
      const next = prev.filter((e) => e.uid !== uid);
      writeResumeEntries(next);
      return next;
    });
  }, []);

  const clearError = useCallback(() => setErrorMessage(null), []);

  const retryCurrent = useCallback(() => {
    const item = currentItemRef.current;
    if (!item) return;
    clearReconnectTimer();
    clearStreamNotice();
    setErrorMessage(null);
    reconnectAttemptRef.current = 0;
    autoSkipCountRef.current = 0;
    startPlayback(item);
  }, [clearReconnectTimer, clearStreamNotice, startPlayback]);

  const openArtistProfile = useCallback((name: string, slug?: string | null) => {
    if (!name && !slug) return;
    setRequestedArtist({ name, slug: slug ?? null });
  }, []);

  const clearRequestedArtist = useCallback(() => {
    setRequestedArtist(null);
  }, []);

  // Offline Download Manager actions
  const downloadItem = useCallback(
    async (item: PlayableItem) => {
      if (item.kind === 'live') return;
      const urlCandidates = getCandidateUrls(item);
      if (urlCandidates.length === 0) return;

      const existing = downloadsRef.current.find((d) => d.uid === item.uid);
      if (existing?.status === 'downloading') return;

      const controller = new AbortController();
      downloadControllersRef.current.set(item.uid, controller);

      const upsertDownload = (record: OfflineDownloadItem, save = false) => {
        setDownloads((prev) => {
          const rest = prev.filter((d) => d.uid !== record.uid);
          const next = [record, ...rest];
          if (save) persistDownloads(next);
          return next;
        });
      };

      upsertDownload({
        uid: item.uid,
        item,
        status: 'downloading',
        progress: 5,
        bytes: 0,
        cachedUrl: urlCandidates[0],
        updatedAt: Date.now(),
      });

      let lastErr = 'دانلود انجام نشد.';
      for (const candidateUrl of urlCandidates) {
        try {
          const res = await fetch(candidateUrl, { signal: controller.signal });
          if (!res.ok) {
            lastErr = `خطای سرور (${res.status})`;
            continue;
          }

          const contentLength = Number(res.headers.get('Content-Length') || 0);
          const reader = res.body?.getReader();
          const chunks: Uint8Array<ArrayBuffer>[] = [];
          let received = 0;

          if (reader) {
            while (true) {
              const { done, value } = await reader.read();
              if (done) break;
              if (value) {
                chunks.push(new Uint8Array(value));
                received += value.byteLength;
                const pct =
                  contentLength > 0
                    ? Math.min(98, Math.round((received / contentLength) * 100))
                    : Math.min(90, 15 + Math.round(received / 80_000));
                upsertDownload({
                  uid: item.uid,
                  item,
                  status: 'downloading',
                  progress: pct,
                  bytes: received,
                  cachedUrl: candidateUrl,
                  updatedAt: Date.now(),
                });
              }
            }
          }

          const contentType = res.headers.get('Content-Type') || 'audio/mpeg';
          const blob =
            chunks.length > 0
              ? new Blob(chunks, { type: contentType })
              : await res.blob();

          await saveBlobToOfflineCache(item.uid, blob);
          downloadControllersRef.current.delete(item.uid);

          upsertDownload(
            {
              uid: item.uid,
              item,
              status: 'completed',
              progress: 100,
              bytes: blob.size || received,
              cachedUrl: candidateUrl,
              updatedAt: Date.now(),
            },
            true
          );
          return;
        } catch (err) {
          if (err instanceof DOMException && err.name === 'AbortError') {
            downloadControllersRef.current.delete(item.uid);
            return;
          }
          lastErr = 'خطای دسترسی یا محدودیت شبکه هنگام ذخیره فایل.';
        }
      }

      downloadControllersRef.current.delete(item.uid);
      upsertDownload(
        {
          uid: item.uid,
          item,
          status: 'failed',
          progress: 0,
          bytes: 0,
          cachedUrl: urlCandidates[0],
          updatedAt: Date.now(),
          error: lastErr,
        },
        true
      );
    },
    [persistDownloads]
  );

  const cancelDownload = useCallback(
    (uid: string) => {
      const controller = downloadControllersRef.current.get(uid);
      if (controller) {
        controller.abort();
        downloadControllersRef.current.delete(uid);
      }
      setDownloads((prev) => {
        const next = prev.filter((d) => d.uid !== uid);
        persistDownloads(next);
        return next;
      });
    },
    [persistDownloads]
  );

  const removeDownload = useCallback(
    async (uid: string) => {
      await deleteFromOfflineCache(uid);
      setDownloads((prev) => {
        const next = prev.filter((d) => d.uid !== uid);
        persistDownloads(next);
        return next;
      });
    },
    [persistDownloads]
  );

  const clearAllDownloads = useCallback(async () => {
    downloadControllersRef.current.forEach((ctrl) => ctrl.abort());
    downloadControllersRef.current.clear();
    await clearOfflineCache();
    setDownloads([]);
    persistDownloads([]);
  }, [persistDownloads]);

  const getDownloadRecord = useCallback(
    (uid: string) => downloads.find((d) => d.uid === uid),
    [downloads]
  );

  // Personal Playlists Manager actions
  const createUserPlaylist = useCallback(
    (name: string, initialItem?: PlayableItem) => {
      const id = `pl-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
      const trimmed = name.trim() || 'پلی‌لیست جدید';
      const created: UserPlaylist = {
        id,
        name: trimmed,
        createdAt: Date.now(),
        items: initialItem ? [initialItem] : [],
      };
      setUserPlaylists((prev) => {
        const next = [created, ...prev];
        persistPlaylists(next);
        return next;
      });
      return id;
    },
    [persistPlaylists]
  );

  const renameUserPlaylist = useCallback(
    (id: string, name: string) => {
      const trimmed = name.trim();
      if (!trimmed) return;
      setUserPlaylists((prev) => {
        const next = prev.map((pl) => (pl.id === id ? { ...pl, name: trimmed } : pl));
        persistPlaylists(next);
        return next;
      });
    },
    [persistPlaylists]
  );

  const deleteUserPlaylist = useCallback(
    (id: string) => {
      setUserPlaylists((prev) => {
        const next = prev.filter((pl) => pl.id !== id);
        persistPlaylists(next);
        return next;
      });
    },
    [persistPlaylists]
  );

  const addTrackToUserPlaylist = useCallback(
    (playlistId: string, item: PlayableItem) => {
      setUserPlaylists((prev) => {
        const next = prev.map((pl) => {
          if (pl.id !== playlistId) return pl;
          if (pl.items.some((x) => x.uid === item.uid)) return pl;
          return { ...pl, items: [...pl.items, item] };
        });
        persistPlaylists(next);
        return next;
      });
    },
    [persistPlaylists]
  );

  const removeTrackFromUserPlaylist = useCallback(
    (playlistId: string, uid: string) => {
      setUserPlaylists((prev) => {
        const next = prev.map((pl) =>
          pl.id === playlistId
            ? { ...pl, items: pl.items.filter((x) => x.uid !== uid) }
            : pl
        );
        persistPlaylists(next);
        return next;
      });
    },
    [persistPlaylists]
  );

  const moveTrackInUserPlaylist = useCallback(
    (playlistId: string, fromIdx: number, toIdx: number) => {
      setUserPlaylists((prev) => {
        const next = prev.map((pl) => {
          if (pl.id !== playlistId) return pl;
          if (
            fromIdx < 0 ||
            toIdx < 0 ||
            fromIdx >= pl.items.length ||
            toIdx >= pl.items.length
          ) {
            return pl;
          }
          const copy = [...pl.items];
          const [moved] = copy.splice(fromIdx, 1);
          copy.splice(toIdx, 0, moved);
          return { ...pl, items: copy };
        });
        persistPlaylists(next);
        return next;
      });
    },
    [persistPlaylists]
  );

  const importLibraryData = useCallback(
    (payload: {
      likedItems: PlayableItem[];
      userPlaylists: UserPlaylist[];
      recentItems?: PlayableItem[];
      resumeItems?: ResumeEntry[];
    }) => {
      let likedAdded = 0;
      let playlistsAdded = 0;
      let recentAdded = 0;

      if (payload.likedItems.length > 0) {
        setLikedItems((prev) => {
          const existing = new Set(prev.map((x) => x.uid));
          const fresh = payload.likedItems.filter((x) => !existing.has(x.uid));
          likedAdded = fresh.length;
          if (fresh.length === 0) return prev;
          const next = [...fresh, ...prev];
          writeStoredList(STORAGE_LIKED, next);
          return next;
        });
      }

      if (payload.userPlaylists.length > 0) {
        setUserPlaylists((prev) => {
          const existingIds = new Set(prev.map((p) => p.id));
          const fresh = payload.userPlaylists.filter((p) => !existingIds.has(p.id));
          playlistsAdded = fresh.length;
          if (fresh.length === 0) return prev;
          const next = [...fresh, ...prev];
          persistPlaylists(next);
          return next;
        });
      }

      if (payload.recentItems && payload.recentItems.length > 0) {
        setRecentItems((prev) => {
          const existing = new Set(prev.map((x) => x.uid));
          const fresh = payload.recentItems!.filter((x) => !existing.has(x.uid));
          recentAdded = fresh.length;
          if (fresh.length === 0) return prev;
          const next = [...prev, ...fresh].slice(0, 30);
          writeStoredList(STORAGE_RECENT, next);
          return next;
        });
      }

      if (payload.resumeItems && payload.resumeItems.length > 0) {
        setResumeItems((prev) => {
          const map = new Map<string, ResumeEntry>();
          for (const e of [...prev, ...payload.resumeItems!]) {
            const existing = map.get(e.uid);
            if (!existing || (e.updatedAt || 0) > (existing.updatedAt || 0)) {
              map.set(e.uid, e);
            }
          }
          const next = Array.from(map.values())
            .sort((a, b) => (b.updatedAt || 0) - (a.updatedAt || 0))
            .slice(0, RESUME_MAX_ENTRIES);
          writeResumeEntries(next);
          return next;
        });
      }

      return { likedAdded, playlistsAdded, recentAdded };
    },
    [persistPlaylists]
  );

  // Wire HTMLAudioElement event listeners
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;

    const onTimeUpdate = () => {
      const cur = audio.currentTime || 0;
      const dur = Number.isFinite(audio.duration) && audio.duration > 0 ? audio.duration : 0;
      setCurrentTime(cur);
      if (dur > 0) setDuration(dur);

      const item = currentItemRef.current;
      if (item && (item.kind === 'podcast' || item.kind === 'audiobook')) {
        saveResumePosition(item, cur, dur, false);
      }
      if (item?.kind === 'ad' && item.telemetryToken && dur > 0) {
        const pct = (cur / dur) * 100;
        const marks: (25 | 50 | 75 | 100)[] = [25, 50, 75, 100];
        for (const q of marks) {
          if (pct >= q - 0.5 && !adQuartilesRef.current[q]) {
            adQuartilesRef.current[q] = true;
            reportAdQuartile(item.telemetryToken, q);
          }
        }
      }
    };

    const onLoadedMetadata = () => {
      if (Number.isFinite(audio.duration) && audio.duration > 0) {
        setDuration(audio.duration);
      }
      const pending = pendingResumeSeekRef.current;
      if (pending && pending.token === playTokenRef.current) {
        pendingResumeSeekRef.current = null;
        const maxSeek =
          Number.isFinite(audio.duration) && audio.duration > 15
            ? Math.max(0, audio.duration - RESUME_END_MARGIN_SECONDS)
            : pending.seconds;
        const target = Math.min(pending.seconds, maxSeek);
        if (target >= RESUME_MIN_SECONDS) {
          try {
            audio.currentTime = target;
            setCurrentTime(target);
          } catch {
            // ignore seek failures before buffer is ready
          }
        }
      }
    };

    const onPlaying = () => {
      if (isUnlockingRef.current) return;
      clearStallWatchdog();
      reconnectAttemptRef.current = 0;
      autoSkipCountRef.current = 0;
      setIsReconnecting(false);
      setIsPlaying(true);
      setIsBuffering(false);
      setErrorMessage(null);
      if (currentItemRef.current) {
        markStreamHealthy(currentItemRef.current.uid);
      }
    };

    const onPause = () => {
      if (isUnlockingRef.current) return;
      const item = currentItemRef.current;
      if (item && (item.kind === 'podcast' || item.kind === 'audiobook')) {
        const dur = Number.isFinite(audio.duration) && audio.duration > 0 ? audio.duration : 0;
        saveResumePosition(item, audio.currentTime || 0, dur, true);
      }
      setIsPlaying(false);
    };

    const onWaiting = () => {
      if (isUnlockingRef.current) return;
      setIsBuffering(true);
    };

    const onCanPlay = () => {
      if (isUnlockingRef.current) return;
      clearStallWatchdog();
      setIsBuffering(false);
    };

    const onEnded = () => {
      if (isUnlockingRef.current) return;
      const item = currentItemRef.current;
      if (item?.kind === 'ad') {
        reportAdComplete(item.telemetryToken, 100);
        markAdPlayed();
        // Never chain a second ad (voleh + commercial) back-to-back; always resume pending content
        resumePendingAfterAd();
        return;
      }
      if (item?.kind === 'live') {
        startPlayback(item);
        return;
      }
      if (item && (item.kind === 'podcast' || item.kind === 'audiobook')) {
        clearResumeItem(item.uid);
      }
      if (sleepAtEndRef.current) {
        setSleepAtEndOfTrackState(false);
        setIsPlaying(false);
        showStreamNotice('تایمر خواب فعال شد و پخش متوقف گردید.', 3500);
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
      if (isUnlockingRef.current) return;
      clearStallWatchdog();
      const nextIdx = candidateIdxRef.current + 1;
      if (nextIdx < candidatesRef.current.length) {
        candidateIdxRef.current = nextIdx;
        audio.muted = isMuted;
        audio.volume = isMuted ? 0 : volume;
        audio.src = candidatesRef.current[nextIdx];
        audio.play().catch(() => {});
      } else if (currentItemRef.current?.kind === 'ad') {
        // Never leave player stuck if an ad creative URL fails
        resumePendingAfterAd();
      } else if (currentItemRef.current && handleStreamFailureRef.current) {
        handleStreamFailureRef.current(
          currentItemRef.current,
          'امکان پخش این استریم در حال حاضر وجود ندارد.'
        );
      } else {
        setIsReconnecting(false);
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
      clearStallWatchdog();
      clearReconnectTimer();
      if (noticeTimerRef.current !== null) {
        window.clearTimeout(noticeTimerRef.current);
        noticeTimerRef.current = null;
      }
      destroyHls();
      audio.removeEventListener('timeupdate', onTimeUpdate);
      audio.removeEventListener('loadedmetadata', onLoadedMetadata);
      audio.removeEventListener('playing', onPlaying);
      audio.removeEventListener('pause', onPause);
      audio.removeEventListener('waiting', onWaiting);
      audio.removeEventListener('canplay', onCanPlay);
      audio.removeEventListener('ended', onEnded);
      audio.removeEventListener('error', onError);
    };
  }, [
    clearReconnectTimer,
    clearResumeItem,
    clearStallWatchdog,
    destroyHls,
    isMuted,
    markAdPlayed,
    markStreamHealthy,
    nextTrack,
    resumePendingAfterAd,
    saveResumePosition,
    showStreamNotice,
    startPlayback,
    volume,
  ]);

  // Live channel Now-Playing metadata polling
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
        // Keep current metadata silently
      }
    }, 25_000);

    return () => window.clearInterval(timer);
  }, [currentItem?.uid, currentItem?.channelSlug, currentItem?.kind, isPlaying]);

  // Live channel mid-roll ad break scheduler & ad safety watchdog
  useEffect(() => {
    clearAdTimers();
    if (!currentItem) return;

    if (currentItem.kind === 'ad') {
      // Safety unlock if an ad stalls past 90s
      adUnlockTimerRef.current = window.setTimeout(() => {
        if (currentItemRef.current?.kind === 'ad') {
          resumePendingAfterAd();
        }
      }, 90_000);
      return () => clearAdTimers();
    }

    const mins = Number(adPolicy?.live_break_minutes || 0);
    if (
      currentItem.kind === 'live' &&
      isPlaying &&
      adPolicy?.enabled &&
      !adPolicy.ads_disabled &&
      mins > 0 &&
      currentItem.channelSlug
    ) {
      const slug = currentItem.channelSlug;
      const liveSnapshot = currentItem;
      liveBreakTimerRef.current = window.setTimeout(() => {
        void tryInsertAdBreakThen(
          slug,
          { type: 'live', item: liveSnapshot },
          () => {},
          false
        );
      }, mins * 60_000);
    }

    return () => clearAdTimers();
  }, [
    adPolicy,
    clearAdTimers,
    currentItem?.uid,
    currentItem?.kind,
    currentItem?.channelSlug,
    isPlaying,
    resumePendingAfterAd,
    tryInsertAdBreakThen,
  ]);

  // Auto-fetch missing lyrics / artist metadata for tracks (e.g., opened from playlists or albums)
  useEffect(() => {
    if (!currentItem || currentItem.kind !== 'track' || currentItem.lyrics) {
      setLyricsLoading(false);
      return;
    }

    let active = true;
    const targetUid = currentItem.uid;
    setLyricsLoading(true);

    fetchTrackLyricsFallback(currentItem)
      .then((found) => {
        if (!active || !found) return;
        setCurrentItem((prev) => {
          if (!prev || prev.uid !== targetUid) return prev;
          return {
            ...prev,
            lyrics: found.lyrics ?? prev.lyrics ?? null,
            artistSlug: prev.artistSlug || found.artistSlug || null,
            artists: prev.artists || found.artists,
          };
        });
        setQueue((prev) =>
          prev.map((q) =>
            q.uid === targetUid
              ? {
                  ...q,
                  lyrics: found.lyrics ?? q.lyrics ?? null,
                  artistSlug: q.artistSlug || found.artistSlug || null,
                  artists: q.artists || found.artists,
                }
              : q
          )
        );
      })
      .finally(() => {
        if (active) setLyricsLoading(false);
      });

    return () => {
      active = false;
    };
  }, [currentItem?.uid]);

  // High-frequency time sync (10fps) while playing so LRC lyrics highlight tightly on the beat
  useEffect(() => {
    if (!isPlaying || !currentItem || currentItem.kind === 'live') return;
    const id = window.setInterval(() => {
      const audio = audioRef.current;
      if (audio && !audio.paused) {
        setCurrentTime(audio.currentTime || 0);
      }
    }, 100);
    return () => window.clearInterval(id);
  }, [isPlaying, currentItem?.uid, currentItem?.kind]);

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

  // Persist last active item & queue so refreshing the page restores the mini-player ready to resume
  useEffect(() => {
    if (!currentItem || currentItem.kind === 'ad') return;
    writeLastSession({ currentItem, queue, currentIndex });
  }, [currentItem, queue, currentIndex]);

  // Desktop keyboard shortcuts (Space: play/pause, Arrows: seek ±10s, M: mute)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      if (target) {
        const tag = target.tagName;
        if (
          tag === 'INPUT' ||
          tag === 'TEXTAREA' ||
          tag === 'SELECT' ||
          target.isContentEditable
        ) {
          return;
        }
      }
      if (e.ctrlKey || e.metaKey || e.altKey) return;
      const item = currentItemRef.current;
      if (!item || item.kind === 'ad') return;

      if (e.code === 'Space') {
        e.preventDefault();
        togglePlay();
      } else if (e.code === 'ArrowRight' && item.kind !== 'live') {
        e.preventDefault();
        skipBy(10);
      } else if (e.code === 'ArrowLeft' && item.kind !== 'live') {
        e.preventDefault();
        skipBy(-10);
      } else if (e.code === 'KeyM') {
        toggleMute();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [skipBy, toggleMute, togglePlay]);

  // OS Media Session API (Bluetooth AVRCP, Car Stereos, Headphones & Lock Screen)
  useEffect(() => {
    if (!('mediaSession' in navigator) || !currentItem) return;

    const artUrl = currentItem.coverUrl || `${window.location.origin}${FALLBACK_ARTWORK}`;
    const displayArtist =
      currentItem.kind === 'podcast' || currentItem.kind === 'audiobook'
        ? currentItem.channelName || currentItem.subtitle || currentItem.artist
        : currentItem.artist;
    const albumLabel = currentItem.channelName
      ? `${currentItem.channelName} · radiosali`
      : 'radiosali';
    const artType = artUrl.toLowerCase().endsWith('.png')
      ? 'image/png'
      : artUrl.toLowerCase().endsWith('.webp')
      ? 'image/webp'
      : artUrl.toLowerCase().endsWith('.svg')
      ? 'image/svg+xml'
      : 'image/jpeg';

    try {
      navigator.mediaSession.metadata = new MediaMetadata({
        title: currentItem.title,
        artist: displayArtist,
        album: albumLabel,
        artwork: [
          { src: artUrl, sizes: '96x96', type: artType },
          { src: artUrl, sizes: '128x128', type: artType },
          { src: artUrl, sizes: '192x192', type: artType },
          { src: artUrl, sizes: '256x256', type: artType },
          { src: artUrl, sizes: '512x512', type: artType },
        ],
      });
    } catch {
      // ignore if MediaMetadata constructor fails
    }

    navigator.mediaSession.playbackState = isPlaying ? 'playing' : 'paused';

    if (
      currentItem.kind !== 'live' &&
      typeof navigator.mediaSession.setPositionState === 'function' &&
      Number.isFinite(duration) &&
      duration > 0
    ) {
      try {
        navigator.mediaSession.setPositionState({
          duration,
          playbackRate: playbackRate || 1,
          position: Math.max(0, Math.min(currentTime, duration)),
        });
      } catch {
        // ignore invalid position state
      }
    }

    const setHandler = (action: MediaSessionAction, fn: MediaSessionActionHandler | null) => {
      try {
        navigator.mediaSession.setActionHandler(action, fn);
      } catch {
        // ignore unsupported
      }
    };

    const handleStop = () => {
      const audio = audioRef.current;
      if (audio) {
        audio.pause();
        if (currentItem.kind !== 'live') {
          try {
            audio.currentTime = 0;
          } catch {
            // ignore
          }
        }
      }
      setIsPlaying(false);
    };

    setHandler('play', () => {
      if (!isPlaying) togglePlay();
    });
    setHandler('pause', () => {
      if (isPlaying) togglePlay();
    });
    setHandler('stop', handleStop);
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
  }, [currentItem, isPlaying, duration, currentTime, playbackRate, nextTrack, prevTrack, seek, skipBy, togglePlay]);

  const value = useMemo<PlayerContextValue>(
    () => ({
      currentItem,
      queue,
      currentIndex,
      isPlaying,
      isBuffering,
      isReconnecting,
      errorMessage,
      streamNotice,
      deadStreamIds,
      currentTime,
      duration,
      volume,
      isMuted,
      playbackRate,
      shuffle,
      repeatMode,
      sleepSecondsLeft,
      sleepAtEndOfTrack,
      likedItems,
      recentItems,
      resumeItems,
      recentPlaylistSlugs,
      downloads,
      userPlaylists,
      playlistPickerItem,
      isNowPlayingOpen,
      lyricsLoading,
      adPolicy,
      isAdLocked: currentItem?.kind === 'ad',
      requestedArtist,
      setIsNowPlayingOpen,
      setPlaylistPickerItem,
      setDefaultPolicySlug,
      openArtistProfile,
      clearRequestedArtist,
      playItem,
      playShuffled,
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
      playNext,
      moveQueueItem,
      clearQueue,
      removeFromQueue,
      setSleepTimer,
      setSleepAtEndOfTrack,
      toggleLike,
      isLiked,
      clearRecent,
      getResumePosition,
      clearResumeItem,
      recordRecentPlaylist,
      clearError,
      clearStreamNotice,
      retryCurrent,
      downloadItem,
      cancelDownload,
      removeDownload,
      clearAllDownloads,
      getDownloadRecord,
      createUserPlaylist,
      renameUserPlaylist,
      deleteUserPlaylist,
      addTrackToUserPlaylist,
      removeTrackFromUserPlaylist,
      moveTrackInUserPlaylist,
      importLibraryData,
    }),
    [
      currentItem,
      queue,
      currentIndex,
      isPlaying,
      isBuffering,
      isReconnecting,
      errorMessage,
      streamNotice,
      deadStreamIds,
      currentTime,
      duration,
      volume,
      isMuted,
      playbackRate,
      shuffle,
      repeatMode,
      sleepSecondsLeft,
      sleepAtEndOfTrack,
      likedItems,
      recentItems,
      resumeItems,
      recentPlaylistSlugs,
      downloads,
      userPlaylists,
      playlistPickerItem,
      isNowPlayingOpen,
      lyricsLoading,
      adPolicy,
      requestedArtist,
      setDefaultPolicySlug,
      openArtistProfile,
      clearRequestedArtist,
      playItem,
      playShuffled,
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
      playNext,
      moveQueueItem,
      clearQueue,
      removeFromQueue,
      setSleepTimer,
      setSleepAtEndOfTrack,
      toggleLike,
      isLiked,
      clearRecent,
      getResumePosition,
      clearResumeItem,
      recordRecentPlaylist,
      clearError,
      clearStreamNotice,
      retryCurrent,
      downloadItem,
      cancelDownload,
      removeDownload,
      clearAllDownloads,
      getDownloadRecord,
      createUserPlaylist,
      renameUserPlaylist,
      deleteUserPlaylist,
      addTrackToUserPlaylist,
      removeTrackFromUserPlaylist,
      moveTrackInUserPlaylist,
      importLibraryData,
    ]
  );

  return <PlayerContext.Provider value={value}>{children}</PlayerContext.Provider>;
};

export function usePlayer() {
  const ctx = useContext(PlayerContext);
  if (!ctx) throw new Error('usePlayer must be used within PlayerProvider');
  return ctx;
}
