import React, { useState } from 'react';
import { BookOpen, Mic } from 'lucide-react';
import { Artwork } from '../components/Artwork';
import type { DetailView, RadioAudiobook, RadioPodcast } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

interface SpokenViewProps {
  podcasts: RadioPodcast[];
  audiobooks: RadioAudiobook[];
  onOpenDetail: (detail: DetailView) => void;
}

export const SpokenView: React.FC<SpokenViewProps> = ({
  podcasts,
  audiobooks,
  onOpenDetail,
}) => {
  const [section, setSection] = useState<'podcasts' | 'audiobooks'>('podcasts');

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div className="space-y-1.5">
          <h1 className="text-2xl sm:text-3xl font-extrabold text-zinc-900 dark:text-zinc-50">
            پادکست و کتاب صوتی
          </h1>
          <p className="text-sm text-zinc-500 dark:text-zinc-400">
            مجموعه اپیزودهای پادکست و کتاب‌های صوتی با قابلیت تنظیم سرعت پخش و تایمر خواب.
          </p>
        </div>

        {/* Interactive Segmented Control */}
        <div className="inline-flex items-center gap-1 p-1 rounded-xl bg-zinc-200/80 dark:bg-[#141820] self-start">
          <button
            type="button"
            onClick={() => setSection('podcasts')}
            className={`min-h-[40px] px-4 py-1.5 rounded-lg text-xs font-bold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              section === 'podcasts'
                ? 'bg-white dark:bg-[#1E2430] text-zinc-900 dark:text-zinc-100 shadow-xs'
                : 'text-zinc-600 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
            }`}
          >
            <Mic className="w-4 h-4" />
            <span>پادکست‌ها ({formatPersianCount(podcasts.length)})</span>
          </button>
          <button
            type="button"
            onClick={() => setSection('audiobooks')}
            className={`min-h-[40px] px-4 py-1.5 rounded-lg text-xs font-bold flex items-center gap-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
              section === 'audiobooks'
                ? 'bg-white dark:bg-[#1E2430] text-zinc-900 dark:text-zinc-100 shadow-xs'
                : 'text-zinc-600 dark:text-zinc-400 hover:text-zinc-900 dark:hover:text-zinc-100'
            }`}
          >
            <BookOpen className="w-4 h-4" />
            <span>کتاب‌های صوتی ({formatPersianCount(audiobooks.length)})</span>
          </button>
        </div>
      </div>

      {section === 'podcasts' ? (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
          {podcasts.map((pod) => (
            <button
              key={pod.id}
              type="button"
              onClick={() =>
                onOpenDetail({ type: 'podcast', slug: pod.slug, title: pod.title })
              }
              className="group text-right rounded-2xl p-3 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 hover:border-zinc-300 dark:hover:border-zinc-700 transition-colors cursor-pointer"
            >
              <Artwork
                src={pod.cover_url || pod.image}
                alt={pod.title}
                className="w-full aspect-square mb-3"
                rounded="rounded-xl"
              />
              <p className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                {pod.title}
              </p>
              <p className="text-xs text-zinc-500 dark:text-zinc-400 mt-1 truncate">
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
      ) : (
        <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
          {audiobooks.map((book) => (
            <button
              key={book.id}
              type="button"
              onClick={() =>
                onOpenDetail({ type: 'audiobook', slug: book.slug, title: book.title })
              }
              className="group text-right rounded-2xl p-3 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 hover:border-zinc-300 dark:hover:border-zinc-700 transition-colors cursor-pointer"
            >
              <Artwork
                src={book.cover_url || book.image}
                alt={book.title}
                className="w-full aspect-square mb-3"
                rounded="rounded-xl"
              />
              <p className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                {book.title}
              </p>
              <p className="text-xs text-zinc-500 dark:text-zinc-400 mt-1 truncate">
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
