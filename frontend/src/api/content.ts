import { apiRequest } from './client';
import type {
  Category,
  ContentItem,
} from '../types/content';

export function getContent(
  category: Category,
  date: string
): Promise<ContentItem> {
  return apiRequest<ContentItem>(
    `/api/content/${category}/${date}`
  );
}

export function getContentRange(
  category: Category,
  fromDate: string,
  toDate: string
): Promise<ContentItem[]> {
  const params = new URLSearchParams({
    from: fromDate,
    to: toDate,
  });
  return apiRequest<ContentItem[]>(
    `/api/content/${category}?${params.toString()}`
  );
}