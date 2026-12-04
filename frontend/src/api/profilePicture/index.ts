import type {
  ProfilePicture,
} from '../../types/profile';

import {
  apiProfilePictureAdapter,
} from './apiAdapter';

import {
  localProfilePictureAdapter,
} from './localAdapter';

import type {
  ProfilePictureAdapter,
} from './types';

import {
  validateProfilePictureFile,
} from './constants';

export {
  validateProfilePictureFile,
  PROFILE_PICTURE_MAX_BYTES,
  PROFILE_PICTURE_ALLOWED_TYPES,
} from './constants';

export function usesApiProfilePictureAdapter(): boolean {
  return (
    import.meta.env
      .VITE_PROFILE_PICTURE_ADAPTER ===
    'api'
  );
}

function getAdapter(): ProfilePictureAdapter {
  if (
    usesApiProfilePictureAdapter()
  ) {
    return apiProfilePictureAdapter;
  }

  return localProfilePictureAdapter;
}

export async function loadProfilePicture(
  cognitoSub: string,
): Promise<ProfilePicture | null> {
  return getAdapter().load(
    cognitoSub,
  );
}

export async function saveProfilePicture(
  cognitoSub: string,
  file: File,
): Promise<ProfilePicture> {
  const validationError =
    validateProfilePictureFile(file);

  if (validationError) {
    throw new Error(validationError);
  }

  return getAdapter().save(
    cognitoSub,
    file,
  );
}

export async function removeProfilePicture(
  cognitoSub: string,
): Promise<void> {
  await getAdapter().remove(
    cognitoSub,
  );
}
