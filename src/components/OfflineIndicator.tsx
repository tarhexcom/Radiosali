import React from 'react';
import { WifiOff } from 'lucide-react';
import { useOnlineStatus } from '../hooks/useOnlineStatus';

export const OfflineIndicator: React.FC = () => {
  const isOnline = useOnlineStatus();

  if (isOnline) return null;

  return (
    <div
      role="status"
      className="fixed top-4 left-4 z-50 flex items-center gap-2 rounded-full bg-[#22242B] dark:bg-[#39C9AD] px-4 py-2 text-xs font-bold text-white dark:text-zinc-950 shadow-lg"
    >
      <WifiOff className="w-4 h-4 shrink-0 text-[#39C9AD] dark:text-zinc-950" />
      <span>اتصال اینترنت برقرار نیست — پخش از حافظه آفلاین فعال است</span>
    </div>
  );
};
