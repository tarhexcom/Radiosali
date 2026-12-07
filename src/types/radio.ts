export type PlayableKind = 'track' | 'live' | 'podcast' | 'audiobook';

export interface PlayableItem {
  uid: string;
  id: number | string;
  kind: PlayableKind;
  title: string;
  artist: string;
  artistSlug?: string | null;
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
  similar_artists?: RadioArtist[];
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

export type AppTab = 'home' | 'live' | 'explore' | 'spoken' | 'library';

export type DetailView =
  | { type: 'playlist'; slug: string; title: string; channel?: RadioChannel }
  | { type: 'artist'; slug: string; title: string }
  | { type: 'podcast'; slug: string; title: string }
  | { type: 'audiobook'; slug: string; title: string }
  | { type: 'genre'; slug: string; title: string };
