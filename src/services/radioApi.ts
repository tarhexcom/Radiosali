import type {
  PlayableItem,
  RadioArtist,
  RadioArtistDetail,
  RadioAudiobook,
  RadioAudiobookChapter,
  RadioAudiobookDetail,
  RadioChannel,
  RadioGenre,
  RadioPodcast,
  RadioPodcastDetail,
  RadioPodcastEpisode,
  RadioTrack,
  SearchResults,
} from '../types/radio';

export const API_BASE = 'https://radio.salehbazar.com/public/api/v1';
export const FALLBACK_ARTWORK = '/src/assets/images/radio_fallback_art_1796669742383.jpg';

const cache = new Map<string, { ts: number; data: unknown }>();
const CACHE_TTL_MS = 60_000;

async function apiGet<T>(path: string, useCache = true): Promise<T> {
  const url = `${API_BASE}${path}`;
  if (useCache) {
    const hit = cache.get(url);
    if (hit && Date.now() - hit.ts < CACHE_TTL_MS) {
      return hit.data as T;
    }
  }

  const res = await fetch(url, {
    headers: { Accept: 'application/json' },
  });

  if (!res.ok) {
    throw new Error(`خطا در ارتباط با سرور رادیو (${res.status})`);
  }

  const json = (await res.json()) as T;
  if (useCache) {
    cache.set(url, { ts: Date.now(), data: json });
  }
  return json;
}

function preferHttps(url: string | null | undefined): string {
  if (!url) return '';
  return url.replace(/^http:\/\//i, 'https://');
}

export function trackToPlayable(track: RadioTrack): PlayableItem {
  return {
    uid: `track:${track.id}`,
    id: track.id,
    kind: 'track',
    title: track.title || 'بدون عنوان',
    artist: track.artist || 'هنرمند ناشناس',
    artistSlug: track.artist_slug ?? null,
    subtitle: track.album ?? null,
    coverUrl: track.cover_url ? preferHttps(track.cover_url) : null,
    url: preferHttps(track.url),
    directUrl: track.direct_url ? preferHttps(track.direct_url) : null,
    mirrors: Array.isArray(track.mirrors) ? track.mirrors.map(preferHttps).filter(Boolean) : [],
    durationSeconds: track.duration_seconds ?? null,
    lyrics: track.lyrics ?? null,
  };
}

export function episodeToPlayable(
  ep: RadioPodcastEpisode,
  fallbackShow?: RadioPodcast
): PlayableItem {
  return {
    uid: `podcast:${ep.id}`,
    id: ep.id,
    kind: 'podcast',
    title: ep.title || 'اپیزود پادکست',
    artist: ep.show_title || ep.artist || fallbackShow?.title || 'پادکست رادیوسالی',
    subtitle: fallbackShow?.author_name ?? null,
    coverUrl: preferHttps(ep.cover_url || ep.image || fallbackShow?.cover_url || fallbackShow?.image) || null,
    url: preferHttps(ep.url),
    directUrl: ep.direct_url ? preferHttps(ep.direct_url) : null,
    durationSeconds: ep.duration_seconds ?? null,
    description: ep.description ?? null,
  };
}

export function chapterToPlayable(
  ch: RadioAudiobookChapter,
  fallbackBook?: RadioAudiobook
): PlayableItem {
  return {
    uid: `audiobook:${ch.id}`,
    id: ch.id,
    kind: 'audiobook',
    title: ch.title?.replace(/\.mp3$/i, '') || 'فصل کتاب صوتی',
    artist: ch.book_title || fallbackBook?.title || 'کتاب صوتی',
    subtitle: fallbackBook?.author_name || ch.artist || null,
    coverUrl: preferHttps(ch.cover_url || ch.image || fallbackBook?.cover_url || fallbackBook?.image) || null,
    url: preferHttps(ch.url),
    directUrl: ch.direct_url ? preferHttps(ch.direct_url) : null,
    durationSeconds: ch.duration_seconds ?? null,
    description: ch.description ?? null,
  };
}

export async function fetchLiveChannels(): Promise<RadioChannel[]> {
  const res = await apiGet<{ data: RadioChannel[] }>('/channels?mode=live&sort=popular');
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchPlaylists(): Promise<RadioChannel[]> {
  const res = await apiGet<{ data: RadioChannel[] }>(
    '/channels?mode=playlist&roots_only=1&sort=popular'
  );
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchChannelNow(slug: string): Promise<{
  channel: { name: string; slug: string; style?: string | null; mode: string };
  playable: PlayableItem;
}> {
  const res = await apiGet<{
    channel: { name: string; slug: string; style?: string | null; mode: string };
    item?: {
      id: number | string;
      title?: string;
      artist?: string;
      artist_slug?: string | null;
      cover_url?: string | null;
      url?: string;
      direct_url?: string | null;
      mirrors?: string[];
      meta?: {
        now_playing_title?: string;
        now_playing_artist?: string;
        cover_url?: string;
        title_fa?: string;
        description?: string;
      };
    };
  }>(`/channels/${encodeURIComponent(slug)}/now`, false);

  const item = res.item;
  if (!item || (!item.url && !item.direct_url)) {
    throw new Error('استریم زنده این کانال در حال حاضر در دسترس نیست.');
  }

  const nowTitle = item.meta?.now_playing_title || item.title || res.channel?.name || 'پخش زنده';
  const nowArtist = item.meta?.now_playing_artist || item.artist || res.channel?.name || 'رادیو صالح‌بازار';

  const playable: PlayableItem = {
    uid: `live:${slug}`,
    id: item.id,
    kind: 'live',
    title: nowTitle,
    artist: nowArtist,
    artistSlug: item.artist_slug ?? null,
    subtitle: res.channel?.name ?? null,
    coverUrl: preferHttps(item.cover_url || item.meta?.cover_url) || null,
    url: preferHttps(item.url || item.direct_url),
    directUrl: item.direct_url ? preferHttps(item.direct_url) : null,
    mirrors: Array.isArray(item.mirrors) ? item.mirrors.map(preferHttps).filter(Boolean) : [],
    durationSeconds: null,
    channelSlug: res.channel?.slug || slug,
    channelName: res.channel?.name || item.meta?.title_fa || slug,
    style: res.channel?.style ?? null,
    description: item.meta?.description ?? null,
  };

  return { channel: res.channel, playable };
}

export async function fetchPlaylistDetail(slug: string): Promise<{
  channel: RadioChannel;
  tracks: RadioTrack[];
}> {
  const res = await apiGet<{
    data: {
      channel: RadioChannel;
      tracks?: RadioTrack[];
    };
  }>(`/channels/${encodeURIComponent(slug)}/tracks`);
  return {
    channel: res.data.channel,
    tracks: Array.isArray(res.data.tracks) ? res.data.tracks : [],
  };
}

export async function fetchPopularTracks(limit = 20): Promise<RadioTrack[]> {
  const res = await apiGet<{ data: RadioTrack[] }>(`/tracks/popular?limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchRecentTracks(limit = 16): Promise<RadioTrack[]> {
  const res = await apiGet<{ data: RadioTrack[] }>(`/tracks/recent?limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchFeaturedTracks(limit = 12): Promise<RadioTrack[]> {
  const res = await apiGet<{ data: RadioTrack[] }>(`/home/featured?limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchArtists(limit = 20): Promise<RadioArtist[]> {
  const res = await apiGet<{ data: RadioArtist[] }>(`/artists?sort=home&limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchArtistDetail(slug: string): Promise<RadioArtistDetail> {
  const res = await apiGet<{ data: RadioArtistDetail }>(`/artists/${encodeURIComponent(slug)}`);
  return res.data;
}

export async function fetchGenres(limit = 32): Promise<RadioGenre[]> {
  const res = await apiGet<{ data: RadioGenre[] }>(`/genres?limit=${limit}`);
  const list = Array.isArray(res.data) ? res.data : [];
  // Filter out internal metadata tags like "lang:fa"
  return list.filter((g) => !g.name.toLowerCase().startsWith('lang:'));
}

export async function fetchGenreDetail(slug: string): Promise<{
  name: string;
  slug: string;
  tracks_count: number;
  tracks: RadioTrack[];
}> {
  const res = await apiGet<{
    data: {
      name: string;
      slug: string;
      tracks_count: number;
      tracks: RadioTrack[];
    };
  }>(`/genres/${encodeURIComponent(slug)}`);
  return res.data;
}

export async function fetchPodcasts(limit = 24): Promise<RadioPodcast[]> {
  const res = await apiGet<{ data: RadioPodcast[] }>(`/podcasts?home=1&limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchPodcastDetail(slug: string): Promise<RadioPodcastDetail> {
  const res = await apiGet<RadioPodcastDetail | { data: RadioPodcastDetail }>(
    `/podcasts/${encodeURIComponent(slug)}`
  );
  return 'data' in res && res.data ? res.data : (res as RadioPodcastDetail);
}

export async function fetchAudiobooks(limit = 24): Promise<RadioAudiobook[]> {
  const res = await apiGet<{ data: RadioAudiobook[] }>(`/audiobooks?home=1&limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchAudiobookDetail(slug: string): Promise<RadioAudiobookDetail> {
  const res = await apiGet<RadioAudiobookDetail | { data: RadioAudiobookDetail }>(
    `/audiobooks/${encodeURIComponent(slug)}`
  );
  return 'data' in res && res.data ? res.data : (res as RadioAudiobookDetail);
}

export async function searchRadio(query: string): Promise<SearchResults> {
  const res = await apiGet<{ data: SearchResults }>(
    `/search?q=${encodeURIComponent(query.trim())}`,
    false
  );
  return res.data;
}
