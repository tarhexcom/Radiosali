import React, { useState } from 'react';
import { Check, ListMusic, Plus, X } from 'lucide-react';
import { usePlayer } from '../context/PlayerContext';
import { Artwork } from './Artwork';

export const PlaylistPickerModal: React.FC = () => {
  const {
    playlistPickerItem,
    setPlaylistPickerItem,
    userPlaylists,
    createUserPlaylist,
    addTrackToUserPlaylist,
  } = usePlayer();
  const [newName, setNewName] = useState('');

  if (!playlistPickerItem) return null;

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = newName.trim();
    if (!trimmed) return;
    createUserPlaylist(trimmed, playlistPickerItem);
    setNewName('');
    setPlaylistPickerItem(null);
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/45 backdrop-blur-xs flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={() => setPlaylistPickerItem(null)}
    >
      <div
        className="w-full sm:max-w-md rounded-t-3xl sm:rounded-3xl bg-white dark:bg-[#13161D] border border-[#EEEEF2] dark:border-zinc-800 p-5 shadow-2xl space-y-4"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between gap-3">
          <h3 className="text-base font-extrabold text-[#22242B] dark:text-zinc-100">
            افزودن به پلی‌لیست شخصی
          </h3>
          <button
            type="button"
            onClick={() => setPlaylistPickerItem(null)}
            aria-label="بستن"
            className="min-h-[40px] min-w-[40px] rounded-xl flex items-center justify-center text-[#9297A3] hover:text-[#22242B] dark:hover:text-white cursor-pointer"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="flex items-center gap-3 p-2.5 rounded-2xl bg-[#F7F8FA] dark:bg-zinc-900">
          <Artwork
            src={playlistPickerItem.coverUrl}
            alt={playlistPickerItem.title}
            className="w-11 h-11 shrink-0"
            rounded="rounded-xl"
          />
          <div className="min-w-0 flex-1">
            <p className="text-xs font-bold text-[#22242B] dark:text-zinc-100 truncate">
              {playlistPickerItem.title}
            </p>
            <p className="text-[11px] text-[#9297A3] truncate">{playlistPickerItem.artist}</p>
          </div>
        </div>

        <form onSubmit={handleCreate} className="flex items-center gap-2">
          <input
            type="text"
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
            placeholder="نام پلی‌لیست جدید..."
            className="flex-1 min-h-[44px] rounded-xl bg-[#F7F8FA] dark:bg-zinc-900 border border-[#EEEEF2] dark:border-zinc-800 px-3.5 text-sm text-[#22242B] dark:text-zinc-100 placeholder:text-[#9297A3] focus:outline-none focus:border-[#39C9AD]"
          />
          <button
            type="submit"
            disabled={!newName.trim()}
            className="min-h-[44px] px-4 rounded-xl bg-[#39C9AD] hover:bg-[#31B49B] disabled:opacity-45 text-white text-xs font-bold inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
          >
            <Plus className="w-4 h-4" />
            <span>ساخت</span>
          </button>
        </form>

        <div className="max-h-60 overflow-y-auto space-y-1.5">
          {userPlaylists.length === 0 ? (
            <p className="py-6 text-center text-xs text-[#9297A3]">
              هنوز پلی‌لیست شخصی نساخته‌اید؛ از کادر بالا یکی بسازید.
            </p>
          ) : (
            userPlaylists.map((pl) => {
              const alreadyIn = pl.items.some((i) => i.uid === playlistPickerItem.uid);
              return (
                <button
                  key={pl.id}
                  type="button"
                  onClick={() => {
                    if (!alreadyIn) {
                      addTrackToUserPlaylist(pl.id, playlistPickerItem);
                    }
                    setPlaylistPickerItem(null);
                  }}
                  className="w-full min-h-[48px] flex items-center justify-between gap-3 px-3 py-2 rounded-2xl hover:bg-[#E5F8F3] dark:hover:bg-[#39C9AD]/12 transition-colors text-right cursor-pointer"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <span className="w-9 h-9 rounded-xl bg-[#E5F8F3] dark:bg-[#39C9AD]/15 text-[#39C9AD] flex items-center justify-center shrink-0">
                      <ListMusic className="w-4 h-4" />
                    </span>
                    <div className="min-w-0">
                      <p className="text-sm font-bold text-[#22242B] dark:text-zinc-100 truncate">
                        {pl.name}
                      </p>
                      <p className="text-[11px] text-[#9297A3]">
                        {pl.items.length} قطعه
                      </p>
                    </div>
                  </div>
                  {alreadyIn && (
                    <span className="text-[#39C9AD] flex items-center gap-1 text-xs font-semibold shrink-0">
                      <Check className="w-4 h-4" />
                      <span>اضافه شده</span>
                    </span>
                  )}
                </button>
              );
            })
          )}
        </div>
      </div>
    </div>
  );
};
