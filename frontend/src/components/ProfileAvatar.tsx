import {
  useRef,
  type ChangeEvent,
} from 'react';

import {
  Camera,
  Loader2,
} from 'lucide-react';

interface ProfileAvatarProps {
  initials: string;
  pictureUrl: string | null;
  uploading: boolean;
  error: string;
  canEdit: boolean;
  onSelectFile: (
    file: File,
  ) => Promise<void>;
  onRemove: () => Promise<void>;
}

export default function ProfileAvatar({
  initials,
  pictureUrl,
  uploading,
  error,
  canEdit,
  onSelectFile,
  onRemove,
}: ProfileAvatarProps) {
  const inputRef =
    useRef<HTMLInputElement>(null);

  async function handleFileChange(
    event: ChangeEvent<HTMLInputElement>,
  ) {
    const file =
      event.target.files?.[0];

    event.target.value = '';

    if (!file) {
      return;
    }

    await onSelectFile(file);
  }

  return (
    <div
      className="
        flex
        flex-col
        items-center
      "
    >
      <button
        type="button"
        disabled={
          !canEdit || uploading
        }
        onClick={() =>
          inputRef.current?.click()
        }
        aria-label={
          pictureUrl
            ? 'Change profile picture'
            : 'Add profile picture'
        }
        className="
          group
          relative
          h-20
          w-20
          overflow-hidden
          rounded-full
          bg-blue-100
          text-2xl
          font-bold
          text-blue-600
          transition
          enabled:hover:ring-4
          enabled:hover:ring-blue-500/20
          disabled:cursor-not-allowed
          disabled:opacity-70
          dark:bg-blue-950
          dark:text-blue-300
        "
      >
        {pictureUrl ? (
          <img
            src={pictureUrl}
            alt="Profile picture"
            className="
              h-full
              w-full
              object-cover
            "
          />
        ) : (
          <span
            className="
              flex
              h-full
              w-full
              items-center
              justify-center
            "
          >
            {initials}
          </span>
        )}

        {canEdit && (
          <span
            className="
              absolute
              inset-0
              flex
              items-center
              justify-center
              bg-black/45
              opacity-0
              transition
              group-enabled:group-hover:opacity-100
              group-disabled:opacity-100
            "
          >
            {uploading ? (
              <Loader2
                size={22}
                className="
                  animate-spin
                  text-white
                "
              />
            ) : (
              <Camera
                size={22}
                strokeWidth={1.8}
                className="text-white"
              />
            )}
          </span>
        )}
      </button>

      <input
        ref={inputRef}
        type="file"
        accept="image/jpeg,image/png,image/webp"
        className="hidden"
        onChange={handleFileChange}
      />

      {pictureUrl && canEdit && (
        <button
          type="button"
          disabled={uploading}
          onClick={() => {
            void onRemove();
          }}
          className="
            mt-2
            text-xs
            font-semibold
            text-gray-500
            transition
            hover:text-red-600
            disabled:cursor-not-allowed
            disabled:opacity-50
            dark:text-gray-400
            dark:hover:text-red-400
          "
        >
          Remove photo
        </button>
      )}

      {error && (
        <p
          className="
            mt-2
            max-w-xs
            text-center
            text-xs
            font-medium
            text-red-600
            dark:text-red-400
          "
        >
          {error}
        </p>
      )}
    </div>
  );
}
