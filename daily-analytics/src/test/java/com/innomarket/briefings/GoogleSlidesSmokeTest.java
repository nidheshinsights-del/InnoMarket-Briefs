package com.innomarket.briefings;

public final class GoogleSlidesSmokeTest {

    public static void main(String[] args) {

        System.out.println("Starting Google Slides smoke test...");

        GoogleSlidesService service =
                new GoogleSlidesService();

        String presentationId =
                service.createPresentation(
                        "Daily Analytics - Google Slides Smoke Test"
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
                "Google Slides smoke test completed successfully."
        );
    }
}
