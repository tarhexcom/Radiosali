import React, { useState } from 'react';
import { FALLBACK_ARTWORK } from '../services/radioApi';

interface ArtworkProps {
  src?: string | null;
  mosaic?: string[];
  alt: string;
  className?: string;
  rounded?: string;
}

export const Artwork: React.FC<ArtworkProps> = ({
  src,
  mosaic,
  alt,
  className = 'w-full aspect-square',
  rounded = 'rounded-xl',
}) => {
  const [failed, setFailed] = useState(false);
  const [mosaicFailed, setMosaicFailed] = useState<Record<number, boolean>>({});

  // Render 2x2 mosaic for curated playlists without a dedicated banner_url
  if (!src && mosaic && mosaic.length >= 4) {
    const tiles = mosaic.slice(0, 4);
    return (
      <div
        className={`relative overflow-hidden bg-zinc-200 dark:bg-zinc-900 grid grid-cols-2 grid-rows-2 ${rounded} ${className}`}
      >
        {tiles.map((tileUrl, idx) => (
          <img
            key={`${tileUrl}-${idx}`}
            src={mosaicFailed[idx] ? FALLBACK_ARTWORK : tileUrl}
            alt={idx === 0 ? alt : ''}
            loading="lazy"
            decoding="async"
            referrerPolicy="no-referrer"
            onError={() => setMosaicFailed((prev) => ({ ...prev, [idx]: true }))}
            className="w-full h-full object-cover"
          />
        ))}
      </div>
    );
  }

  const effectiveSrc = !failed && src ? src : FALLBACK_ARTWORK;

  return (
    <div className={`relative overflow-hidden bg-zinc-200 dark:bg-zinc-900 ${rounded} ${className}`}>
      <img
        src={effectiveSrc}
        alt={alt}
        loading="lazy"
        decoding="async"
        referrerPolicy="no-referrer"
        onError={() => {
          if (!failed) setFailed(true);
        }}
        className="w-full h-full object-cover"
      />
    </div>
  );
};
