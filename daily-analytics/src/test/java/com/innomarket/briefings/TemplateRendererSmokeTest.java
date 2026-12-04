package com.innomarket.briefings;

public final class TemplateRendererSmokeTest {

    public static void main(String[] args) {

        System.out.println(
                "Starting template renderer smoke test..."
        );

        GoogleSlidesService googleSlidesService =
                new GoogleSlidesService();

        String presentationId =
                googleSlidesService.createPresentation(
                        "Daily Analytics - Template Renderer Smoke Test"
                );

        System.out.println(
                "Presentation ID: "
                        + presentationId
        );

        String slideId =
                googleSlidesService.createBlankSlide(
                        presentationId
                );

        System.out.println(
                "Slide ID: "
                        + slideId
        );

        TemplateRenderer renderer =
                new TemplateRenderer();

        TemplateRenderer.MarketNewsSlide slide =
                new TemplateRenderer.MarketNewsSlide(
                        "September 2026",
                        "AMD Surpasses $1 Trillion Market Capitalization",
                        "Driven by accelerating demand for enterprise AI microchip architecture and record data center infrastructure expansion.",
                        "$1.02T",
                        "+14.2%",
                        "AI Accelerators"
                );

        renderer.renderMarketNewsSlide(
                googleSlidesService,
                presentationId,
                slideId,
                slide
        );

        googleSlidesService.getSlide(
                presentationId,
                slideId
        );

        System.out.println(
                "Template slide retrieval: SUCCESS"
        );

        System.out.println(
                "Presentation URL: "
                        + googleSlidesService.getPresentationUrl(
                                presentationId
                        )
        );

        System.out.println(
                "Template renderer smoke test completed successfully."
        );
    }
}
