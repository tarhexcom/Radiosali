import type {
  ArtistFacets,
  CentralAdPolicy,
  PlayableItem,
  RadioAlbum,
  RadioAlbumDetail,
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
const CACHE_TTL_MS = 90_000;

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
  const extended = track as RadioTrack & { artists?: { name: string; slug: string }[] };
  const artistsList = Array.isArray(extended.artists)
    ? extended.artists
        .filter((a) => a && a.name && a.slug)
        .map((a) => ({ name: a.name, slug: a.slug }))
    : undefined;

  return {
    uid: `track:${track.id}`,
    id: track.id,
    kind: 'track',
    title: track.title || 'بدون عنوان',
    artist: track.artist || 'هنرمند ناشناس',
    artistSlug: track.artist_slug || artistsList?.[0]?.slug || null,
    artists: artistsList && artistsList.length > 0 ? artistsList : undefined,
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
    coverUrl:
      preferHttps(ep.cover_url || ep.image || fallbackShow?.cover_url || fallbackShow?.image) ||
      null,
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
    coverUrl:
      preferHttps(ch.cover_url || ch.image || fallbackBook?.cover_url || fallbackBook?.image) ||
      null,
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

export async function fetchPlaylists(rootsOnly = false): Promise<RadioChannel[]> {
  const path = rootsOnly
    ? '/channels?mode=playlist&roots_only=1&sort=popular'
    : '/channels?mode=playlist&sort=popular';
  const res = await apiGet<{ data: RadioChannel[] }>(path);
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
        stream_url?: string;
        title_fa?: string;
        description?: string;
      };
    };
  }>(`/channels/${encodeURIComponent(slug)}/now`, false);

  const item = res.item;
  if (!item || (!item.url && !item.direct_url && !item.meta?.stream_url)) {
    throw new Error('استریم زنده این کانال در حال حاضر در دسترس نیست.');
  }

  const nowTitle = item.meta?.now_playing_title || item.title || res.channel?.name || 'پخش زنده';
  const nowArtist =
    item.meta?.now_playing_artist || item.artist || res.channel?.name || 'radiosali';
  const resolvedDirect = item.direct_url || item.meta?.stream_url || null;

  const playable: PlayableItem = {
    uid: `live:${slug}`,
    id: item.id,
    kind: 'live',
    title: nowTitle,
    artist: nowArtist,
    artistSlug: item.artist_slug ?? null,
    subtitle: res.channel?.name ?? null,
    coverUrl: preferHttps(item.cover_url || item.meta?.cover_url) || null,
    url: preferHttps(item.url || resolvedDirect),
    directUrl: resolvedDirect ? preferHttps(resolvedDirect) : null,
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
  children: RadioChannel[];
  tracks: RadioTrack[];
}> {
  const encoded = encodeURIComponent(slug);
  const [detailRes, tracksRes] = await Promise.all([
    apiGet<RadioChannel | { data: RadioChannel }>(`/channels/${encoded}`).catch(() => null),
    apiGet<{
      data: {
        channel: RadioChannel;
        tracks?: RadioTrack[];
      };
    }>(`/channels/${encoded}/tracks`).catch(() => null),
  ]);

  const rawData =
    detailRes && typeof detailRes === 'object' && 'data' in detailRes && detailRes.data
      ? (detailRes.data as RadioChannel & { channel?: RadioChannel; children?: RadioChannel[] })
      : (detailRes as (RadioChannel & { channel?: RadioChannel; children?: RadioChannel[] }) | null);
  const detailChannel = rawData?.channel && typeof rawData.channel === 'object'
    ? ({ ...rawData, ...rawData.channel } as RadioChannel)
    : (rawData as RadioChannel | null);
  const tracksChannel = tracksRes?.data?.channel ?? null;

  const channel = {
    ...(tracksChannel || {}),
    ...(detailChannel || {}),
  } as RadioChannel;

  if (!channel || !channel.slug) {
    throw new Error('اطلاعات این پلی‌لیست در دسترس نیست.');
  }

  const children = Array.isArray(detailChannel?.children)
    ? detailChannel.children
    : Array.isArray(rawData?.children)
    ? rawData.children
    : [];
  const tracks = Array.isArray(tracksRes?.data?.tracks) ? tracksRes.data.tracks : [];

  return {
    channel,
    children,
    tracks,
  };
}

export async function fetchPopularTracks(limit = 60): Promise<RadioTrack[]> {
  const res = await apiGet<{ data: RadioTrack[] }>(`/tracks/popular?limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchRecentTracks(limit = 60): Promise<RadioTrack[]> {
  const res = await apiGet<{ data: RadioTrack[] }>(`/tracks/recent?limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchFeaturedTracks(limit = 30): Promise<RadioTrack[]> {
  const res = await apiGet<{ data: RadioTrack[] }>(`/home/featured?limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchRecommendedTracks(limit = 30): Promise<RadioTrack[]> {
  const res = await apiGet<{ data: RadioTrack[] }>(`/tracks/recommended?limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchAlbums(limit = 60, q = ''): Promise<RadioAlbum[]> {
  const params = new URLSearchParams({ limit: String(limit) });
  if (q.trim()) params.set('q', q.trim());
  const res = await apiGet<{ data: RadioAlbum[] }>(`/albums?${params.toString()}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchAlbumDetail(slug: string): Promise<RadioAlbumDetail> {
  const res = await apiGet<{ data: RadioAlbumDetail }>(`/albums/${encodeURIComponent(slug)}`);
  return res.data;
}

export async function fetchArtists(limit = 24): Promise<RadioArtist[]> {
  const res = await apiGet<{ data: RadioArtist[] }>(`/artists?sort=home&limit=${limit}`);
  return Array.isArray(res.data) ? res.data : [];
}

export async function fetchArtistsPage(opts: {
  page?: number;
  perPage?: number;
  sort?: string;
  q?: string;
  genre?: string;
}): Promise<{
  data: RadioArtist[];
  total: number;
  page: number;
  hasMore: boolean;
}> {
  const params = new URLSearchParams({
    paginated: '1',
    page: String(opts.page ?? 1),
    per_page: String(opts.perPage ?? 30),
    sort: opts.sort || 'popular',
  });
  if (opts.q?.trim()) params.set('q', opts.q.trim());
  if (opts.genre?.trim()) params.set('genre', opts.genre.trim());

  const res = await apiGet<{
    data: RadioArtist[];
    meta?: { total?: number; page?: number; per_page?: number; has_more?: boolean };
  }>(`/artists?${params.toString()}`);

  const list = Array.isArray(res.data) ? res.data : [];
  return {
    data: list,
    total: res.meta?.total ?? list.length,
    page: res.meta?.page ?? (opts.page ?? 1),
    hasMore: Boolean(res.meta?.has_more),
  };
}

export async function fetchArtistFacets(): Promise<ArtistFacets> {
  const res = await apiGet<{ data: ArtistFacets }>('/artists/facets');
  return res.data;
}

export async function fetchArtistDetail(slug: string): Promise<RadioArtistDetail> {
  const res = await apiGet<{ data: RadioArtistDetail }>(`/artists/${encodeURIComponent(slug)}`);
  return res.data;
}

export async function fetchArtistTracksPage(
  slug: string,
  page = 1,
  perPage = 50
): Promise<{ tracks: RadioTrack[]; hasMore: boolean; total: number }> {
  const res = await apiGet<{
    data?: { tracks?: RadioTrack[]; meta?: { has_more?: boolean; total?: number } };
    tracks?: RadioTrack[];
    meta?: { has_more?: boolean; total?: number };
  }>(`/artists/${encodeURIComponent(slug)}/tracks?sort=popular&page=${page}&per_page=${perPage}`);

  const body = res.data ?? res;
  const tracks = Array.isArray(body.tracks) ? body.tracks : [];
  return {
    tracks,
    hasMore: Boolean(body.meta?.has_more),
    total: body.meta?.total ?? tracks.length,
  };
}

export async function fetchGenres(limit = 80): Promise<RadioGenre[]> {
  const res = await apiGet<{ data: RadioGenre[] }>(`/genres?limit=${limit}`);
  const list = Array.isArray(res.data) ? res.data : [];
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

export async function fetchPodcastsPage(
  page = 1,
  perPage = 40
): Promise<{
  data: RadioPodcast[];
  page: number;
  total: number;
  hasNextPage: boolean;
}> {
  const res = await apiGet<{
    data: RadioPodcast[];
    page?: number;
    per_page?: number;
    total?: number;
    has_next_page?: boolean;
  }>(`/podcasts?page=${page}&per_page=${perPage}`);
  const list = Array.isArray(res.data) ? res.data : [];
  return {
    data: list,
    page: res.page ?? page,
    total: res.total ?? list.length,
    hasNextPage: Boolean(res.has_next_page),
  };
}

export async function fetchAllPodcasts(): Promise<{ items: RadioPodcast[]; total: number }> {
  const first = await fetchPodcastsPage(1, 40);
  if (!first.hasNextPage) return { items: first.data, total: first.total };
  const totalPages = Math.ceil(first.total / 40);
  const restPages = Array.from({ length: Math.max(0, totalPages - 1) }, (_, i) => i + 2);
  const rest = await Promise.all(restPages.map((p) => fetchPodcastsPage(p, 40)));
  const merged = [...first.data, ...rest.flatMap((r) => r.data)];
  return { items: merged, total: first.total };
}

export async function fetchPodcastDetail(slug: string): Promise<RadioPodcastDetail> {
  const res = await apiGet<RadioPodcastDetail | { data: RadioPodcastDetail }>(
    `/podcasts/${encodeURIComponent(slug)}`
  );
  return 'data' in res && res.data ? res.data : (res as RadioPodcastDetail);
}

export async function fetchAudiobooksPage(
  page = 1,
  perPage = 40
): Promise<{
  data: RadioAudiobook[];
  page: number;
  total: number;
  hasNextPage: boolean;
}> {
  const res = await apiGet<{
    data: RadioAudiobook[];
    page?: number;
    per_page?: number;
    total?: number;
    has_next_page?: boolean;
  }>(`/audiobooks?page=${page}&per_page=${perPage}`);
  const list = Array.isArray(res.data) ? res.data : [];
  return {
    data: list,
    page: res.page ?? page,
    total: res.total ?? list.length,
    hasNextPage: Boolean(res.has_next_page),
  };
}

export async function fetchAllAudiobooks(): Promise<{ items: RadioAudiobook[]; total: number }> {
  const first = await fetchAudiobooksPage(1, 40);
  if (!first.hasNextPage) return { items: first.data, total: first.total };
  const totalPages = Math.ceil(first.total / 40);
  const restPages = Array.from({ length: Math.max(0, totalPages - 1) }, (_, i) => i + 2);
  const rest = await Promise.all(restPages.map((p) => fetchAudiobooksPage(p, 40)));
  const merged = [...first.data, ...rest.flatMap((r) => r.data)];
  return { items: merged, total: first.total };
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

export async function fetchTrackLyricsFallback(item: PlayableItem): Promise<{
  lyrics: string | null;
  artistSlug?: string | null;
  artists?: { name: string; slug: string }[];
} | null> {
  if (item.kind !== 'track') return null;

  const queries = [item.title, `${item.title} ${item.artist}`]
    .map((q) => q.trim())
    .filter(Boolean);

  for (const q of queries) {
    try {
      const res = await apiGet<{ data: SearchResults }>(
        `/search?q=${encodeURIComponent(q)}`,
        true
      );
      const tracks = res.data?.tracks ?? [];
      const exactId = tracks.find((t) => String(t.id) === String(item.id));
      const matched =
        exactId ||
        tracks.find(
          (t) =>
            t.title?.trim().toLowerCase() === item.title.trim().toLowerCase() &&
            t.artist?.trim().toLowerCase() === item.artist.trim().toLowerCase()
        );

      if (matched) {
        const ext = matched as RadioTrack & { artists?: { name: string; slug: string }[] };
        const artistsList = Array.isArray(ext.artists)
          ? ext.artists
              .filter((a) => a && a.name && a.slug)
              .map((a) => ({ name: a.name, slug: a.slug }))
          : undefined;

        if (matched.lyrics || matched.artist_slug || (artistsList && artistsList.length > 0)) {
          return {
            lyrics: matched.lyrics ?? null,
            artistSlug: matched.artist_slug || artistsList?.[0]?.slug || null,
            artists: artistsList,
          };
        }
      }
    } catch {
      // try next query
    }
  }

  // Fallback via artist tracks if artistSlug exists
  if (item.artistSlug) {
    try {
      const detail = await fetchArtistDetail(item.artistSlug);
      const found = detail.tracks?.find((t) => String(t.id) === String(item.id));
      if (found?.lyrics) {
        return {
          lyrics: found.lyrics,
          artistSlug: found.artist_slug || item.artistSlug,
        };
      }
    } catch {
      // ignore
    }
  }

  return null;
}

export async function resolveArtistByName(
  name: string
): Promise<{ slug: string; name: string } | null> {
  const cleaned = name.trim();
  if (!cleaned) return null;
  try {
    const res = await apiGet<{ data: SearchResults }>(
      `/search?q=${encodeURIComponent(cleaned)}`,
      true
    );
    const list = res.data?.artists ?? [];
    if (list.length === 0) return null;
    const normalized = cleaned.toLowerCase();
    const exact = list.find((a) => a.name.trim().toLowerCase() === normalized);
    const target = exact || list[0];
    return target?.slug ? { slug: target.slug, name: target.name } : null;
  } catch {
    return null;
  }
}

interface RawAdResponseItem {
  type?: string;
  id: number | string;
  title?: string;
  artist?: string;
  cover_url?: string | null;
  ad_kind?: string;
  ad_placement?: string;
  url?: string;
  direct_url?: string | null;
  mirrors?: string[];
  duration_seconds?: number | null;
  cta_text?: string | null;
  cta_url?: string | null;
  telemetry_token?: string | null;
}

export function adToPlayable(raw: RawAdResponseItem, channelSlug?: string | null): PlayableItem {
  const kindLabel =
    raw.ad_kind === 'voleh' ? 'وله معرفی رادیو' : 'پیام بازرگانی';
  return {
    uid: `ad:${raw.id}:${Date.now()}`,
    id: raw.id,
    kind: 'ad',
    title: raw.title || kindLabel,
    artist: raw.artist || kindLabel,
    subtitle: raw.cta_text || 'radiosali',
    coverUrl: raw.cover_url ? preferHttps(raw.cover_url) : null,
    url: preferHttps(raw.url || raw.direct_url),
    directUrl: raw.direct_url ? preferHttps(raw.direct_url) : null,
    mirrors: Array.isArray(raw.mirrors) ? raw.mirrors.map(preferHttps).filter(Boolean) : [],
    durationSeconds: raw.duration_seconds ?? null,
    channelSlug: channelSlug ?? null,
    adKind: raw.ad_kind ?? 'voleh',
    adPlacement: raw.ad_placement ?? 'mid_roll',
    telemetryToken: raw.telemetry_token ?? null,
    ctaText: raw.cta_text ?? null,
    ctaUrl: raw.cta_url ? preferHttps(raw.cta_url) : null,
  };
}

export async function fetchAdPolicy(slug: string): Promise<CentralAdPolicy | null> {
  if (!slug) return null;
  try {
    const res = await apiGet<{ ads?: CentralAdPolicy }>(
      `/channels/${encodeURIComponent(slug)}/now`,
      false
    );
    return res?.ads ?? null;
  } catch {
    return null;
  }
}

export async function fetchAdBreak(
  slug: string,
  continueBurst = false,
  preferredKind?: 'voleh' | 'commercial'
): Promise<{ item: PlayableItem | null; ads: CentralAdPolicy | null; burstPending: number }> {
  const params = new URLSearchParams();
  if (continueBurst) params.set('continue', '1');
  if (preferredKind) params.set('kind', preferredKind);
  const query = params.toString();
  const suffix = query ? `?${query}` : '';
  const res = await apiGet<{
    item?: RawAdResponseItem | null;
    ads?: CentralAdPolicy;
    burst_pending?: number;
  }>(`/channels/${encodeURIComponent(slug)}/ad-break${suffix}`, false);

  const playable =
    res?.item && (res.item.url || res.item.direct_url)
      ? adToPlayable(res.item, slug)
      : null;

  return {
    item: playable,
    ads: res?.ads ?? null,
    burstPending: Number(res?.burst_pending || 0),
  };
}

async function postAdTelemetry(path: string, payload: Record<string, unknown>): Promise<void> {
  try {
    await fetch(`${API_BASE}${path}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
      },
      body: JSON.stringify(payload),
    });
  } catch {
    // ignore telemetry failures
  }
}

export function reportAdQuartile(token: string | null | undefined, quartile: 25 | 50 | 75 | 100): void {
  if (!token) return;
  void postAdTelemetry('/ads/track-quartile', { token, quartile });
}

export function reportAdComplete(token: string | null | undefined, ltrPct = 100): void {
  if (!token) return;
  void postAdTelemetry('/ads/track-complete', { token, ltr_pct: ltrPct });
}

export function reportAdClick(token: string | null | undefined): void {
  if (!token) return;
  void postAdTelemetry('/ads/track-click', { token });
}

