import React, { useEffect, useMemo, useState } from 'react';
import { BookOpen, Loader2, Mic, Search, X } from 'lucide-react';
import { Artwork } from '../components/Artwork';
import { fetchAllAudiobooks, fetchAllPodcasts } from '../services/radioApi';
import type { DetailView, RadioAudiobook, RadioPodcast } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

interface SpokenViewProps {
  initialPodcasts: RadioPodcast[];
  initialAudiobooks: RadioAudiobook[];
  podcastsTotal: number;
  audiobooksTotal: number;
  onOpenDetail: (detail: DetailView) => void;
}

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
  const [loadingAllPods, setLoadingAllPods] = useState(false);
  const [loadingAllBooks, setLoadingAllBooks] = useState(false);
  const [allPodsLoaded, setAllPodsLoaded] = useState(false);
  const [allBooksLoaded, setAllBooksLoaded] = useState(false);

  // Automatically fetch full 178 podcasts and 139 audiobooks in background once user enters Spoken view
  useEffect(() => {
    let active = true;
    if (!allPodsLoaded && !loadingAllPods) {
      setLoadingAllPods(true);
      fetchAllPodcasts()
        .then((res) => {
          if (!active) return;
          if (res.items.length > 0) {
            setPodcasts(res.items);
            setPodTotal(res.total || res.items.length);
          }
          setAllPodsLoaded(true);
        })
        .catch(() => {})
        .finally(() => {
          if (active) setLoadingAllPods(false);
        });
    }
    if (!allBooksLoaded && !loadingAllBooks) {
      setLoadingAllBooks(true);
      fetchAllAudiobooks()
        .then((res) => {
          if (!active) return;
          if (res.items.length > 0) {
            setAudiobooks(res.items);
            setBookTotal(res.total || res.items.length);
          }
          setAllBooksLoaded(true);
        })
        .catch(() => {})
        .finally(() => {
          if (active) setLoadingAllBooks(false);
        });
    }
    return () => {
      active = false;
    };
  }, [allPodsLoaded, allBooksLoaded]);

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

  const isLoading = section === 'podcasts' ? loadingAllPods : loadingAllBooks;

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
            <span>در حال تکمیل فهرست کامل...</span>
          </div>
        )}
      </div>

      {section === 'podcasts' ? (
        filteredPodcasts.length === 0 ? (
          <p className="py-16 text-center text-sm text-zinc-500 dark:text-zinc-400">
            پادکستی با این عبارت پیدا نشد.
          </p>
        ) : (
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
            {filteredPodcasts.map((pod) => (
              <button
                key={pod.id}
                type="button"
                onClick={() =>
                  onOpenDetail({ type: 'podcast', slug: pod.slug, title: pod.title })
                }
                className="group text-right rounded-2xl p-3 rs-card hover:border-[#8171D9]/50 transition-all cursor-pointer"
              >
                <Artwork
                  src={pod.cover_url || pod.image}
                  alt={pod.title}
                  className="w-full aspect-square mb-3"
                  rounded="rounded-xl"
                />
                <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                  {pod.title}
                </p>
                <p className="text-xs text-[#9297A3] mt-1 truncate">
                  {[
                    pod.author_name,
                    pod.episode_count ? `${formatPersianCount(pod.episode_count)} اپیزود` : null,
                  ]
                    .filter(Boolean)
                    .join(' · ') || 'پادکست فارسی'}
                </p>
              </button>
            ))}
          </div>
        )
      ) : filteredAudiobooks.length === 0 ? (
        <p className="py-16 text-center text-sm text-[#9297A3]">
          کتاب صوتی‌ای با این عبارت پیدا نشد.
        </p>
      ) : (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
          {filteredAudiobooks.map((book) => (
            <button
              key={book.id}
              type="button"
              onClick={() =>
                onOpenDetail({ type: 'audiobook', slug: book.slug, title: book.title })
              }
              className="group text-right rounded-2xl p-3 rs-card hover:border-[#39C9AD]/50 transition-all cursor-pointer"
            >
              <Artwork
                src={book.cover_url || book.image}
                alt={book.title}
                className="w-full aspect-square mb-3"
                rounded="rounded-xl"
              />
              <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                {book.title}
              </p>
              <p className="text-xs text-[#9297A3] mt-1 truncate">
                {[
                  book.author_name,
                  book.chapter_count ? `${formatPersianCount(book.chapter_count)} فصل` : null,
                ]
                  .filter(Boolean)
                  .join(' · ') || 'کتاب صوتی'}
              </p>
            </button>
          ))}
        </div>
      )}
    </div>
  );
};
