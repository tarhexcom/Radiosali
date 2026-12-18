import React from 'react';
import { ExternalLink, Sparkles } from 'lucide-react';
import type { AppTab, CentralBannerSlot } from '../types/radio';
import { Artwork } from './Artwork';

interface BannerSlotProps {
  slot?: CentralBannerSlot | null;
  layout?: 'card' | 'wide';
  onNavigateTab: (tab: AppTab) => void;
}

export const BannerSlot: React.FC<BannerSlotProps> = ({
  slot,
  layout = 'card',
  onNavigateTab,
}) => {
  if (!slot || !slot.enabled) return null;

  const isCustomImageOnly = slot.variant === 'custom' && Boolean(slot.imageUrl);
  const isMint = slot.variant === 'mint';

  const bgClass = isMint
    ? 'bg-gradient-to-br from-[#28A88F] via-[#39C9AD] to-[#54D5BD] shadow-[0_10px_28px_rgba(57,201,173,0.20)]'
    : 'bg-gradient-to-br from-[#6858C8] via-[#8171D9] to-[#9889E8] shadow-[0_10px_28px_rgba(129,113,217,0.20)]';

  const handleInternalClick = () => {
    if (slot.targetTab) {
      onNavigateTab(slot.targetTab);
    }
  };

  const innerContent = isCustomImageOnly ? (
    <div
      data-banner-slot={slot.slotId}
      className={`relative overflow-hidden rounded-3xl rs-card transition-transform duration-200 hover:-translate-y-0.5 ${
        layout === 'wide' ? 'min-h-[120px] sm:min-h-[144px]' : 'min-h-[150px]'
      }`}
    >
      <img
        src={slot.imageUrl!}
        alt={slot.title}
        referrerPolicy="no-referrer"
        className="w-full h-full object-cover block"
      />
    </div>
  ) : (
    <div
      data-banner-slot={slot.slotId}
      className={`relative overflow-hidden rounded-3xl ${bgClass} text-white p-5 sm:p-6 flex items-center justify-between gap-4 transition-transform duration-200 hover:-translate-y-0.5 ${
        layout === 'wide' ? 'min-h-[124px]' : 'min-h-[152px]'
      }`}
    >
      <div className="min-w-0 flex-1 space-y-1.5 relative z-10">
        {slot.label && (
          <p className="text-[11px] font-bold text-white/80 flex items-center gap-1.5">
            <Sparkles className="w-3 h-3 shrink-0" />
            <span>{slot.label}</span>
          </p>
        )}
        <h3 className="text-base sm:text-lg font-extrabold leading-snug line-clamp-2">
          {slot.title}
        </h3>
        {slot.subtitle && (
          <p className="text-xs text-white/85 line-clamp-2 sm:line-clamp-1">{slot.subtitle}</p>
        )}
        {slot.ctaText && (
          <div className="pt-1.5">
            <span className="inline-flex items-center gap-1.5 px-4 py-1.5 rounded-full bg-white text-[#22242B] text-xs font-extrabold shadow-xs whitespace-nowrap">
              <span>{slot.ctaText}</span>
              {slot.linkUrl && <ExternalLink className="w-3 h-3" />}
            </span>
          </div>
        )}
      </div>

      {slot.imageUrl && (
        <div className="w-24 h-24 sm:w-28 sm:h-28 shrink-0 rounded-2xl overflow-hidden bg-white/15 ring-1 ring-white/25 shadow-lg relative z-10">
          <Artwork
            src={slot.imageUrl}
            alt={slot.title}
            className="w-full h-full"
            rounded="rounded-2xl"
          />
        </div>
      )}
    </div>
  );

  if (slot.linkUrl) {
    return (
      <a
        href={slot.linkUrl}
        target="_blank"
        rel="noopener noreferrer"
        className="block"
      >
        {innerContent}
      </a>
    );
  }

  if (slot.targetTab) {
    return (
      <button
        type="button"
        onClick={handleInternalClick}
        className="block w-full text-right cursor-pointer"
      >
        {innerContent}
      </button>
    );
  }

  return innerContent;
};
