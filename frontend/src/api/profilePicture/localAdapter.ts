import type {
  ProfilePicture,
} from '../../types/profile';

import type {
  ProfilePictureAdapter,
} from './types';

const STORAGE_PREFIX =
  'innomarket:profile-picture:';

function storageKey(
  cognitoSub: string,
): string {
  return `${STORAGE_PREFIX}${cognitoSub}`;
}

function readFileAsDataUrl(
  file: File,
): Promise<string> {
  return new Promise(
    (resolve, reject) => {
      const reader =
        new FileReader();

      reader.onload = () => {
        if (
          typeof reader.result !==
          'string'
        ) {
          reject(
            new Error(
              'Unable to read the selected image.',
            ),
          );
          return;
        }

        resolve(reader.result);
      };

      reader.onerror = () => {
        reject(
          new Error(
            'Unable to read the selected image.',
          ),
        );
      };

      reader.readAsDataURL(file);
    },
  );
}

export const localProfilePictureAdapter: ProfilePictureAdapter =
  {
    async load(
      cognitoSub,
    ): Promise<ProfilePicture | null> {
      const stored =
        localStorage.getItem(
          storageKey(cognitoSub),
        );

      if (!stored) {
        return null;
      }

      return {
        profilePictureUrl: stored,
        profilePictureKey:
          `local:${cognitoSub}`,
      };
    },

    async save(
      cognitoSub,
      file,
    ): Promise<ProfilePicture> {
      const dataUrl =
        await readFileAsDataUrl(file);

      try {
        localStorage.setItem(
          storageKey(cognitoSub),
          dataUrl,
        );
      } catch {
        throw new Error(
          'Device storage quota exceeded. Please select a smaller image.',
        );
      }

      return {
        profilePictureUrl: dataUrl,
        profilePictureKey:
          `local:${cognitoSub}`,
      };
    },

    async remove(
      cognitoSub,
    ): Promise<void> {
      localStorage.removeItem(
        storageKey(cognitoSub),
      );
    },
  };
