package com.innomarket.briefings.model;

import java.util.List;

public record ContentItem(
        String type,
        String category,
        String date,
        Research research,
        List<ImageItem> images
) {
    public record Research(
            String r2Key,
            String url
    ) {
        public Research(String r2Key) {
            this(r2Key, null);
        }
    }

    public record ImageItem(
            int order,
            String r2Key,
            String url
    ) {
        public ImageItem(int order, String r2Key) {
            this(order, r2Key, null);
        }
    }
}
