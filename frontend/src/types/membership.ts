import type { Category } from './content';

export interface Membership {
  category: Category;
  status: string;
  startDate: string | null;
  endDate: string | null;
}