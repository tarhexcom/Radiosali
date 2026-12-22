import type { DetailView, PlayableItem } from '../types/radio';

export type DeepLinkTarget =
  | { type: 'playlist' | 'artist' | 'album' | 'podcast' | 'audiobook' | 'genre'; slug: string; title: string }
  | { type: 'live'; slug: string; title: string };

const ALLOWED_TYPES = new Set([
  'playlist',
  'artist',
  'album',
  'podcast',
  'audiobook',
  'genre',
  'live',
]);

export function buildDeepLinkUrl(target: DeepLinkTarget): string {
  const origin =
    typeof window !== 'undefined' && window.location?.origin
      ? window.location.origin
      : 'https://radiosali.app';
  const params = new URLSearchParams({
    type: target.type,
    slug: target.slug,
  });
  if (target.title.trim()) {
    params.set('title', target.title.trim());
  }
  return `${origin}/?${params.toString()}`;
}

export function buildDetailShareUrl(detail: DetailView): string {
  return buildDeepLinkUrl({
    type: detail.type,
    slug: detail.slug,
    title: detail.title,
  });
}

export function buildPlayableSharePayload(item: PlayableItem): {
  title: string;
  text: string;
  url: string;
} {
  const origin =
    typeof window !== 'undefined' && window.location?.origin
      ? window.location.origin
      : 'https://radiosali.app';
  let url = origin;
  if (item.kind === 'live' && item.channelSlug) {
    url = buildDeepLinkUrl({
      type: 'live',
      slug: item.channelSlug,
      title: item.channelName || item.title,
    });
  } else if (item.channelSlug) {
    url = buildDeepLinkUrl({
      type: 'playlist',
      slug: item.channelSlug,
      title: item.channelName || item.title,
    });
  } else if (item.artistSlug) {
    url = buildDeepLinkUrl({
      type: 'artist',
      slug: item.artistSlug,
      title: item.artist,
    });
  }

  const label = item.artist ? `${item.title} — ${item.artist}` : item.title;
  return {
    title: item.title,
    text: `در رادیوسالی بشنوید: ${label}`,
    url,
  };
}

export function parseDeepLinkFromSearch(search: string): DeepLinkTarget | null {
  try {
    const params = new URLSearchParams(search);
    const type = (params.get('type') || '').trim().toLowerCase();
    const slug = (params.get('slug') || '').trim();
    if (!ALLOWED_TYPES.has(type) || !slug) return null;
    const rawTitle = (params.get('title') || '').trim();
    return {
      type: type as DeepLinkTarget['type'],
      slug,
      title: rawTitle || slug,
    };
  } catch {
    return null;
  }
}

export async function shareContent(payload: {
  title: string;
  text: string;
  url: string;
}): Promise<'shared' | 'copied' | 'failed'> {
  try {
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      await navigator.share({
        title: payload.title,
        text: payload.text,
        url: payload.url,
      });
      return 'shared';
    }
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') {
      return 'shared';
    }
  }

  try {
    if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(payload.url);
      return 'copied';
    }
  } catch {
    // Fallback below
  }

  try {
    const input = document.createElement('textarea');
    input.value = payload.url;
    input.setAttribute('readonly', 'true');
    input.style.position = 'fixed';
    input.style.opacity = '0';
    document.body.appendChild(input);
    input.select();
    const ok = document.execCommand('copy');
    document.body.removeChild(input);
    return ok ? 'copied' : 'failed';
  } catch {
    return 'failed';
  }
}
