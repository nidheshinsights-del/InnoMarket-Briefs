export interface UserProfile {
  cognitoSub: string;
  email: string | null;
  firstName: string | null;
  lastName: string | null;
  displayName: string | null;
  profilePictureUrl: string | null;
  profilePictureKey: string | null;
  createdAt: string | null;
  updatedAt: string | null;
}

export interface ProfilePicture {
  profilePictureUrl: string;
  profilePictureKey: string;
}