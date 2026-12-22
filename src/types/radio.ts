export type PlayableKind = 'track' | 'live' | 'podcast' | 'audiobook' | 'ad';

export interface PlayableItem {
  uid: string;
  id: number | string;
  kind: PlayableKind;
  title: string;
  artist: string;
  artistSlug?: string | null;
  artists?: { name: string; slug: string }[];
  subtitle?: string | null;
  coverUrl: string | null;
  url: string;
  directUrl?: string | null;
  mirrors?: string[];
  durationSeconds?: number | null;
  lyrics?: string | null;
  channelSlug?: string | null;
  channelName?: string | null;
  style?: string | null;
  description?: string | null;
  adKind?: 'voleh' | 'commercial' | string | null;
  adPlacement?: 'pre_roll' | 'mid_roll' | string | null;
  telemetryToken?: string | null;
  ctaText?: string | null;
  ctaUrl?: string | null;
}

export interface AdScheduleRule {
  kind: 'voleh' | 'commercial' | 'burst' | 'any' | string;
  every_n_tracks: number;
  ad_id?: number;
  enabled?: boolean;
  placement?: string;
}

export interface CentralAdPolicy {
  enabled: boolean;
  ads_disabled?: boolean;
  every_n_tracks?: number;
  every_m_minutes?: number;
  live_break_minutes?: number;
  opening_ad?: boolean;
  pre_roll?: boolean;
  pre_roll_once_per_session?: boolean;
  mid_roll?: boolean;
  schedules?: AdScheduleRule[];
}

export type BannerSlotId =
  | 'home_pair_1'
  | 'home_pair_2'
  | 'home_sidebar'
  | 'home_mid_wide';

export interface CentralBannerSlot {
  slotId: BannerSlotId;
  enabled: boolean;
  title: string;
  subtitle?: string | null;
  label?: string | null;
  ctaText?: string | null;
  linkUrl?: string | null;
  imageUrl?: string | null;
  variant: 'mint' | 'purple' | 'custom';
  targetTab?: AppTab;
  dimensions?: string;
}

export interface RadioChannel {
  id: number;
  name: string;
  slug: string;
  mode: 'live' | 'playlist' | string;
  style: string | null;
  description: string | null;
  banner_url: string | null;
  banner_covers?: string[];
  play_count?: number;
  region?: string | null;
  provider?: string | null;
  parent_id?: number | null;
  parent_slug?: string | null;
  parent?: { id: number; name: string; slug: string } | null;
  has_children?: boolean;
  children_count?: number;
  hub?: boolean;
  children?: RadioChannel[];
}

export interface InternationalRadioStation {
  id: string;
  n: string;       // Station name
  u: string;       // Primary HTTPS stream URL
  a?: string;      // Optional alternate HTTPS stream URL
  c: string;       // 2-letter ISO country code
  cn: string;      // Country name
  l: string;       // Normalized language code
  g: string;       // Normalized genre key
  b: number;       // Bitrate (kbps)
  k: string;       // Codec (MP3/AAC/AAC+/OGG)
  v: number;       // Popularity score (votes + clicks)
  f?: string;      // Optional HTTPS favicon URL
}

export interface RadioTrack {
  id: number;
  title: string;
  artist: string;
  artist_slug?: string | null;
  album?: string | null;
  cover_url: string | null;
  duration_seconds: number | null;
  play_count?: number;
  url: string;
  direct_url?: string | null;
  mirrors?: string[];
  lyrics?: string | null;
}

export interface RadioAlbum {
  id: number;
  title: string;
  slug: string;
  image_url: string | null;
  image_color?: string | null;
  tracks_count?: number;
  plays_count?: number;
  is_single?: boolean;
  kind?: string;
  released_at?: string | null;
  artists?: { name: string; slug: string }[];
}

export interface RadioAlbumDetail extends RadioAlbum {
  tracks: RadioTrack[];
}

export interface RadioArtist {
  id: number;
  name: string;
  slug: string;
  image_url: string | null;
  image_color?: string | null;
  tracks_count?: number;
  albums_count?: number;
  singles_count?: number;
  plays_count?: number;
  bio?: string | null;
}

export interface RadioArtistDetail extends RadioArtist {
  tracks: RadioTrack[];
  tracks_meta?: {
    total?: number;
    page?: number;
    per_page?: number;
    has_more?: boolean;
  };
  albums?: RadioAlbum[];
  singles?: RadioAlbum[];
  similar_artists?: RadioArtist[];
}

export interface ArtistFacets {
  genres: RadioGenre[];
  languages?: { slug: string; name: string }[];
  styles?: { slug: string; name: string }[];
  sorts?: { key: string; label: string }[];
}

export interface RadioGenre {
  name: string;
  slug: string;
  tracks_count: number;
}

export interface RadioPodcast {
  id: number;
  slug: string;
  title: string;
  description?: string | null;
  cover_url?: string | null;
  image?: string | null;
  author_name?: string | null;
  episode_count?: number;
  categories?: { id: number; title: string }[];
}

export interface RadioPodcastEpisode {
  id: number;
  slug: string;
  title: string;
  description?: string | null;
  cover_url?: string | null;
  image?: string | null;
  duration_seconds?: number | null;
  episode_number?: number | null;
  published_at?: string | null;
  show_slug?: string;
  show_title?: string;
  artist?: string;
  url: string;
  direct_url?: string | null;
}

export interface RadioPodcastDetail extends RadioPodcast {
  episodes: RadioPodcastEpisode[];
}

export interface RadioAudiobook {
  id: number;
  slug: string;
  title: string;
  description?: string | null;
  cover_url?: string | null;
  image?: string | null;
  author_name?: string | null;
  category_name?: string | null;
  chapter_count?: number;
  duration_seconds?: number | null;
}

export interface RadioAudiobookChapter {
  id: number;
  slug: string;
  title: string;
  description?: string | null;
  cover_url?: string | null;
  image?: string | null;
  duration_seconds?: number | null;
  chapter_number?: number | null;
  book_slug?: string;
  book_title?: string;
  artist?: string;
  url: string;
  direct_url?: string | null;
}

export interface RadioAudiobookDetail extends RadioAudiobook {
  chapters: RadioAudiobookChapter[];
}

export interface SearchResults {
  q: string;
  artists: RadioArtist[];
  tracks: RadioTrack[];
  channels: RadioChannel[];
  podcasts: RadioPodcast[];
  audiobooks: RadioAudiobook[];
}

export interface LyricLine {
  time: number;
  text: string;
}

export type AppTab = 'home' | 'live' | 'explore' | 'spoken' | 'library' | 'profile';
export type ExploreSection = 'categories' | 'search' | 'artists' | 'albums' | 'playlists' | 'tracks';
export type AppLanguage = 'fa' | 'en';

export interface UserPlaylist {
  id: string;
  name: string;
  createdAt: number;
  items: PlayableItem[];
}

export type DownloadStatus = 'downloading' | 'completed' | 'failed';

export interface OfflineDownloadItem {
  uid: string;
  item: PlayableItem;
  status: DownloadStatus;
  progress: number; // 0..100
  bytes: number;
  cachedUrl: string;
  updatedAt: number;
  error?: string;
}

export type DetailView =
  | { type: 'playlist'; slug: string; title: string; channel?: RadioChannel }
  | { type: 'artist'; slug: string; title: string }
  | { type: 'album'; slug: string; title: string }
  | { type: 'podcast'; slug: string; title: string }
  | { type: 'audiobook'; slug: string; title: string }
  | { type: 'genre'; slug: string; title: string };

