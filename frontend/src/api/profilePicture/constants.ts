export const PROFILE_PICTURE_MAX_BYTES =
  2 * 1024 * 1024;

export const PROFILE_PICTURE_ALLOWED_TYPES =
  new Set([
    'image/jpeg',
    'image/png',
    'image/webp',
  ]);

export function validateProfilePictureFile(
  file: File,
): string | null {
  if (
    !PROFILE_PICTURE_ALLOWED_TYPES.has(
      file.type,
    )
  ) {
    return 'Please choose a JPEG, PNG, or WebP image.';
  }

  if (
    file.size >
    PROFILE_PICTURE_MAX_BYTES
  ) {
    return 'Image must be 2 MB or smaller.';
  }

  return null;
}
