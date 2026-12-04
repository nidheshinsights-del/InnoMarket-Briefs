import { apiRequest } from '../client';

import type {
  ProfilePicture,
} from '../../types/profile';

import type {
  ProfilePictureAdapter,
} from './types';

/*
 * Backend contract (not implemented yet):
 *
 * POST   /api/profile/picture   multipart file upload
 * DELETE /api/profile/picture   remove stored picture
 *
 * GET /api/profile will include:
 *   profilePictureUrl, profilePictureKey
 */
export const apiProfilePictureAdapter: ProfilePictureAdapter =
  {
    async load(): Promise<ProfilePicture | null> {
      /*
       * Picture metadata is returned by GET /api/profile.
       * The hook applies those fields directly.
       */
      return null;
    },

    async save(
      _cognitoSub,
      file,
    ): Promise<ProfilePicture> {
      const formData =
        new FormData();

      formData.append(
        'file',
        file,
      );

      return apiRequest<ProfilePicture>(
        '/api/profile/picture',
        {
          method: 'POST',
          body: formData,
        },
      );
    },

    async remove(): Promise<void> {
      await apiRequest<void>(
        '/api/profile/picture',
        {
          method: 'DELETE',
        },
      );
    },
  };
