import type {
  BannerSlotId,
  CentralBannerSlot,
  RadioAlbum,
  RadioArtist,
  RadioAudiobook,
  RadioChannel,
  RadioGenre,
  RadioPodcast,
  RadioTrack,
} from '../types/radio';

const CATALOG_CACHE_KEY = 'radiosali_catalog_cache_v1';
const CACHE_SCHEMA_VERSION = 1;

export interface CachedCatalogSnapshot {
  version: number;
  savedAt: number;
  liveChannels: RadioChannel[];
  playlists: RadioChannel[];
  featuredTracks: RadioTrack[];
  recentTracks: RadioTrack[];
  popularTracks: RadioTrack[];
  albums: RadioAlbum[];
  artists: RadioArtist[];
  artistsTotal: number;
  genres: RadioGenre[];
  podcasts: RadioPodcast[];
  podcastsTotal: number;
  audiobooks: RadioAudiobook[];
  audiobooksTotal: number;
  bannerSlots: Partial<Record<BannerSlotId, CentralBannerSlot>>;
}

export function loadCatalogCache(): CachedCatalogSnapshot | null {
  try {
    const raw = localStorage.getItem(CATALOG_CACHE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<CachedCatalogSnapshot>;
    if (!parsed || parsed.version !== CACHE_SCHEMA_VERSION) return null;
    const hasCore =
      (Array.isArray(parsed.playlists) && parsed.playlists.length > 0) ||
      (Array.isArray(parsed.liveChannels) && parsed.liveChannels.length > 0) ||
      (Array.isArray(parsed.popularTracks) && parsed.popularTracks.length > 0);
    if (!hasCore) return null;

    return {
      version: CACHE_SCHEMA_VERSION,
      savedAt: typeof parsed.savedAt === 'number' ? parsed.savedAt : Date.now(),
      liveChannels: Array.isArray(parsed.liveChannels) ? parsed.liveChannels : [],
      playlists: Array.isArray(parsed.playlists) ? parsed.playlists : [],
      featuredTracks: Array.isArray(parsed.featuredTracks) ? parsed.featuredTracks : [],
      recentTracks: Array.isArray(parsed.recentTracks) ? parsed.recentTracks : [],
      popularTracks: Array.isArray(parsed.popularTracks) ? parsed.popularTracks : [],
      albums: Array.isArray(parsed.albums) ? parsed.albums : [],
      artists: Array.isArray(parsed.artists) ? parsed.artists : [],
      artistsTotal: typeof parsed.artistsTotal === 'number' ? parsed.artistsTotal : 0,
      genres: Array.isArray(parsed.genres) ? parsed.genres : [],
      podcasts: Array.isArray(parsed.podcasts) ? parsed.podcasts : [],
      podcastsTotal: typeof parsed.podcastsTotal === 'number' ? parsed.podcastsTotal : 0,
      audiobooks: Array.isArray(parsed.audiobooks) ? parsed.audiobooks : [],
      audiobooksTotal: typeof parsed.audiobooksTotal === 'number' ? parsed.audiobooksTotal : 0,
      bannerSlots:
        parsed.bannerSlots && typeof parsed.bannerSlots === 'object' ? parsed.bannerSlots : {},
    };
  } catch {
    return null;
  }
}

export function saveCatalogCache(snapshot: Omit<CachedCatalogSnapshot, 'version' | 'savedAt'>): void {
  try {
    const payload: CachedCatalogSnapshot = {
      version: CACHE_SCHEMA_VERSION,
      savedAt: Date.now(),
      ...snapshot,
      // Keep localStorage payload compact while retaining full Home carousels
      popularTracks: snapshot.popularTracks.slice(0, 40),
      albums: snapshot.albums.slice(0, 30),
      genres: snapshot.genres.slice(0, 60),
    };
    localStorage.setItem(CATALOG_CACHE_KEY, JSON.stringify(payload));
  } catch {
    // Ignore quota or private browsing storage failures
  }
}
