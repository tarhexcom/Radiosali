import React, { useEffect, useRef, useState } from 'react';
import { Loader2 } from 'lucide-react';

interface LazySentinelProps {
  hasMore: boolean;
  loading?: boolean;
  onLoadMore: () => void;
  label?: string;
  loadingLabel?: string;
  rootMargin?: string;
}

/**
 * Triggers `onLoadMore` automatically when scrolled near the viewport using IntersectionObserver.
 * Keeps a compact manual fallback button for browsers/viewports where scrolling stalls.
 */
export const LazySentinel: React.FC<LazySentinelProps> = ({
  hasMore,
  loading = false,
  onLoadMore,
  label = 'نمایش موارد بیشتر',
  loadingLabel = 'در حال بارگذاری...',
  rootMargin = '280px',
}) => {
  const ref = useRef<HTMLDivElement | null>(null);
  const callbackRef = useRef(onLoadMore);
  callbackRef.current = onLoadMore;

  useEffect(() => {
    if (!hasMore || loading) return;
    const el = ref.current;
    if (!el || typeof IntersectionObserver === 'undefined') return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          callbackRef.current();
        }
      },
      { rootMargin }
    );
    observer.observe(el);
    return () => observer.disconnect();
  }, [hasMore, loading, rootMargin]);

  if (!hasMore && !loading) return null;

  return (
    <div ref={ref} className="pt-4 pb-2 flex justify-center">
      {loading ? (
        <div className="min-h-[40px] inline-flex items-center gap-2 text-xs font-semibold text-[#9297A3] dark:text-zinc-400">
          <Loader2 className="w-4 h-4 animate-spin text-[#39C9AD]" />
          <span>{loadingLabel}</span>
        </div>
      ) : (
        <button
          type="button"
          onClick={onLoadMore}
          className="min-h-[40px] px-5 rounded-full rs-card text-xs font-bold text-[#22242B] dark:text-zinc-200 hover:border-[#39C9AD] transition-colors cursor-pointer"
        >
          {label}
        </button>
      )}
    </div>
  );
};

/**
 * Progressively slices large client-side arrays so the DOM only renders items near the viewport.
 */
export function useLazySlice<T>(
  items: T[],
  initialCount = 24,
  step = 24,
  resetKey?: string | number
) {
  const [visibleCount, setVisibleCount] = useState(initialCount);

  useEffect(() => {
    setVisibleCount(initialCount);
  }, [initialCount, resetKey]);

  const clampedCount = Math.min(visibleCount, items.length);
  const visibleItems = items.slice(0, clampedCount);
  const hasMore = clampedCount < items.length;

  const loadMore = () => {
    setVisibleCount((prev) => Math.min(prev + step, items.length));
  };

  return { visibleItems, hasMore, loadMore, visibleCount: clampedCount };
}
