package com.innomarket.briefings.pipeline;

import com.innomarket.briefings.GoogleSlidesService;
import com.innomarket.briefings.PresentationService;
import com.innomarket.briefings.TemplateRenderer;
import com.innomarket.briefings.presentation.PresentationSpec;

import java.util.ArrayList;
import java.util.List;

public final class PresentationPipeline {

    private final GoogleSlidesService googleSlidesService;
    private final TemplateRenderer templateRenderer;

    public PresentationPipeline(
            GoogleSlidesService googleSlidesService,
            TemplateRenderer templateRenderer) {

        this.googleSlidesService = googleSlidesService;
        this.templateRenderer = templateRenderer;
    }

    public PresentationResult execute(
            String indexName,
            PresentationSpec presentationSpec) {

        if (presentationSpec == null) {
            throw new IllegalArgumentException(
                    "Presentation specification must not be null"
            );
        }

        if (presentationSpec.slides() == null
                || presentationSpec.slides().isEmpty()) {

            throw new IllegalArgumentException(
                    "Presentation specification contains no slides: "
                            + indexName
            );
        }

        System.out.println(
                "Starting presentation rendering: "
                        + indexName
        );

        String presentationTitle =
                presentationSpec.title() != null
                        && !presentationSpec.title().isBlank()
                        ? presentationSpec.title()
                        : "Daily Market Briefing - " + indexName;

        String presentationId =
                googleSlidesService.createPresentation(
                        presentationTitle
                );

        List<PresentationService.SlideImage> slideImages =
                new ArrayList<>();

        for (int i = 0;
             i < presentationSpec.slides().size();
             i++) {

            PresentationSpec.SlideSpec slideSpec =
                    presentationSpec.slides().get(i);

            if (slideSpec == null) {
                throw new IllegalStateException(
                        "Presentation contains null slide at index "
                                + i
                );
            }

            String slideId =
                    googleSlidesService.createBlankSlide(
                            presentationId
                    );

            System.out.println(
                    "Rendering slide "
                            + (i + 1)
                            + "/"
                            + presentationSpec.slides().size()
                            + " | "
                            + indexName
            );

            templateRenderer.renderSlide(
                    googleSlidesService,
                    presentationId,
                    slideId,
                    slideSpec
            );

            byte[] png =
                    googleSlidesService.getSlideThumbnailPng(
                            presentationId,
                            slideId
                    );

            if (png == null || png.length == 0) {
                throw new IllegalStateException(
                        "Google Slides returned an empty thumbnail for "
                                + indexName
                                + " slide "
                                + (i + 1)
                );
            }

            slideImages.add(
                    new PresentationService.SlideImage(
                            i + 1,
                            png
                    )
            );

            System.out.println(
                    "Slide rendered successfully: "
                            + indexName
                            + " | slide="
                            + (i + 1)
                            + " | thumbnailBytes="
                            + png.length
            );
        }

        String presentationUrl =
                googleSlidesService.getPresentationUrl(
                        presentationId
                );

        System.out.println(
                "Presentation rendering completed: "
                        + indexName
                        + " | slides="
                        + slideImages.size()
        );

        System.out.println(
                "Google Slides URL: "
                        + presentationUrl
        );

        return new PresentationResult(
                indexName,
                presentationId,
                presentationUrl,
                slideImages
        );
    }

    public record PresentationResult(
            String indexName,
            String presentationId,
            String presentationUrl,
            List<PresentationService.SlideImage> slideImages
    ) {}
}