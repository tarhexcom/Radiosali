import React, { useEffect, useRef, useState } from 'react';
import { ArrowRight, Check, ChevronDown, ChevronUp, Loader2, Play, Share2, Shuffle } from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import {
  chapterToPlayable,
  episodeToPlayable,
  fetchAlbumDetail,
  fetchArtistDetail,
  fetchArtistTracksPage,
  fetchAudiobookDetail,
  fetchGenreDetail,
  fetchPlaylistDetail,
  fetchPodcastDetail,
  trackToPlayable,
} from '../services/radioApi';
import type { DetailView, PlayableItem, RadioAlbum, RadioArtist, RadioChannel } from '../types/radio';
import { formatPersianCount } from '../utils/lyrics';
import { buildDetailShareUrl, shareContent } from '../utils/shareAndLinks';
import { Artwork } from './Artwork';
import { ChannelBannerCard, ChannelBannerHero } from './ChannelBanner';
import { LazySentinel, useLazySlice } from './LazySentinel';
import { MEDIA_GRID_CLASS, MediaCard, PLAYLIST_GRID_CLASS } from './MediaCard';
import { TrackRow } from './TrackRow';

interface DetailPanelProps {
  detail: DetailView;
  allPlaylists?: RadioChannel[];
  onBack: () => void;
  onOpenDetail: (detail: DetailView) => void;
}

export const DetailPanel: React.FC<DetailPanelProps> = ({
  detail,
  allPlaylists = [],
  onBack,
  onOpenDetail,
}) => {
  const { playItem, recordRecentPlaylist } = usePlayer();
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [title, setTitle] = useState(detail.title);
  const [subtitle, setSubtitle] = useState<string>('');
  const [description, setDescription] = useState<string | null>(null);
  const [coverUrl, setCoverUrl] = useState<string | null>(null);
  const [mosaic, setMosaic] = useState<string[] | undefined>(undefined);
  const [playlistChannel, setPlaylistChannel] = useState<RadioChannel | null>(
    detail.type === 'playlist' ? detail.channel ?? null : null
  );
  const [childPlaylists, setChildPlaylists] = useState<RadioChannel[]>([]);
  const [items, setItems] = useState<PlayableItem[]>([]);
  const [albums, setAlbums] = useState<RadioAlbum[]>([]);
  const [similarArtists, setSimilarArtists] = useState<RadioArtist[]>([]);
  const [artistTracksPage, setArtistTracksPage] = useState(1);
  const [artistTracksHasMore, setArtistTracksHasMore] = useState(false);
  const [bioExpanded, setBioExpanded] = useState(false);
  const [bioOverflowing, setBioOverflowing] = useState(false);
  const [shareFeedback, setShareFeedback] = useState<'idle' | 'copied'>('idle');
  const bioRef = useRef<HTMLParagraphElement | null>(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setLoadingMore(false);
    setError(null);
    setItems([]);
    const mergeChildPlaylists = (
      parentChannel: RadioChannel | null,
      apiChildren: RadioChannel[]
    ): RadioChannel[] => {
      const parentId = parentChannel?.id ?? (detail.type === 'playlist' ? detail.channel?.id : undefined);
      const parentSlug = (parentChannel?.slug || (detail.type === 'playlist' ? detail.slug : ''))
        .trim()
        .toLowerCase();
      const seen = new Set<string>();
      const out: RadioChannel[] = [];
      const add = (ch: RadioChannel) => {
        if (!ch || (!ch.slug && !ch.id)) return;
        if (parentId && ch.id === parentId) return;
        if (parentSlug && (ch.slug || '').trim().toLowerCase() === parentSlug) return;
        const key = ch.id ? `id:${ch.id}` : `slug:${(ch.slug || '').trim().toLowerCase()}`;
        if (seen.has(key)) return;
        seen.add(key);
        out.push(ch);
      };
      apiChildren.forEach(add);
      allPlaylists.forEach((candidate) => {
        const matchesId = Boolean(parentId && candidate.parent_id === parentId);
        const matchesSlug = Boolean(
          parentSlug && (candidate.parent_slug || '').trim().toLowerCase() === parentSlug
        );
        if (matchesId || matchesSlug) add(candidate);
      });
      return out;
    };

    if (detail.type === 'playlist') {
      const seedChildren = mergeChildPlaylists(detail.channel ?? null, detail.channel?.children ?? []);
      setChildPlaylists(seedChildren);
    } else {
      setChildPlaylists([]);
    }
    setAlbums([]);
    setSimilarArtists([]);
    setArtistTracksPage(1);
    setArtistTracksHasMore(false);
    setBioExpanded(false);
    setBioOverflowing(false);
    setDescription(null);
    setCoverUrl(null);
    setMosaic(undefined);
    setPlaylistChannel(detail.type === 'playlist' ? detail.channel ?? null : null);
    setTitle(detail.title);
    setSubtitle('');

    async function load() {
      try {
        if (detail.type === 'playlist') {
          const data = await fetchPlaylistDetail(detail.slug);
          if (!active) return;
          setPlaylistChannel(data.channel);
          setChildPlaylists(mergeChildPlaylists(data.channel, data.children));
          setTitle(data.channel.name || detail.title);
          setSubtitle(
            [data.channel.style, `${formatPersianCount(data.tracks.length)} قطعه`]
              .filter(Boolean)
              .join(' · ')
          );
          setDescription(data.channel.description || null);
          setCoverUrl(data.channel.banner_url || null);
          setMosaic(data.channel.banner_covers);
          setItems(
            data.tracks.map((tr) => ({
              ...trackToPlayable(tr),
              channelSlug: data.channel.slug || detail.slug,
              channelName: data.channel.name || detail.title,
            }))
          );
        } else if (detail.type === 'artist') {
          const data = await fetchArtistDetail(detail.slug);
          if (!active) return;
          setTitle(data.name || detail.title);
          setSubtitle(
            [
              data.tracks_count ? `${formatPersianCount(data.tracks_count)} آهنگ` : null,
              data.albums_count ? `${formatPersianCount(data.albums_count)} آلبوم` : null,
              data.singles_count ? `${formatPersianCount(data.singles_count)} تک‌آهنگ` : null,
            ]
              .filter(Boolean)
              .join(' · ')
          );
          setDescription(data.bio || null);
          setCoverUrl(data.image_url || null);
          const initialTracks = (data.tracks || []).map(trackToPlayable);
          setItems(initialTracks);
          setAlbums([...(data.albums || []), ...(data.singles || [])]);
          setSimilarArtists(data.similar_artists || []);
          setArtistTracksPage(data.tracks_meta?.page ?? 1);
          setArtistTracksHasMore(
            Boolean(data.tracks_meta?.has_more) ||
              (typeof data.tracks_count === 'number' && data.tracks_count > initialTracks.length)
          );
        } else if (detail.type === 'album') {
          const data = await fetchAlbumDetail(detail.slug);
          if (!active) return;
          setTitle(data.title || detail.title);
          const artistNames = data.artists?.map((a) => a.name).join('، ');
          setSubtitle(
            [
              artistNames,
              `${formatPersianCount(data.tracks?.length || data.tracks_count || 0)} قطعه`,
              data.released_at ? data.released_at.slice(0, 4) : null,
            ]
              .filter(Boolean)
              .join(' · ')
          );
          setCoverUrl(data.image_url || null);
          setItems((data.tracks || []).map(trackToPlayable));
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
  }, [detail, allPlaylists]);

  const handleLoadMoreArtistTracks = async () => {
    if (detail.type !== 'artist' || loadingMore || !artistTracksHasMore) return;
    setLoadingMore(true);
    try {
      const nextPage = artistTracksPage + 1;
      const res = await fetchArtistTracksPage(detail.slug, nextPage, 50);
      const mapped = res.tracks.map(trackToPlayable);
      setItems((prev) => {
        const seen = new Set(prev.map((p) => p.uid));
        const unique = mapped.filter((m) => !seen.has(m.uid));
        return [...prev, ...unique];
      });
      setArtistTracksPage(nextPage);
      setArtistTracksHasMore(res.hasMore && res.tracks.length > 0);
    } catch {
      setArtistTracksHasMore(false);
    } finally {
      setLoadingMore(false);
    }
  };

  const handlePlayAll = () => {
    if (items.length > 0) {
      if (detail.type === 'playlist') recordRecentPlaylist(detail.slug);
      playItem(items[0], items);
    }
  };

  const handleShufflePlay = () => {
    if (items.length === 0) return;
    if (detail.type === 'playlist') recordRecentPlaylist(detail.slug);
    const shuffled = [...items].sort(() => Math.random() - 0.5);
    playItem(shuffled[0], shuffled);
  };

  const openArtist = (slug: string, name: string) =>
    onOpenDetail({ type: 'artist', slug, title: name });

  const detailKey = `${detail.type}:${detail.slug}`;
  const itemsSlice = useLazySlice(items, 25, 25, detailKey);
  const childPlaylistsSlice = useLazySlice(childPlaylists, 16, 16, detailKey);
  const albumsSlice = useLazySlice(albums, 15, 15, detailKey);

  const handleItemsLoadMore = () => {
    if (itemsSlice.hasMore) {
      itemsSlice.loadMore();
    } else if (detail.type === 'artist' && artistTracksHasMore) {
      void handleLoadMoreArtistTracks();
    }
  };

  useEffect(() => {
    if (bioExpanded || !description) return;
    const measure = () => {
      const el = bioRef.current;
      if (!el) return;
      setBioOverflowing(el.scrollHeight > el.clientHeight + 2);
    };
    measure();
    const raf = window.requestAnimationFrame(measure);
    window.addEventListener('resize', measure);
    return () => {
      window.cancelAnimationFrame(raf);
      window.removeEventListener('resize', measure);
    };
  }, [bioExpanded, description, detailKey]);

  const canExpandBio = Boolean(description && (bioOverflowing || bioExpanded || description.length > 140));
  const expandLabel = detail.type === 'artist' ? 'مشاهده کامل بیوگرافی' : 'مشاهده کامل توضیحات';

  const handleShare = async () => {
    const url = buildDetailShareUrl(detail);
    const result = await shareContent({
      title: title || detail.title,
      text: `در رادیوسالی بشنوید: ${title || detail.title}`,
      url,
    });
    if (result === 'copied') {
      setShareFeedback('copied');
      window.setTimeout(() => setShareFeedback('idle'), 2000);
    }
  };

  return (
    <div className="space-y-8">
      <div className="flex items-center justify-between gap-3">
        <button
          type="button"
          onClick={onBack}
          className="min-h-[44px] inline-flex items-center gap-2 text-sm font-semibold text-zinc-600 dark:text-zinc-300 hover:text-zinc-950 dark:hover:text-white transition-colors cursor-pointer"
        >
          <ArrowRight className="w-4 h-4 ltr:rotate-180" />
          <span>بازگشت</span>
        </button>

        <button
          type="button"
          onClick={() => void handleShare()}
          aria-label="اشتراک‌گذاری"
          className="min-h-[40px] inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-bold border border-[#EEEEF2] dark:border-zinc-800 bg-white dark:bg-[#13161D] text-zinc-700 dark:text-zinc-200 hover:border-[#39C9AD] hover:text-[#28A88F] dark:hover:text-[#54D5BD] transition-colors cursor-pointer"
        >
          {shareFeedback === 'copied' ? (
            <>
              <Check className="w-3.5 h-3.5 text-[#39C9AD]" />
              <span>لینک کپی شد</span>
            </>
          ) : (
            <>
              <Share2 className="w-3.5 h-3.5" />
              <span>اشتراک‌گذاری</span>
            </>
          )}
        </button>
      </div>

      {/* Dedicated Bespoke Hero Banner for Playlists, or Editorial Header for other entities */}
      {detail.type === 'playlist' && playlistChannel ? (
        <ChannelBannerHero
          channel={playlistChannel}
          tracksCount={items.length}
          childrenCount={childPlaylists.length}
          onPlayAll={handlePlayAll}
          onShufflePlay={handleShufflePlay}
          onOpenParent={(parent) =>
            onOpenDetail({ type: 'playlist', slug: parent.slug, title: parent.name })
          }
        />
      ) : (
        <div className="flex flex-col sm:flex-row items-start sm:items-end gap-6 pb-6 border-b border-[#EEEEF2] dark:border-zinc-800/80">
          <div className="w-40 h-40 sm:w-48 sm:h-48 shrink-0">
            <Artwork
              src={coverUrl}
              mosaic={mosaic}
              alt={title}
              className="w-full h-full shadow-xl shadow-black/15"
              rounded={detail.type === 'artist' ? 'rounded-full' : 'rounded-3xl'}
            />
          </div>

          <div className="min-w-0 flex-1 space-y-3">
            <p className="text-xs font-bold text-[#39C9AD]">
              {detail.type === 'playlist'
                ? 'پلی‌لیست radiosali'
                : detail.type === 'artist'
                ? 'هنرمند'
                : detail.type === 'album'
                ? 'آلبوم موسیقی'
                : detail.type === 'podcast'
                ? 'پادکست'
                : detail.type === 'audiobook'
                ? 'کتاب صوتی'
                : 'سبک موسیقی'}
            </p>
            <h1 className="text-2xl sm:text-4xl font-extrabold text-[#22242B] dark:text-zinc-50 [text-wrap:balance]">
              {title}
            </h1>
            {subtitle && <p className="text-sm text-[#9297A3] dark:text-zinc-400">{subtitle}</p>}
            {description && (
              <div className="max-w-2xl space-y-1.5">
                <p
                  ref={bioRef}
                  role={canExpandBio ? 'button' : undefined}
                  tabIndex={canExpandBio ? 0 : undefined}
                  aria-expanded={canExpandBio ? bioExpanded : undefined}
                  onClick={() => {
                    if (canExpandBio) setBioExpanded((prev) => !prev);
                  }}
                  onKeyDown={(e) => {
                    if (canExpandBio && (e.key === 'Enter' || e.key === ' ')) {
                      e.preventDefault();
                      setBioExpanded((prev) => !prev);
                    }
                  }}
                  className={`text-sm text-[#22242B]/85 dark:text-zinc-300 leading-relaxed whitespace-pre-line ${
                    bioExpanded ? '' : 'line-clamp-3'
                  } ${canExpandBio ? 'cursor-pointer hover:text-[#22242B] dark:hover:text-white transition-colors' : ''}`}
                >
                  {description}
                </p>
                {canExpandBio && (
                  <button
                    type="button"
                    onClick={() => setBioExpanded((prev) => !prev)}
                    className="inline-flex items-center gap-1 text-xs font-bold text-[#39C9AD] hover:text-[#28A88F] dark:hover:text-[#54D5BD] transition-colors cursor-pointer"
                  >
                    <span>{bioExpanded ? 'بستن' : expandLabel}</span>
                    {bioExpanded ? (
                      <ChevronUp className="w-3.5 h-3.5 shrink-0" />
                    ) : (
                      <ChevronDown className="w-3.5 h-3.5 shrink-0" />
                    )}
                  </button>
                )}
              </div>
            )}

            {items.length > 0 && (
              <div className="flex flex-wrap items-center gap-2.5 sm:gap-3 pt-2 w-full sm:w-auto">
                <button
                  type="button"
                  onClick={handlePlayAll}
                  className="min-h-[44px] flex-1 sm:flex-initial inline-flex items-center justify-center gap-2 rounded-full bg-[#39C9AD] px-5 sm:px-6 py-2.5 text-sm font-bold text-white hover:bg-[#54D5BD] active:scale-[0.98] transition-all whitespace-nowrap shrink-0 cursor-pointer shadow-sm shadow-[#39C9AD]/25"
                >
                  <Play className="w-4 h-4 fill-white shrink-0" />
                  <span>پخش همه</span>
                </button>
                <button
                  type="button"
                  onClick={handleShufflePlay}
                  className="min-h-[44px] flex-1 sm:flex-initial inline-flex items-center justify-center gap-2 rounded-full bg-[#F0EDFC] dark:bg-[#8171D9]/20 border border-[#8171D9]/20 dark:border-[#8171D9]/35 px-5 py-2.5 text-sm font-bold text-[#8171D9] dark:text-[#B5A9F4] hover:bg-[#E4DEFA] dark:hover:bg-[#8171D9]/30 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  <Shuffle className="w-4 h-4 shrink-0" />
                  <span>پخش تصادفی</span>
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Loading / Error / Sub-Playlists & Tracks */}
      {loading ? (
        <div className="py-16 flex items-center justify-center gap-2.5 text-sm text-[#9297A3]">
          <Loader2 className="w-5 h-5 animate-spin text-[#39C9AD]" />
          <span>در حال دریافت فهرست از radiosali...</span>
        </div>
      ) : error ? (
        <div className="rounded-2xl bg-red-500/10 border border-red-500/20 p-5 text-sm text-red-600 dark:text-red-400">
          {error}
        </div>
      ) : (
        <>
          {/* Child Sub-Playlists Grid (for Parent Hubs) */}
          {childPlaylists.length > 0 && (
            <section className="space-y-4">
              <div className="flex items-center justify-between gap-4">
                <h2 className="text-lg sm:text-xl font-extrabold text-[#22242B] dark:text-zinc-100">
                  پلی‌لیست‌های زیرمجموعه ({formatPersianCount(childPlaylists.length)})
                </h2>
                <span className="text-xs text-[#9297A3]">
                  برای مشاهده قطعات هر زیرمجموعه روی آن کلیک کنید
                </span>
              </div>

              <div className={PLAYLIST_GRID_CLASS}>
                {childPlaylistsSlice.visibleItems.map((child) => (
                  <ChannelBannerCard
                    key={child.id}
                    channel={child}
                    onClick={() =>
                      onOpenDetail({
                        type: 'playlist',
                        slug: child.slug,
                        title: child.name,
                        channel: child,
                      })
                    }
                  />
                ))}
              </div>
              <LazySentinel
                hasMore={childPlaylistsSlice.hasMore}
                onLoadMore={childPlaylistsSlice.loadMore}
                label="نمایش پلی‌لیست‌های بیشتر"
              />
            </section>
          )}

          {items.length > 0 && (
            <section className="space-y-3">
              {(detail.type === 'artist' || childPlaylists.length > 0) && (
                <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
                  آهنگ‌ها ({formatPersianCount(items.length)})
                </h2>
              )}
              <div className="rounded-3xl rs-card p-2 sm:p-4 space-y-1">
                {itemsSlice.visibleItems.map((item, idx) => (
                  <TrackRow
                    key={`${item.uid}-${idx}`}
                    item={item}
                    index={idx}
                    queue={items}
                    onArtistClick={openArtist}
                  />
                ))}
              </div>

              <LazySentinel
                hasMore={itemsSlice.hasMore || (detail.type === 'artist' && artistTracksHasMore)}
                loading={loadingMore}
                onLoadMore={handleItemsLoadMore}
                label="نمایش موارد بیشتر"
                loadingLabel="در حال دریافت آثار بیشتر..."
              />
            </section>
          )}

          {items.length === 0 && albums.length === 0 && childPlaylists.length === 0 && (
            <p className="py-14 text-center text-sm text-[#9297A3]">
              هیچ قطعه‌ای برای نمایش در این بخش یافت نشد.
            </p>
          )}

          {/* Artist Albums & Singles */}
          {albums.length > 0 && (
            <section className="pt-6 border-t border-[#EEEEF2] dark:border-zinc-800/80 space-y-4">
              <h2 className="text-lg font-extrabold text-[#22242B] dark:text-zinc-100">
                آلبوم‌ها و تک‌آهنگ‌ها ({formatPersianCount(albums.length)})
              </h2>
              <div className={MEDIA_GRID_CLASS}>
                {albumsSlice.visibleItems.map((alb) => (
                  <MediaCard
                    key={alb.id}
                    image={alb.image_url}
                    title={alb.title}
                    subtitle={
                      alb.is_single
                        ? 'تک‌آهنگ'
                        : alb.tracks_count
                        ? `${formatPersianCount(alb.tracks_count)} قطعه`
                        : 'آلبوم'
                    }
                    showPlayButton
                    onClick={() =>
                      onOpenDetail({ type: 'album', slug: alb.slug, title: alb.title })
                    }
                  />
                ))}
              </div>
              <LazySentinel
                hasMore={albumsSlice.hasMore}
                onLoadMore={albumsSlice.loadMore}
                label="نمایش آلبوم‌های بیشتر"
              />
            </section>
          )}
        </>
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
                onClick={() => openArtist(artist.slug, artist.name)}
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
