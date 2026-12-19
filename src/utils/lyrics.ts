import type { LyricLine } from '../types/radio';

export function parseLrcLyrics(raw: string | null | undefined): LyricLine[] {
  if (!raw || !raw.trim()) return [];
  const normalized = raw.replace(/\\r\\n/g, '\n').replace(/\\n/g, '\n');
  const lines = normalized.split(/\r?\n/);

  let offsetSeconds = 0;
  for (const line of lines) {
    const offsetMatch = line.trim().match(/^\[offset:\s*([+-]?\d+)\s*\]$/i);
    if (offsetMatch) {
      offsetSeconds = parseInt(offsetMatch[1], 10) / 1000;
      break;
    }
  }

  const parsed: LyricLine[] = [];
  // Supports [mm:ss], [mm:ss.xx], [mm:ss.xxx], [mm:ss:xx], [hh:mm:ss.xx]
  const timeRegex = /\[\s*(?:(\d{1,2}):)?(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?\s*\]/g;
  const inlineWordTagRegex = /<\s*\d{1,3}:\d{2}(?:[.:]\d{1,3})?\s*>/g;

  for (const line of lines) {
    const trimmedLine = line.trim();
    if (!trimmedLine) continue;
    if (/^\[(ti|ar|al|au|by|length|re|ve|offset):/i.test(trimmedLine)) continue;

    const timestamps: number[] = [];
    let match: RegExpExecArray | null;
    timeRegex.lastIndex = 0;

    while ((match = timeRegex.exec(line)) !== null) {
      const hours = match[1] ? parseInt(match[1], 10) : 0;
      const minutes = parseInt(match[2], 10);
      const seconds = parseInt(match[3], 10);
      const msRaw = match[4] || '0';
      const ms = parseInt(msRaw.padEnd(3, '0').slice(0, 3), 10);
      const t = Math.max(0, hours * 3600 + minutes * 60 + seconds + ms / 1000 + offsetSeconds);
      timestamps.push(t);
    }

    const text = line
      .replace(timeRegex, '')
      .replace(inlineWordTagRegex, '')
      .trim();

    if (!text) continue;

    if (timestamps.length > 0) {
      for (const t of timestamps) {
        parsed.push({ time: t, text });
      }
    } else {
      parsed.push({ time: -1, text });
    }
  }

  return parsed.sort((a, b) => a.time - b.time);
}

export function hasTimedLyrics(lines: LyricLine[]): boolean {
  return lines.some((line) => line.time >= 0);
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

const RTL_SCRIPT_REGEX = /[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]/g;
const LATIN_SCRIPT_REGEX = /[A-Za-z\u00C0-\u024F\u1E00-\u1EFF]/g;

export function detectTextDir(text: string | null | undefined): 'ltr' | 'rtl' {
  if (!text) return 'rtl';
  const rtlMatches = text.match(RTL_SCRIPT_REGEX);
  const latinMatches = text.match(LATIN_SCRIPT_REGEX);
  const rtlCount = rtlMatches ? rtlMatches.length : 0;
  const latinCount = latinMatches ? latinMatches.length : 0;
  if (latinCount > 0 && latinCount >= rtlCount) return 'ltr';
  return 'rtl';
}

export function detectListDir(
  items: { title: string; artist: string }[] | undefined,
  fallbackItem?: { title: string; artist: string }
): 'ltr' | 'rtl' {
  if (items && items.length > 0) {
    const sample = items.slice(0, 30);
    let ltrCount = 0;
    for (const entry of sample) {
      if (detectTextDir(`${entry.title} ${entry.artist}`) === 'ltr') {
        ltrCount += 1;
      }
    }
    return ltrCount * 2 >= sample.length ? 'ltr' : 'rtl';
  }
  if (fallbackItem) {
    return detectTextDir(`${fallbackItem.title} ${fallbackItem.artist}`);
  }
  return 'rtl';
}

