import type {
  ProfilePicture,
} from '../../types/profile';

export interface ProfilePictureAdapter {
  load(
    cognitoSub: string,
  ): Promise<ProfilePicture | null>;

  save(
    cognitoSub: string,
    file: File,
  ): Promise<ProfilePicture>;

  remove(
    cognitoSub: string,
  ): Promise<void>;
}
