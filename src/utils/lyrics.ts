import type { LyricLine } from '../types/radio';

export function parseLrcLyrics(raw: string | null | undefined): LyricLine[] {
  if (!raw || !raw.trim()) return [];
  const lines = raw.split(/\r?\n/);
  const parsed: LyricLine[] = [];
  const timeRegex = /\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]/g;

  for (const line of lines) {
    const timestamps: number[] = [];
    let match: RegExpExecArray | null;
    timeRegex.lastIndex = 0;

    while ((match = timeRegex.exec(line)) !== null) {
      const minutes = parseInt(match[1], 10);
      const seconds = parseInt(match[2], 10);
      const msRaw = match[3] || '0';
      const ms = parseInt(msRaw.padEnd(3, '0').slice(0, 3), 10);
      timestamps.push(minutes * 60 + seconds + ms / 1000);
    }

    const text = line.replace(timeRegex, '').trim();
    if (!text) continue;

    if (timestamps.length > 0) {
      for (const t of timestamps) {
        parsed.push({ time: t, text });
      }
    } else if (!/^\[(ti|ar|al|by|offset):/i.test(line.trim())) {
      parsed.push({ time: -1, text });
    }
  }

  return parsed.sort((a, b) => a.time - b.time);
}

export function formatDuration(seconds: number | null | undefined): string {
  if (seconds == null || !Number.isFinite(seconds) || seconds < 0) return '00:00';
  const total = Math.floor(seconds);
  const hrs = Math.floor(total / 3600);
  const mins = Math.floor((total % 3600) / 60);
  const secs = total % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  if (hrs > 0) {
    return `${hrs}:${pad(mins)}:${pad(secs)}`;
  }
  return `${pad(mins)}:${pad(secs)}`;
}

export function formatPersianCount(value: number | null | undefined): string {
  if (value == null || !Number.isFinite(value)) return '۰';
  return new Intl.NumberFormat('fa-IR').format(value);
}
