export type Category =
  | 'NIFTY50'
  | 'NASDAQ100';

export interface Research {
  r2Key: string;
  url: string;
}

export interface ImageItem {
  order: number;
  r2Key: string;
  url: string;
}

export interface ContentItem {
  type: string;
  category: Category;
  date: string;
  research: Research;
  images: ImageItem[];
}