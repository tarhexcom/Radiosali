const OFFLINE_CACHE_NAME = 'radiosali-offline-audio-v1';

export function offlineCacheKey(uid: string): string {
  return `https://radiosali.offline/audio/${encodeURIComponent(uid)}`;
}

export async function saveBlobToOfflineCache(uid: string, blob: Blob): Promise<void> {
  if (typeof caches === 'undefined') return;
  const cache = await caches.open(OFFLINE_CACHE_NAME);
  const response = new Response(blob, {
    status: 200,
    headers: {
      'Content-Type': blob.type || 'audio/mpeg',
      'Content-Length': String(blob.size),
    },
  });
  await cache.put(offlineCacheKey(uid), response);
}

export async function getOfflineAudioObjectUrl(uid: string): Promise<string | null> {
  if (typeof caches === 'undefined') return null;
  try {
    const cache = await caches.open(OFFLINE_CACHE_NAME);
    const match = await cache.match(offlineCacheKey(uid));
    if (!match) return null;
    const blob = await match.blob();
    if (!blob || blob.size === 0) return null;
    return URL.createObjectURL(blob);
  } catch {
    return null;
  }
}

export async function deleteFromOfflineCache(uid: string): Promise<void> {
  if (typeof caches === 'undefined') return;
  try {
    const cache = await caches.open(OFFLINE_CACHE_NAME);
    await cache.delete(offlineCacheKey(uid));
  } catch {
    // ignore
  }
}

export async function clearOfflineCache(): Promise<void> {
  if (typeof caches === 'undefined') return;
  try {
    await caches.delete(OFFLINE_CACHE_NAME);
  } catch {
    // ignore
  }
}

export function formatBytes(bytes: number): string {
  if (!bytes || bytes <= 0) return '۰ بایت';
  if (bytes < 1024 * 1024) {
    return `${Math.round(bytes / 1024)} کیلوبایت`;
  }
  return `${(bytes / (1024 * 1024)).toFixed(1)} مگابایت`;
}
