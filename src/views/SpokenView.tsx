import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { BookOpen, Loader2, Mic, Search, X } from 'lucide-react';
import { LazySentinel } from '../components/LazySentinel';
import { MEDIA_GRID_CLASS, MediaCard } from '../components/MediaCard';
import { fetchAudiobooksPage, fetchPodcastsPage } from '../services/radioApi';
import type { DetailView, RadioAudiobook, RadioPodcast } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

interface SpokenViewProps {
  initialPodcasts: RadioPodcast[];
  initialAudiobooks: RadioAudiobook[];
  podcastsTotal: number;
  audiobooksTotal: number;
  onOpenDetail: (detail: DetailView) => void;
}

const PAGE_SIZE = 24;

export const SpokenView: React.FC<SpokenViewProps> = ({
  initialPodcasts,
  initialAudiobooks,
  podcastsTotal,
  audiobooksTotal,
  onOpenDetail,
}) => {
  const [section, setSection] = useState<'podcasts' | 'audiobooks'>('podcasts');
  const [query, setQuery] = useState('');

  const [podcasts, setPodcasts] = useState<RadioPodcast[]>(initialPodcasts);
  const [audiobooks, setAudiobooks] = useState<RadioAudiobook[]>(initialAudiobooks);
  const [podTotal, setPodTotal] = useState(podcastsTotal);
  const [bookTotal, setBookTotal] = useState(audiobooksTotal);

  const [podPage, setPodPage] = useState(initialPodcasts.length > 0 ? 1 : 0);
  const [bookPage, setBookPage] = useState(initialAudiobooks.length > 0 ? 1 : 0);
  const [podHasMore, setPodHasMore] = useState(
    initialPodcasts.length === 0 || (podcastsTotal > 0 && initialPodcasts.length < podcastsTotal)
  );
  const [bookHasMore, setBookHasMore] = useState(
    initialAudiobooks.length === 0 ||
      (audiobooksTotal > 0 && initialAudiobooks.length < audiobooksTotal)
  );
  const [loadingPods, setLoadingPods] = useState(false);
  const [loadingBooks, setLoadingBooks] = useState(false);

  const podLoadingRef = useRef(false);
  const bookLoadingRef = useRef(false);

  const loadMorePodcasts = useCallback(async () => {
    if (podLoadingRef.current || !podHasMore) return;
    podLoadingRef.current = true;
    setLoadingPods(true);
    try {
      const nextPage = podPage + 1;
      const res = await fetchPodcastsPage(nextPage, PAGE_SIZE);
      setPodcasts((prev) => {
        const seen = new Set(prev.map((p) => p.id));
        const merged = [...prev, ...res.data.filter((p) => !seen.has(p.id))];
        setPodHasMore(res.hasNextPage || (res.total > 0 && merged.length < res.total));
        return merged;
      });
      setPodPage(nextPage);
      if (res.total > 0) setPodTotal(res.total);
      if (res.data.length === 0) setPodHasMore(false);
    } catch {
      setPodHasMore(false);
    } finally {
      podLoadingRef.current = false;
      setLoadingPods(false);
    }
  }, [podHasMore, podPage]);

  const loadMoreAudiobooks = useCallback(async () => {
    if (bookLoadingRef.current || !bookHasMore) return;
    bookLoadingRef.current = true;
    setLoadingBooks(true);
    try {
      const nextPage = bookPage + 1;
      const res = await fetchAudiobooksPage(nextPage, PAGE_SIZE);
      setAudiobooks((prev) => {
        const seen = new Set(prev.map((b) => b.id));
        const merged = [...prev, ...res.data.filter((b) => !seen.has(b.id))];
        setBookHasMore(res.hasNextPage || (res.total > 0 && merged.length < res.total));
        return merged;
      });
      setBookPage(nextPage);
      if (res.total > 0) setBookTotal(res.total);
      if (res.data.length === 0) setBookHasMore(false);
    } catch {
      setBookHasMore(false);
    } finally {
      bookLoadingRef.current = false;
      setLoadingBooks(false);
    }
  }, [bookHasMore, bookPage]);

  // Ensure first page is fetched lazily when entering a tab that started empty
  useEffect(() => {
    if (section === 'podcasts' && podcasts.length === 0 && podHasMore && !loadingPods) {
      void loadMorePodcasts();
    } else if (section === 'audiobooks' && audiobooks.length === 0 && bookHasMore && !loadingBooks) {
      void loadMoreAudiobooks();
    }
  }, [
    section,
    podcasts.length,
    audiobooks.length,
    podHasMore,
    bookHasMore,
    loadingPods,
    loadingBooks,
    loadMorePodcasts,
    loadMoreAudiobooks,
  ]);

  const filteredPodcasts = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return podcasts;
    return podcasts.filter((p) =>
      `${p.title} ${p.author_name || ''} ${p.description || ''}`.toLowerCase().includes(q)
    );
  }, [podcasts, query]);

  const filteredAudiobooks = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return audiobooks;
    return audiobooks.filter((b) =>
      `${b.title} ${b.author_name || ''} ${b.category_name || ''}`.toLowerCase().includes(q)
    );
  }, [audiobooks, query]);

  const isLoading = section === 'podcasts' ? loadingPods : loadingBooks;
  const activeHasMore = section === 'podcasts' ? podHasMore : bookHasMore;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div className="space-y-1.5">
          <h1 className="text-2xl sm:text-3xl font-extrabold text-[#22242B] dark:text-zinc-50">
            پادکست و کتاب صوتی
          </h1>
          <p className="text-sm text-[#9297A3] dark:text-zinc-400">
            آرشیو کامل {formatPersianCount(podTotal || podcasts.length)} پادکست و{' '}
            {formatPersianCount(bookTotal || audiobooks.length)} کتاب صوتی با سرعت پخش و تایمر خواب.
          </p>
        </div>

        {/* Interactive Segmented Control */}
        <div className="inline-flex items-center gap-1 p-1 rounded-full bg-[#EEEEF2] dark:bg-[#141820] self-start">
          <button
            type="button"
            onClick={() => setSection('podcasts')}
            className={`min-h-[40px] px-4 py-1.5 rounded-full text-xs font-bold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              section === 'podcasts'
                ? 'bg-white dark:bg-[#1E2430] text-[#22242B] dark:text-zinc-100 shadow-xs'
                : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
            }`}
          >
            <Mic className="w-4 h-4 text-[#8171D9]" />
            <span>پادکست‌ها ({formatPersianCount(podTotal || podcasts.length)})</span>
          </button>
          <button
            type="button"
            onClick={() => setSection('audiobooks')}
            className={`min-h-[40px] px-4 py-1.5 rounded-full text-xs font-bold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              section === 'audiobooks'
                ? 'bg-white dark:bg-[#1E2430] text-[#22242B] dark:text-zinc-100 shadow-xs'
                : 'text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100'
            }`}
          >
            <BookOpen className="w-4 h-4 text-[#39C9AD]" />
            <span>کتاب‌های صوتی ({formatPersianCount(bookTotal || audiobooks.length)})</span>
          </button>
        </div>
      </div>

      {/* Filter Bar */}
      <div className="flex items-center justify-between gap-4 flex-wrap">
        <div className="relative flex-1 min-w-[240px] max-w-md">
          <Search className="w-4 h-4 text-[#9297A3] absolute right-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={
              section === 'podcasts' ? 'فیلتر در بین پادکست‌ها...' : 'فیلتر در بین کتاب‌های صوتی...'
            }
            className="w-full min-h-[44px] rounded-full bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 pr-10 pl-10 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD] transition-colors"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="پاک کردن"
              className="absolute left-1.5 top-1/2 -translate-y-1/2 min-h-[36px] min-w-[36px] flex items-center justify-center rounded-full text-[#9297A3] hover:text-[#22242B] dark:hover:text-zinc-100 cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>

        {isLoading && (
          <div className="flex items-center gap-2 text-xs text-[#9297A3]">
            <Loader2 className="w-4 h-4 animate-spin text-[#39C9AD]" />
            <span>در حال بارگذاری موارد بیشتر...</span>
          </div>
        )}
      </div>

      {section === 'podcasts' ? (
        <>
          {filteredPodcasts.length === 0 && !loadingPods ? (
            <p className="py-16 text-center text-sm text-zinc-500 dark:text-zinc-400">
              {activeHasMore
                ? 'در موارد بارگذاری‌شده پیدا نشد؛ برای جستجو در ادامه فهرست، موارد بیشتر را بارگذاری کنید.'
                : 'پادکستی با این عبارت پیدا نشد.'}
            </p>
          ) : (
            <div className={MEDIA_GRID_CLASS}>
              {filteredPodcasts.map((pod) => (
                <MediaCard
                  key={pod.id}
                  image={pod.cover_url || pod.image}
                  title={pod.title}
                  subtitle={
                    [
                      pod.author_name,
                      pod.episode_count ? `${formatPersianCount(pod.episode_count)} اپیزود` : null,
                    ]
                      .filter(Boolean)
                      .join(' · ') || 'پادکست فارسی'
                  }
                  accent="purple"
                  onClick={() =>
                    onOpenDetail({ type: 'podcast', slug: pod.slug, title: pod.title })
                  }
                />
              ))}
            </div>
          )}
          <LazySentinel
            hasMore={podHasMore}
            loading={loadingPods}
            onLoadMore={loadMorePodcasts}
            label="بارگذاری پادکست‌های بیشتر"
            loadingLabel="در حال دریافت پادکست‌های بیشتر..."
          />
        </>
      ) : (
        <>
          {filteredAudiobooks.length === 0 && !loadingBooks ? (
            <p className="py-16 text-center text-sm text-[#9297A3]">
              {activeHasMore
                ? 'در موارد بارگذاری‌شده پیدا نشد؛ برای جستجو در ادامه فهرست، موارد بیشتر را بارگذاری کنید.'
                : 'کتاب صوتی‌ای با این عبارت پیدا نشد.'}
            </p>
          ) : (
            <div className={MEDIA_GRID_CLASS}>
              {filteredAudiobooks.map((book) => (
                <MediaCard
                  key={book.id}
                  image={book.cover_url || book.image}
                  title={book.title}
                  subtitle={
                    [
                      book.author_name,
                      book.chapter_count ? `${formatPersianCount(book.chapter_count)} فصل` : null,
                    ]
                      .filter(Boolean)
                      .join(' · ') || 'کتاب صوتی'
                  }
                  accent="purple"
                  onClick={() =>
                    onOpenDetail({ type: 'audiobook', slug: book.slug, title: book.title })
                  }
                />
              ))}
            </div>
          )}
          <LazySentinel
            hasMore={bookHasMore}
            loading={loadingBooks}
            onLoadMore={loadMoreAudiobooks}
            label="بارگذاری کتاب‌های صوتی بیشتر"
            loadingLabel="در حال دریافت کتاب‌های صوتی بیشتر..."
          />
        </>
      )}
    </div>
  );
};
