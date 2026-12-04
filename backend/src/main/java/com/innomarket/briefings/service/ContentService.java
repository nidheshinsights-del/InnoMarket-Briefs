package com.innomarket.briefings.service;

import com.innomarket.briefings.model.ContentItem;
import com.innomarket.briefings.repository.ContentRepository;
import com.innomarket.briefings.storage.R2PresignedUrlService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ContentService {

    private final ContentRepository contentRepository;
    private final R2PresignedUrlService r2PresignedUrlService;

    public ContentService(
            ContentRepository contentRepository,
            R2PresignedUrlService r2PresignedUrlService
    ) {
        this.contentRepository = contentRepository;
        this.r2PresignedUrlService = r2PresignedUrlService;
    }

    public ContentItem getContent(
            String category,
            String date
    ) {

        ContentItem content =
                contentRepository.findContent(category, date);

        if (content == null) {
            return null;
        }

        return enrichContent(content);
    }

    public List<ContentItem> getContentRange(
            String category,
            String fromDate,
            String toDate
    ) {
        List<ContentItem> contents =
                contentRepository.findContentRange(category, fromDate, toDate);

        return contents.stream()
                .map(this::enrichContent)
                .toList();
    }

    private ContentItem enrichContent(ContentItem content) {
        if (content == null) {
            return null;
        }

        ContentItem.Research research =
                content.research() == null
                        ? null
                        : new ContentItem.Research(
                                content.research().r2Key(),
                                r2PresignedUrlService.generateDownloadUrl(
                                        content.research().r2Key()
                                )
                        );

        List<ContentItem.ImageItem> images =
                content.images() == null
                        ? List.of()
                        : content.images()
                                .stream()
                                .map(image ->
                                        new ContentItem.ImageItem(
                                                image.order(),
                                                image.r2Key(),
                                                r2PresignedUrlService
                                                        .generateDownloadUrl(
                                                                image.r2Key()
                                                        )
                                        )
                                )
                                .toList();

        return new ContentItem(
                content.type(),
                content.category(),
                content.date(),
                research,
                images
        );
    }
}
