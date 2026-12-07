import React, { useEffect, useState } from 'react';
import { ArrowRight, Loader2, Play, Shuffle } from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import {
  chapterToPlayable,
  episodeToPlayable,
  fetchArtistDetail,
  fetchAudiobookDetail,
  fetchGenreDetail,
  fetchPlaylistDetail,
  fetchPodcastDetail,
  trackToPlayable,
} from '../services/radioApi';
import type { DetailView, PlayableItem, RadioArtist } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';
import { Artwork } from './Artwork';
import { TrackRow } from './TrackRow';

interface DetailPanelProps {
  detail: DetailView;
  onBack: () => void;
  onOpenArtist: (slug: string, name: string) => void;
}

export const DetailPanel: React.FC<DetailPanelProps> = ({ detail, onBack, onOpenArtist }) => {
  const { playItem } = usePlayer();
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [title, setTitle] = useState(detail.title);
  const [subtitle, setSubtitle] = useState<string>('');
  const [description, setDescription] = useState<string | null>(null);
  const [coverUrl, setCoverUrl] = useState<string | null>(null);
  const [mosaic, setMosaic] = useState<string[] | undefined>(undefined);
  const [items, setItems] = useState<PlayableItem[]>([]);
  const [similarArtists, setSimilarArtists] = useState<RadioArtist[]>([]);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    setItems([]);
    setSimilarArtists([]);
    setDescription(null);
    setCoverUrl(null);
    setMosaic(undefined);
    setTitle(detail.title);
    setSubtitle('');

    async function load() {
      try {
        if (detail.type === 'playlist') {
          const data = await fetchPlaylistDetail(detail.slug);
          if (!active) return;
          setTitle(data.channel.name || detail.title);
          setSubtitle(
            [data.channel.style, `${formatPersianCount(data.tracks.length)} قطعه`]
              .filter(Boolean)
              .join(' · ')
          );
          setDescription(data.channel.description || null);
          setCoverUrl(data.channel.banner_url || null);
          setMosaic(data.channel.banner_covers);
          setItems(data.tracks.map(trackToPlayable));
        } else if (detail.type === 'artist') {
          const data = await fetchArtistDetail(detail.slug);
          if (!active) return;
          setTitle(data.name || detail.title);
          setSubtitle(
            [
              data.tracks_count ? `${formatPersianCount(data.tracks_count)} آهنگ` : null,
              data.albums_count ? `${formatPersianCount(data.albums_count)} آلبوم` : null,
            ]
              .filter(Boolean)
              .join(' · ')
          );
          setDescription(data.bio || null);
          setCoverUrl(data.image_url || null);
          setItems((data.tracks || []).map(trackToPlayable));
          setSimilarArtists(data.similar_artists || []);
        } else if (detail.type === 'podcast') {
          const data = await fetchPodcastDetail(detail.slug);
          if (!active) return;
          setTitle(data.title || detail.title);
          setSubtitle(
            [
              data.author_name,
              `${formatPersianCount(data.episodes?.length || data.episode_count || 0)} اپیزود`,
            ]
              .filter(Boolean)
              .join(' · ')
          );
          setDescription(data.description || null);
          setCoverUrl(data.cover_url || data.image || null);
          setItems((data.episodes || []).map((ep) => episodeToPlayable(ep, data)));
        } else if (detail.type === 'audiobook') {
          const data = await fetchAudiobookDetail(detail.slug);
          if (!active) return;
          setTitle(data.title || detail.title);
          setSubtitle(
            [
              data.author_name,
              `${formatPersianCount(data.chapters?.length || data.chapter_count || 0)} فصل`,
            ]
              .filter(Boolean)
              .join(' · ')
          );
          setDescription(data.description || null);
          setCoverUrl(data.cover_url || data.image || null);
          setItems((data.chapters || []).map((ch) => chapterToPlayable(ch, data)));
        } else if (detail.type === 'genre') {
          const data = await fetchGenreDetail(detail.slug);
          if (!active) return;
          setTitle(data.name || detail.title);
          setSubtitle(`${formatPersianCount(data.tracks?.length || data.tracks_count || 0)} قطعه`);
          setCoverUrl(data.tracks?.[0]?.cover_url || null);
          setItems((data.tracks || []).map(trackToPlayable));
        }
      } catch (err) {
        if (!active) return;
        setError(err instanceof Error ? err.message : 'خطا در بارگذاری اطلاعات.');
      } finally {
        if (active) setLoading(false);
      }
    }

    load();
    return () => {
      active = false;
    };
  }, [detail]);

  const handlePlayAll = () => {
    if (items.length > 0) {
      playItem(items[0], items);
    }
  };

  const handleShufflePlay = () => {
    if (items.length === 0) return;
    const shuffled = [...items].sort(() => Math.random() - 0.5);
    playItem(shuffled[0], shuffled);
  };

  return (
    <div className="space-y-6">
      <button
        type="button"
        onClick={onBack}
        className="min-h-[44px] inline-flex items-center gap-2 text-sm font-semibold text-zinc-600 dark:text-zinc-300 hover:text-zinc-950 dark:hover:text-white transition-colors cursor-pointer"
      >
        <ArrowRight className="w-4 h-4" />
        <span>بازگشت</span>
      </button>

      {/* Editorial Header */}
      <div className="flex flex-col sm:flex-row items-start sm:items-end gap-6 pb-6 border-b border-zinc-200/80 dark:border-zinc-800/80">
        <div className="w-40 h-40 sm:w-48 sm:h-48 shrink-0">
          <Artwork
            src={coverUrl}
            mosaic={mosaic}
            alt={title}
            className="w-full h-full shadow-xl shadow-black/20"
            rounded={detail.type === 'artist' ? 'rounded-full' : 'rounded-2xl'}
          />
        </div>

        <div className="min-w-0 flex-1 space-y-3">
          <p className="text-xs font-semibold text-amber-600 dark:text-amber-400">
            {detail.type === 'playlist'
              ? 'پلی‌لیست رادیو صالح‌بازار'
              : detail.type === 'artist'
              ? 'هنرمند'
              : detail.type === 'podcast'
              ? 'پادکست'
              : detail.type === 'audiobook'
              ? 'کتاب صوتی'
              : 'سبک موسیقی'}
          </p>
          <h1 className="text-2xl sm:text-4xl font-extrabold text-zinc-900 dark:text-zinc-50 [text-wrap:balance]">
            {title}
          </h1>
          {subtitle && (
            <p className="text-sm text-zinc-500 dark:text-zinc-400">{subtitle}</p>
          )}
          {description && (
            <p className="text-sm text-zinc-600 dark:text-zinc-300 leading-relaxed max-w-2xl line-clamp-3">
              {description}
            </p>
          )}

          {items.length > 0 && (
            <div className="flex items-center gap-3 pt-2">
              <button
                type="button"
                onClick={handlePlayAll}
                className="min-h-[44px] inline-flex items-center gap-2 rounded-xl bg-amber-500 px-5 py-2.5 text-sm font-bold text-zinc-950 hover:bg-amber-400 active:scale-[0.98] transition-all whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Play className="w-4 h-4 fill-zinc-950" />
                <span>پخش همه</span>
              </button>
              <button
                type="button"
                onClick={handleShufflePlay}
                className="min-h-[44px] inline-flex items-center gap-2 rounded-xl border border-zinc-300 dark:border-zinc-700 px-4 py-2.5 text-sm font-semibold text-zinc-800 dark:text-zinc-200 hover:bg-zinc-200/70 dark:hover:bg-zinc-800 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
              >
                <Shuffle className="w-4 h-4" />
                <span>پخش تصادفی</span>
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Loading / Error / Track List */}
      {loading ? (
        <div className="py-16 flex items-center justify-center gap-2.5 text-sm text-zinc-500 dark:text-zinc-400">
          <Loader2 className="w-5 h-5 animate-spin text-amber-500" />
          <span>در حال دریافت فهرست از رادیو صالح‌بازار...</span>
        </div>
      ) : error ? (
        <div className="rounded-2xl bg-red-500/10 border border-red-500/20 p-5 text-sm text-red-600 dark:text-red-400">
          {error}
        </div>
      ) : items.length === 0 ? (
        <p className="py-14 text-center text-sm text-zinc-500 dark:text-zinc-400">
          هیچ قطعه‌ای برای نمایش در این بخش یافت نشد.
        </p>
      ) : (
        <div className="space-y-1">
          {items.map((item, idx) => (
            <TrackRow
              key={`${item.uid}-${idx}`}
              item={item}
              index={idx}
              queue={items}
              onArtistClick={onOpenArtist}
            />
          ))}
        </div>
      )}

      {/* Similar Artists */}
      {similarArtists.length > 0 && (
        <section className="pt-6 border-t border-zinc-200/80 dark:border-zinc-800/80">
          <h2 className="text-lg font-bold text-zinc-900 dark:text-zinc-100 mb-4">
            هنرمندان مشابه
          </h2>
          <div className="grid grid-cols-3 sm:grid-cols-4 md:grid-cols-6 gap-4">
            {similarArtists.slice(0, 6).map((artist) => (
              <button
                key={artist.id}
                type="button"
                onClick={() => onOpenArtist(artist.slug, artist.name)}
                className="group text-center space-y-2 cursor-pointer"
              >
                <Artwork
                  src={artist.image_url}
                  alt={artist.name}
                  className="w-full aspect-square group-hover:scale-[1.03] transition-transform"
                  rounded="rounded-full"
                />
                <p className="text-xs font-semibold text-zinc-800 dark:text-zinc-200 truncate">
                  {artist.name}
                </p>
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
