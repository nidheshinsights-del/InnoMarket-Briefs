import {
  apiRequest,
  ApiError,
} from './client';
import type {
  Category,
} from '../types/content';
import type {
  Membership,
} from '../types/membership';

export async function getMembership(
  category: Category
): Promise<Membership | null> {
  try {
    return await apiRequest<Membership>(
      `/api/memberships/${category}`
    );
  } catch (error) {
    if (
      error instanceof ApiError &&
      error.status === 404
    ) {
      return null;
    }

    throw error;
  }
}