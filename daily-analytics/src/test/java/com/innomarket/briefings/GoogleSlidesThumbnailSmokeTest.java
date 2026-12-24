package com.innomarket.briefings;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import static org.junit.jupiter.api.Assertions.*;

class GoogleSlidesThumbnailSmokeTest {

    @Test
    void downloadsRenderedSlideThumbnailAsPng() throws Exception {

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
                        "Thumbnail Smoke Test"
                );

        String slideId =
                googleSlidesService.createBlankSlide(
                        presentationId
                );

        googleSlidesService.addTitle(
                presentationId,
                slideId,
                "Google Slides Thumbnail Test"
        );

        googleSlidesService.addSubtitle(
                presentationId,
                slideId,
                "PNG thumbnail retrieval"
        );

        byte[] png =
                googleSlidesService.getSlideThumbnailPng(
                        presentationId,
                        slideId
                );

        assertNotNull(png);
        assertTrue(
                png.length > 0,
                "Thumbnail PNG must not be empty"
        );

        BufferedImage image =
                ImageIO.read(
                        new ByteArrayInputStream(png)
                );

        assertNotNull(
                image,
                "Google Slides thumbnail must be a readable PNG"
        );

        assertTrue(
                image.getWidth() > 0,
                "Thumbnail width must be positive"
        );

        assertTrue(
                image.getHeight() > 0,
                "Thumbnail height must be positive"
        );

        System.out.println(
                "Google Slides thumbnail smoke test passed"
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
                "Thumbnail PNG: "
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
