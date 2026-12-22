import type { PlayableItem, UserPlaylist } from '../types/radio';
import type { ResumeEntry } from '../context/PlayerContext';

export const BACKUP_FORMAT_VERSION = 1;
export const BACKUP_TYPE_TAG = 'radiosali_library_backup';

export interface RadiosaliLibraryBackup {
  type: typeof BACKUP_TYPE_TAG;
  version: number;
  exportedAt: number;
  likedItems: PlayableItem[];
  userPlaylists: UserPlaylist[];
  recentItems?: PlayableItem[];
  pinnedIntlIds?: string[];
  resumeItems?: ResumeEntry[];
}

export interface BackupImportSummary {
  likedAdded: number;
  playlistsAdded: number;
  recentAdded: number;
}

export function createLibraryBackupPayload(input: {
  likedItems: PlayableItem[];
  userPlaylists: UserPlaylist[];
  recentItems: PlayableItem[];
  resumeItems: ResumeEntry[];
}): RadiosaliLibraryBackup {
  return {
    type: BACKUP_TYPE_TAG,
    version: BACKUP_FORMAT_VERSION,
    exportedAt: Date.now(),
    likedItems: input.likedItems,
    userPlaylists: input.userPlaylists,
    recentItems: input.recentItems.slice(0, 30),
    resumeItems: input.resumeItems.slice(0, 16),
  };
}

export function downloadLibraryBackupFile(backup: RadiosaliLibraryBackup): void {
  const json = JSON.stringify(backup, null, 2);
  const blob = new Blob([json], { type: 'application/json;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const datePart = new Date().toISOString().slice(0, 10);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = `radiosali-backup-${datePart}.json`;
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function isValidPlayable(value: unknown): value is PlayableItem {
  if (!value || typeof value !== 'object') return false;
  const v = value as Record<string, unknown>;
  return (
    typeof v.uid === 'string' &&
    v.uid.length > 0 &&
    typeof v.title === 'string' &&
    typeof v.artist === 'string' &&
    typeof v.url === 'string'
  );
}

function isValidPlaylist(value: unknown): value is UserPlaylist {
  if (!value || typeof value !== 'object') return false;
  const v = value as Record<string, unknown>;
  return (
    typeof v.id === 'string' &&
    v.id.length > 0 &&
    typeof v.name === 'string' &&
    Array.isArray(v.items)
  );
}

export function parseLibraryBackupJson(raw: string): RadiosaliLibraryBackup {
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    throw new Error('فایل انتخاب‌شده JSON معتبر نیست.');
  }
  if (!parsed || typeof parsed !== 'object') {
    throw new Error('ساختار فایل پشتیبان نامعتبر است.');
  }
  const obj = parsed as Record<string, unknown>;
  if (obj.type !== undefined && obj.type !== BACKUP_TYPE_TAG) {
    throw new Error('این فایل متعلق به پشتیبان رادیو سالی نیست.');
  }

  const likedItems = Array.isArray(obj.likedItems)
    ? obj.likedItems.filter(isValidPlayable)
    : [];

  const userPlaylists = Array.isArray(obj.userPlaylists)
    ? obj.userPlaylists.filter(isValidPlaylist).map((pl) => ({
        id: pl.id,
        name: pl.name.trim() || 'پلی‌لیست',
        createdAt: typeof pl.createdAt === 'number' ? pl.createdAt : Date.now(),
        items: pl.items.filter(isValidPlayable),
      }))
    : [];

  const recentItems = Array.isArray(obj.recentItems)
    ? obj.recentItems.filter(isValidPlayable).slice(0, 30)
    : [];

  const resumeItems = Array.isArray(obj.resumeItems)
    ? (obj.resumeItems as ResumeEntry[]).filter(
        (r) =>
          Boolean(
            r &&
              typeof r.uid === 'string' &&
              isValidPlayable(r.item) &&
              typeof r.position === 'number' &&
              Number.isFinite(r.position) &&
              r.position >= 5
          )
      )
    : [];

  if (
    likedItems.length === 0 &&
    userPlaylists.length === 0 &&
    recentItems.length === 0 &&
    resumeItems.length === 0
  ) {
    throw new Error('هیچ داده قابل بازیابی در این فایل پیدا نشد.');
  }

  return {
    type: BACKUP_TYPE_TAG,
    version: typeof obj.version === 'number' ? obj.version : BACKUP_FORMAT_VERSION,
    exportedAt: typeof obj.exportedAt === 'number' ? obj.exportedAt : Date.now(),
    likedItems,
    userPlaylists,
    recentItems,
    resumeItems,
  };
}
