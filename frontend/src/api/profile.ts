import { apiRequest } from './client';
import type {
  UserProfile,
} from '../types/profile';

export function normalizeUserProfile(
  data: Partial<UserProfile> &
    Record<string, unknown>,
): UserProfile {
  return {
    cognitoSub:
      typeof data.cognitoSub ===
      'string'
        ? data.cognitoSub
        : '',
    email:
      typeof data.email === 'string'
        ? data.email
        : null,
    firstName:
      typeof data.firstName ===
      'string'
        ? data.firstName
        : null,
    lastName:
      typeof data.lastName === 'string'
        ? data.lastName
        : null,
    displayName:
      typeof data.displayName ===
      'string'
        ? data.displayName
        : null,
    profilePictureUrl:
      typeof data.profilePictureUrl ===
      'string'
        ? data.profilePictureUrl
        : null,
    profilePictureKey:
      typeof data.profilePictureKey ===
      'string'
        ? data.profilePictureKey
        : null,
    createdAt:
      typeof data.createdAt ===
      'string'
        ? data.createdAt
        : null,
    updatedAt:
      typeof data.updatedAt ===
      'string'
        ? data.updatedAt
        : null,
  };
}

export function getProfile():
  Promise<UserProfile> {
  return apiRequest<
    Partial<UserProfile> &
      Record<string, unknown>
  >('/api/profile').then(
    normalizeUserProfile,
  );
}

export interface UpdateProfileRequest {
  firstName?: string;
  lastName?: string;
  displayName?: string;
}

export function updateProfile(
  request: UpdateProfileRequest,
): Promise<UserProfile> {
  return apiRequest<
    Partial<UserProfile> &
      Record<string, unknown>
  >('/api/profile', {
    method: 'PUT',
    body: JSON.stringify(request),
  }).then(normalizeUserProfile);
}

export {
  loadProfilePicture,
  saveProfilePicture,
  removeProfilePicture,
  usesApiProfilePictureAdapter,
} from './profilePicture';
