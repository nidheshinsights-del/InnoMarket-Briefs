import {
  useCallback,
  useEffect,
  useState,
} from 'react';

import {
  loadProfilePicture,
  removeProfilePicture,
  saveProfilePicture,
  usesApiProfilePictureAdapter,
} from '../api/profile';

import {
  getCognitoSub,
} from '../auth/authService';

import {
  logError,
} from '../utils/logger';

import type {
  UserProfile,
} from '../types/profile';

interface UseProfilePictureOptions {
  profile: UserProfile | null;
}

export function useProfilePicture({
  profile,
}: UseProfilePictureOptions) {
  const [
    pictureUrl,
    setPictureUrl,
  ] = useState<string | null>(null);

  const [
    uploading,
    setUploading,
  ] = useState(false);

  const [
    error,
    setError,
  ] = useState('');

  const [
    cognitoSub,
    setCognitoSub,
  ] = useState<string | null>(
    null,
  );

  useEffect(() => {
    let cancelled = false;

    getCognitoSub()
      .then((sub) => {
        if (!cancelled) {
          setCognitoSub(sub);
        }
      })
      .catch(() => {
        if (!cancelled) {
          setCognitoSub(null);
        }
      });

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    if (!cognitoSub) {
      return;
    }

    const userId = cognitoSub;

    let cancelled = false;

    async function load() {
      if (
        usesApiProfilePictureAdapter() &&
        profile?.profilePictureUrl
      ) {
        if (!cancelled) {
          setPictureUrl(
            profile.profilePictureUrl,
          );
        }

        return;
      }

      try {
        const stored =
          await loadProfilePicture(
            userId,
          );

        if (
          !cancelled &&
          stored?.profilePictureUrl
        ) {
          setPictureUrl(
            stored.profilePictureUrl,
          );
        }
      } catch (loadError) {
        logError(
          'Unable to load profile picture',
          loadError,
        );
      }
    }

    load();

    return () => {
      cancelled = true;
    };
  }, [
    cognitoSub,
    profile?.profilePictureUrl,
  ]);

  const selectPicture =
    useCallback(
      async (file: File) => {
        if (!cognitoSub) {
          setError(
            'Sign in to update your profile picture.',
          );
          return;
        }

        setUploading(true);
        setError('');

        try {
          const saved =
            await saveProfilePicture(
              cognitoSub,
              file,
            );

          setPictureUrl(
            saved.profilePictureUrl,
          );
        } catch (uploadError) {
          logError(
            'Unable to save profile picture',
            uploadError,
          );

          setError(
            uploadError instanceof Error
              ? uploadError.message
              : 'Unable to save your profile picture.',
          );
        } finally {
          setUploading(false);
        }
      },
      [cognitoSub],
    );

  const removePicture =
    useCallback(async () => {
      if (!cognitoSub) {
        return;
      }

      setUploading(true);
      setError('');

      try {
        await removeProfilePicture(
          cognitoSub,
        );

        setPictureUrl(null);
      } catch (removeError) {
        logError(
          'Unable to remove profile picture',
          removeError,
        );

        setError(
          removeError instanceof Error
            ? removeError.message
            : 'Unable to remove your profile picture.',
        );
      } finally {
        setUploading(false);
      }
    }, [cognitoSub]);

  return {
    pictureUrl,
    uploading,
    error,
    selectPicture,
    removePicture,
    canEdit: cognitoSub !== null,
  };
}
