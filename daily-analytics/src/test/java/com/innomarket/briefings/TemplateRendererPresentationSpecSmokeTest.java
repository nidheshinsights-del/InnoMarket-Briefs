package com.innomarket.briefings;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.innomarket.briefings.presentation.PresentationSpec;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class TemplateRendererPresentationSpecSmokeTest {

    @Test
    void rendersPresentationSpecSlideToGoogleSlides() throws Exception {

        PresentationSpec spec;

        try (InputStream input =
                     getClass()
                             .getClassLoader()
                             .getResourceAsStream(
                                     "presentation/sample-presentation.json"
                             )) {

            assertNotNull(
                    input,
                    "Presentation specification fixture not found"
            );

            ObjectMapper mapper = new ObjectMapper();

            spec =
                    mapper.readValue(
                            input,
                            PresentationSpec.class
                    );
        }

        assertNotNull(spec);
        assertNotNull(spec.slides());
        assertFalse(
                spec.slides().isEmpty(),
                "Presentation must contain at least one slide"
        );

        PresentationSpec.SlideSpec slideSpec =
                spec.slides().get(0);

        GoogleSlidesService googleSlidesService;
        try {
            googleSlidesService = new GoogleSlidesService();
        } catch (Exception e) {
            org.junit.jupiter.api.Assumptions.assumeTrue(
                    false,
                    "Skipping test: Google Slides service unavailable: " + e.getMessage()
            );
            return;
        }

        String presentationId =
                googleSlidesService.createPresentation(
                        "PresentationSpec Renderer Smoke Test"
                );

        String slideId =
                googleSlidesService.createBlankSlide(
                        presentationId
                );

        TemplateRenderer renderer =
                new TemplateRenderer();

        renderer.renderSlide(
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

        assertNotNull(png);

        assertTrue(
                png.length > 0,
                "Rendered slide thumbnail must not be empty"
        );

        var image =
                ImageIO.read(
                        new ByteArrayInputStream(png)
                );

        assertNotNull(
                image,
                "Rendered slide thumbnail must be readable"
        );

        assertTrue(image.getWidth() > 0);
        assertTrue(image.getHeight() > 0);

        System.out.println(
                "PresentationSpec renderer smoke test passed"
        );

        System.out.println(
                "Presentation ID: "
                        + presentationId
        );

        System.out.println(
                "Slide ID: "
                        + slideId
        );

        System.out.println(
                "Slide title: "
                        + slideSpec.title()
        );

        System.out.println(
                "Thumbnail: "
                        + image.getWidth()
                        + "x"
                        + image.getHeight()
                        + " | "
                        + png.length
                        + " bytes"
        );

        System.out.println(
                "Presentation URL: "
                        + googleSlidesService
                                .getPresentationUrl(
                                        presentationId
                                )
        );
    }
}