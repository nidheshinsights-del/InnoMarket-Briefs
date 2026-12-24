package com.innomarket.briefings;

import java.util.List;

public final class GoogleSlidesRenderingSmokeTest {

    public static void main(String[] args) {

        System.out.println(
                "Starting Google Slides rendering smoke test..."
        );

        GoogleSlidesService service =
                new GoogleSlidesService();

        String presentationId =
                service.createPresentation(
                        "Daily Analytics - Rendering Smoke Test"
                );

        System.out.println(
                "Presentation ID: "
                        + presentationId
        );

        String slideId =
                service.createBlankSlide(
                        presentationId
                );

        System.out.println(
                "Slide ID: "
                        + slideId
        );

        service.addTitle(
                presentationId,
                slideId,
                "NIFTY-50 Market Briefing"
        );

        service.addSubtitle(
                presentationId,
                slideId,
                "Daily market research rendering test"
        );

        service.addBullets(
                presentationId,
                slideId,
                List.of(
                        "NIFTY-50 research pipeline completed successfully.",
                        "Multiple research providers can be represented.",
                        "This slide validates deterministic Google Slides rendering.",
                        "Source URLs will be preserved in the production renderer."
                )
        );

        service.getSlide(
                presentationId,
                slideId
        );

        System.out.println(
                "Slide retrieval: SUCCESS"
        );

        System.out.println(
                "Presentation URL: "
                        + service.getPresentationUrl(
                                presentationId
                        )
        );

        System.out.println(
                "Google Slides rendering smoke test completed successfully."
        );
    }
}
