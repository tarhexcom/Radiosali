import React, { useEffect, useState } from 'react';
import { Loader2, Search, X } from 'lucide-react';
import { Artwork } from '../components/Artwork';
import { TrackRow } from '../components/TrackRow';
import { searchRadio, trackToPlayable } from '../services/radioApi';
import type { DetailView, RadioGenre, SearchResults } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

interface ExploreViewProps {
  genres: RadioGenre[];
  onOpenDetail: (detail: DetailView) => void;
}

export const ExploreView: React.FC<ExploreViewProps> = ({ genres, onOpenDetail }) => {
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [results, setResults] = useState<SearchResults | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const trimmed = query.trim();
    if (!trimmed) {
      setResults(null);
      setError(null);
      setLoading(false);
      return;
    }

    let active = true;
    setLoading(true);
    setError(null);

    const timer = window.setTimeout(async () => {
      try {
        const res = await searchRadio(trimmed);
        if (active) setResults(res);
      } catch (err) {
        if (active) {
          setError(err instanceof Error ? err.message : 'خطا در جستجو.');
        }
      } finally {
        if (active) setLoading(false);
      }
    }, 320);

    return () => {
      active = false;
      window.clearTimeout(timer);
    };
  }, [query]);

  const hasAnyResult =
    results &&
    (results.tracks.length > 0 ||
      results.artists.length > 0 ||
      results.channels.length > 0 ||
      results.podcasts.length > 0 ||
      results.audiobooks.length > 0);

  return (
    <div className="space-y-6">
      <header className="space-y-2">
        <h1 className="text-2xl sm:text-3xl font-extrabold text-zinc-900 dark:text-zinc-50">
          جستجو و کشف
        </h1>
        <p className="text-sm text-zinc-500 dark:text-zinc-400">
          آهنگ، خواننده، پلی‌لیست، پادکست یا کتاب صوتی دلخواه خود را پیدا کنید.
        </p>
      </header>

      {/* Search Input */}
      <div className="relative max-w-2xl">
        <Search className="w-5 h-5 text-zinc-400 absolute right-4 top-1/2 -translate-y-1/2 pointer-events-none" />
        <input
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="نام خواننده، آهنگ، پادکست یا کتاب صوتی..."
          className="w-full min-h-[48px] rounded-2xl bg-white dark:bg-[#13161D] border border-zinc-200 dark:border-zinc-800 pr-12 pl-12 text-sm text-zinc-900 dark:text-zinc-100 placeholder:text-zinc-400 focus:outline-none focus:border-amber-500 transition-colors"
        />
        {query && (
          <button
            type="button"
            onClick={() => setQuery('')}
            aria-label="پاک کردن جستجو"
            className="absolute left-2 top-1/2 -translate-y-1/2 min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      {/* Results or Genres */}
      {loading ? (
        <div className="py-14 flex items-center justify-center gap-2.5 text-sm text-zinc-500 dark:text-zinc-400">
          <Loader2 className="w-5 h-5 animate-spin text-amber-500" />
          <span>در حال جستجو در آرشیو رادیو صالح‌بازار...</span>
        </div>
      ) : error ? (
        <div className="rounded-2xl bg-red-500/10 border border-red-500/20 p-5 text-sm text-red-600 dark:text-red-400">
          {error}
        </div>
      ) : results ? (
        !hasAnyResult ? (
          <div className="py-16 text-center space-y-2">
            <p className="text-base font-bold text-zinc-800 dark:text-zinc-200">
              نتیجه‌ای برای «{query}» پیدا نشد.
            </p>
            <p className="text-sm text-zinc-500 dark:text-zinc-400">
              عبارت دیگری را امتحان کنید یا از سبک‌های موسیقی استفاده کنید.
            </p>
          </div>
        ) : (
          <div className="space-y-8">
            {results.tracks.length > 0 && (
              <section className="space-y-3">
                <h2 className="text-lg font-bold text-zinc-900 dark:text-zinc-100">آهنگ‌ها</h2>
                <div className="space-y-1">
                  {results.tracks.map((tr) => (
                    <TrackRow
                      key={tr.id}
                      item={trackToPlayable(tr)}
                      queue={results.tracks.map(trackToPlayable)}
                      onArtistClick={(slug, name) =>
                        onOpenDetail({ type: 'artist', slug, title: name })
                      }
                    />
                  ))}
                </div>
              </section>
            )}

            {results.artists.length > 0 && (
              <section className="space-y-3">
                <h2 className="text-lg font-bold text-zinc-900 dark:text-zinc-100">هنرمندان</h2>
                <div className="grid grid-cols-3 sm:grid-cols-4 md:grid-cols-6 gap-4">
                  {results.artists.map((artist) => (
                    <button
                      key={artist.id}
                      type="button"
                      onClick={() =>
                        onOpenDetail({ type: 'artist', slug: artist.slug, title: artist.name })
                      }
                      className="text-center space-y-2 cursor-pointer"
                    >
                      <Artwork
                        src={artist.image_url}
                        alt={artist.name}
                        className="w-full aspect-square"
                        rounded="rounded-full"
                      />
                      <p className="text-xs font-bold text-zinc-900 dark:text-zinc-100 truncate">
                        {artist.name}
                      </p>
                    </button>
                  ))}
                </div>
              </section>
            )}

            {results.channels.length > 0 && (
              <section className="space-y-3">
                <h2 className="text-lg font-bold text-zinc-900 dark:text-zinc-100">
                  کانال‌ها و پلی‌لیست‌ها
                </h2>
                <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
                  {results.channels.map((ch) => (
                    <button
                      key={ch.id}
                      type="button"
                      onClick={() =>
                        onOpenDetail({
                          type: 'playlist',
                          slug: ch.slug,
                          title: ch.name,
                          channel: ch,
                        })
                      }
                      className="text-right rounded-2xl p-3 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 cursor-pointer"
                    >
                      <Artwork
                        src={ch.banner_url}
                        mosaic={ch.banner_covers}
                        alt={ch.name}
                        className="w-full aspect-square mb-2.5"
                        rounded="rounded-xl"
                      />
                      <p className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                        {ch.name}
                      </p>
                      <p className="text-xs text-zinc-500 dark:text-zinc-400 truncate">
                        {ch.style || 'پلی‌لیست'}
                      </p>
                    </button>
                  ))}
                </div>
              </section>
            )}

            {results.podcasts.length > 0 && (
              <section className="space-y-3">
                <h2 className="text-lg font-bold text-zinc-900 dark:text-zinc-100">پادکست‌ها</h2>
                <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
                  {results.podcasts.map((pod) => (
                    <button
                      key={pod.id}
                      type="button"
                      onClick={() =>
                        onOpenDetail({ type: 'podcast', slug: pod.slug, title: pod.title })
                      }
                      className="text-right rounded-2xl p-3 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 cursor-pointer"
                    >
                      <Artwork
                        src={pod.cover_url || pod.image}
                        alt={pod.title}
                        className="w-full aspect-square mb-2.5"
                        rounded="rounded-xl"
                      />
                      <p className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                        {pod.title}
                      </p>
                    </button>
                  ))}
                </div>
              </section>
            )}

            {results.audiobooks.length > 0 && (
              <section className="space-y-3">
                <h2 className="text-lg font-bold text-zinc-900 dark:text-zinc-100">کتاب‌های صوتی</h2>
                <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-4">
                  {results.audiobooks.map((book) => (
                    <button
                      key={book.id}
                      type="button"
                      onClick={() =>
                        onOpenDetail({ type: 'audiobook', slug: book.slug, title: book.title })
                      }
                      className="text-right rounded-2xl p-3 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 cursor-pointer"
                    >
                      <Artwork
                        src={book.cover_url || book.image}
                        alt={book.title}
                        className="w-full aspect-square mb-2.5"
                        rounded="rounded-xl"
                      />
                      <p className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                        {book.title}
                      </p>
                    </button>
                  ))}
                </div>
              </section>
            )}
          </div>
        )
      ) : (
        <section className="space-y-4">
          <h2 className="text-lg font-bold text-zinc-900 dark:text-zinc-100">
            مرور بر اساس سبک و حال‌وهوا
          </h2>
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-3">
            {genres.map((genre) => (
              <button
                key={genre.slug}
                type="button"
                onClick={() =>
                  onOpenDetail({ type: 'genre', slug: genre.slug, title: genre.name })
                }
                className="min-h-[82px] text-right rounded-2xl p-4 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 hover:border-amber-500/50 transition-colors flex flex-col justify-between cursor-pointer"
              >
                <span className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                  {genre.name}
                </span>
                <span className="text-xs text-zinc-500 dark:text-zinc-400">
                  {formatPersianCount(genre.tracks_count)} قطعه
                </span>
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
