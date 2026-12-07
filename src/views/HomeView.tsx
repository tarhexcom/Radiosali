import React from 'react';
import { ChevronLeft, Pause, Play, Radio } from 'lucide-react';
import { Artwork } from '../components/Artwork';
import { TrackRow } from '../components/TrackRow';
import { usePlayer } from '../context/PlayerContext';
import { trackToPlayable } from '../services/radioApi';
import type {
  AppTab,
  DetailView,
  RadioArtist,
  RadioAudiobook,
  RadioChannel,
  RadioPodcast,
  RadioTrack,
} from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';

interface HomeViewProps {
  liveChannels: RadioChannel[];
  playlists: RadioChannel[];
  popularTracks: RadioTrack[];
  artists: RadioArtist[];
  podcasts: RadioPodcast[];
  audiobooks: RadioAudiobook[];
  onNavigateTab: (tab: AppTab) => void;
  onOpenDetail: (detail: DetailView) => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  liveChannels,
  playlists,
  popularTracks,
  artists,
  podcasts,
  audiobooks,
  onNavigateTab,
  onOpenDetail,
}) => {
  const { currentItem, isPlaying, playLiveChannel, togglePlay } = usePlayer();

  const heroChannel = liveChannels[0];
  const isHeroPlaying =
    heroChannel && currentItem?.uid === `live:${heroChannel.slug}` && isPlaying;
  const popularPlayables = popularTracks.map(trackToPlayable);

  return (
    <div className="space-y-10">
      {/* Focal Anchor Hero: Featured Live Broadcast */}
      {heroChannel && (
        <section className="relative overflow-hidden rounded-3xl bg-[#121620] text-white min-h-[260px] sm:min-h-[300px] flex items-end shadow-lg">
          <div className="absolute inset-0">
            <Artwork
              src={heroChannel.banner_url}
              alt={heroChannel.name}
              className="w-full h-full"
              rounded="rounded-none"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-[#0B0D11] via-[#0B0D11]/70 to-[#0B0D11]/25" />
            <div className="absolute inset-0 bg-gradient-to-l from-[#0B0D11]/85 via-[#0B0D11]/35 to-transparent" />
          </div>

          <div className="relative z-10 w-full p-6 sm:p-8 flex flex-col lg:flex-row lg:items-end justify-between gap-6">
            <div className="max-w-xl space-y-3">
              <div className="flex items-center gap-2 text-xs font-semibold text-amber-400">
                <Radio className="w-4 h-4 shrink-0" />
                <span>پخش زنده رادیو صالح‌بازار</span>
                {heroChannel.style && (
                  <>
                    <span aria-hidden="true">·</span>
                    <span className="text-zinc-300 font-normal">{heroChannel.style}</span>
                  </>
                )}
              </div>

              <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight text-white [text-wrap:balance]">
                {heroChannel.name}
              </h1>

              {heroChannel.description && (
                <p className="text-sm sm:text-base text-zinc-300 leading-relaxed line-clamp-2">
                  {heroChannel.description}
                </p>
              )}

              <div className="flex flex-wrap items-center gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => {
                    if (currentItem?.uid === `live:${heroChannel.slug}`) {
                      togglePlay();
                    } else {
                      playLiveChannel(heroChannel);
                    }
                  }}
                  className="min-h-[46px] inline-flex items-center gap-2.5 rounded-xl bg-amber-500 px-6 py-2.5 text-sm font-bold text-zinc-950 hover:bg-amber-400 active:scale-[0.98] transition-all shadow-lg shadow-amber-500/20 whitespace-nowrap shrink-0 cursor-pointer"
                >
                  {isHeroPlaying ? (
                    <>
                      <Pause className="w-4 h-4 fill-zinc-950" />
                      <span>توقف پخش زنده</span>
                    </>
                  ) : (
                    <>
                      <Play className="w-4 h-4 fill-zinc-950" />
                      <span>شروع پخش زنده</span>
                    </>
                  )}
                </button>

                <button
                  type="button"
                  onClick={() => onNavigateTab('live')}
                  className="min-h-[46px] inline-flex items-center gap-1.5 rounded-xl bg-white/10 hover:bg-white/18 backdrop-blur-md px-4 py-2.5 text-sm font-semibold text-white transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  <span>همه کانال‌های زنده</span>
                  <ChevronLeft className="w-4 h-4" />
                </button>
              </div>
            </div>

            {/* Quick station switcher on desktop */}
            {liveChannels.length > 1 && (
              <div className="hidden lg:flex flex-col gap-2 w-64 shrink-0 bg-black/35 backdrop-blur-md rounded-2xl p-3 border border-white/10">
                <p className="text-xs font-semibold text-zinc-400 px-2 pb-1">
                  کانال‌های آماده پخش
                </p>
                {liveChannels.slice(1, 4).map((ch) => {
                  const active = currentItem?.uid === `live:${ch.slug}`;
                  return (
                    <button
                      key={ch.id}
                      type="button"
                      onClick={() =>
                        active ? togglePlay() : playLiveChannel(ch)
                      }
                      className={`flex items-center gap-2.5 p-2 rounded-xl text-right transition-colors cursor-pointer ${
                        active
                          ? 'bg-amber-500/20 text-amber-300'
                          : 'hover:bg-white/10 text-zinc-100'
                      }`}
                    >
                      <Artwork
                        src={ch.banner_url}
                        alt={ch.name}
                        className="w-9 h-9 shrink-0"
                        rounded="rounded-lg"
                      />
                      <div className="min-w-0 flex-1">
                        <p className="text-xs font-bold truncate">{ch.name}</p>
                        <p className="text-[11px] text-zinc-400 truncate">
                          {ch.style || 'رادیو زنده'}
                        </p>
                      </div>
                      <Play className="w-3.5 h-3.5 shrink-0 fill-current opacity-80" />
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </section>
      )}

      {/* Live Radio Stations Strip */}
      {liveChannels.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-xl font-extrabold text-zinc-900 dark:text-zinc-100">
              کانال‌های رادیو زنده
            </h2>
            <button
              type="button"
              onClick={() => onNavigateTab('live')}
              className="text-xs font-semibold text-amber-600 dark:text-amber-400 hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <span>مشاهده همه</span>
              <ChevronLeft className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
            {liveChannels.slice(0, 5).map((ch) => {
              const isCurrent = currentItem?.uid === `live:${ch.slug}`;
              const activePlaying = isCurrent && isPlaying;
              return (
                <button
                  key={ch.id}
                  type="button"
                  onClick={() => (isCurrent ? togglePlay() : playLiveChannel(ch))}
                  className={`group text-right rounded-2xl p-3 transition-colors border cursor-pointer ${
                    isCurrent
                      ? 'bg-amber-500/10 border-amber-500/40'
                      : 'bg-white dark:bg-[#13161D] border-zinc-200/80 dark:border-zinc-800/80 hover:border-zinc-300 dark:hover:border-zinc-700'
                  }`}
                >
                  <div className="relative mb-3">
                    <Artwork
                      src={ch.banner_url}
                      mosaic={ch.banner_covers}
                      alt={ch.name}
                      className="w-full aspect-square"
                      rounded="rounded-xl"
                    />
                    <div
                      className={`absolute bottom-2.5 left-2.5 w-10 h-10 rounded-full bg-amber-500 text-zinc-950 flex items-center justify-center shadow-lg transition-all ${
                        activePlaying
                          ? 'opacity-100 scale-100'
                          : 'opacity-90 group-hover:scale-105'
                      }`}
                    >
                      {activePlaying ? (
                        <Pause className="w-4 h-4 fill-zinc-950" />
                      ) : (
                        <Play className="w-4 h-4 fill-zinc-950" />
                      )}
                    </div>
                  </div>
                  <p className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                    {ch.name}
                  </p>
                  <p className="text-xs text-zinc-500 dark:text-zinc-400 mt-0.5 truncate">
                    {activePlaying ? 'در حال پخش زنده' : ch.style || 'کانال زنده'}
                  </p>
                </button>
              );
            })}
          </div>
        </section>
      )}

      {/* Curated Playlists */}
      {playlists.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-xl font-extrabold text-zinc-900 dark:text-zinc-100">
              پلی‌لیست‌های برگزیده
            </h2>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
            {playlists.slice(0, 10).map((pl) => (
              <button
                key={pl.id}
                type="button"
                onClick={() =>
                  onOpenDetail({
                    type: 'playlist',
                    slug: pl.slug,
                    title: pl.name,
                    channel: pl,
                  })
                }
                className="group text-right rounded-2xl p-3 bg-white dark:bg-[#13161D] border border-zinc-200/80 dark:border-zinc-800/80 hover:border-zinc-300 dark:hover:border-zinc-700 transition-colors cursor-pointer"
              >
                <div className="mb-3 overflow-hidden rounded-xl">
                  <Artwork
                    src={pl.banner_url}
                    mosaic={pl.banner_covers}
                    alt={pl.name}
                    className="w-full aspect-square group-hover:scale-[1.03] transition-transform duration-200"
                    rounded="rounded-xl"
                  />
                </div>
                <p className="text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                  {pl.name}
                </p>
                <p className="text-xs text-zinc-500 dark:text-zinc-400 mt-0.5 truncate">
                  {pl.style || 'پلی‌لیست منتخب'}
                </p>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Popular Tracks */}
      {popularPlayables.length > 0 && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-xl font-extrabold text-zinc-900 dark:text-zinc-100">
              محبوب‌ترین آهنگ‌ها
            </h2>
            <span className="text-xs text-zinc-500 dark:text-zinc-400">
              پربازدیدترین قطعات رادیو صالح‌بازار
            </span>
          </div>

          <div className="grid grid-cols-1 xl:grid-cols-2 gap-x-6 gap-y-1">
            {popularPlayables.slice(0, 12).map((item, idx) => (
              <TrackRow
                key={item.uid}
                item={item}
                index={idx}
                queue={popularPlayables}
                onArtistClick={(slug, name) =>
                  onOpenDetail({ type: 'artist', slug, title: name })
                }
              />
            ))}
          </div>
        </section>
      )}

      {/* Popular Artists */}
      {artists.length > 0 && (
        <section className="space-y-4">
          <h2 className="text-xl font-extrabold text-zinc-900 dark:text-zinc-100">
            هنرمندان محبوب
          </h2>
          <div className="flex gap-4 overflow-x-auto pb-2 no-scrollbar">
            {artists.slice(0, 12).map((artist) => (
              <button
                key={artist.id}
                type="button"
                onClick={() =>
                  onOpenDetail({ type: 'artist', slug: artist.slug, title: artist.name })
                }
                className="group w-28 sm:w-32 shrink-0 text-center space-y-2.5 cursor-pointer"
              >
                <Artwork
                  src={artist.image_url}
                  alt={artist.name}
                  className="w-28 h-28 sm:w-32 sm:h-32 group-hover:scale-[1.03] transition-transform duration-200"
                  rounded="rounded-full"
                />
                <div>
                  <p className="text-xs sm:text-sm font-bold text-zinc-900 dark:text-zinc-100 truncate">
                    {artist.name}
                  </p>
                  {artist.tracks_count ? (
                    <p className="text-[11px] text-zinc-500 dark:text-zinc-400 mt-0.5">
                      {formatPersianCount(artist.tracks_count)} قطعه
                    </p>
                  ) : null}
                </div>
              </button>
            ))}
          </div>
        </section>
      )}

      {/* Podcasts & Audiobooks Preview */}
      {(podcasts.length > 0 || audiobooks.length > 0) && (
        <section className="space-y-4">
          <div className="flex items-center justify-between gap-4">
            <h2 className="text-xl font-extrabold text-zinc-900 dark:text-zinc-100">
              پادکست‌ها و کتاب‌های صوتی
            </h2>
            <button
              type="button"
              onClick={() => onNavigateTab('spoken')}
              className="text-xs font-semibold text-amber-600 dark:text-amber-400 hover:underline flex items-center gap-1 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <span>مشاهده همه</span>
              <ChevronLeft className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-5 gap-4">
            {podcasts.slice(0, 3).map((pod) => (
              <button
                key={`pod-${pod.id}`}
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
                <p className="text-xs text-zinc-500 dark:text-zinc-400 mt-0.5 truncate">
                  پادکست
                  {pod.episode_count ? ` · ${formatPersianCount(pod.episode_count)} اپیزود` : ''}
                </p>
              </button>
            ))}

            {audiobooks.slice(0, 2).map((book) => (
              <button
                key={`ab-${book.id}`}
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
                <p className="text-xs text-zinc-500 dark:text-zinc-400 mt-0.5 truncate">
                  کتاب صوتی
                  {book.chapter_count ? ` · ${formatPersianCount(book.chapter_count)} فصل` : ''}
                </p>
              </button>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
