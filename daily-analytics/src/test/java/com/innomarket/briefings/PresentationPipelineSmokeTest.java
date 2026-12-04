package com.innomarket.briefings;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.innomarket.briefings.pipeline.PresentationPipeline;
import com.innomarket.briefings.presentation.PresentationSpec;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class PresentationPipelineSmokeTest {

    @Test
    void rendersCompletePresentationSpecPipeline() throws Exception {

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

            ObjectMapper mapper =
                    new ObjectMapper();

            spec =
                    mapper.readValue(
                            input,
                            PresentationSpec.class
                    );
        }

        assertNotNull(spec);

        assertNotNull(
                spec.slides(),
                "Presentation slides must not be null"
        );

        assertFalse(
                spec.slides().isEmpty(),
                "Presentation must contain at least one slide"
        );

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

        TemplateRenderer templateRenderer =
                new TemplateRenderer();

        PresentationPipeline pipeline =
                new PresentationPipeline(
                        googleSlidesService,
                        templateRenderer
                );

        PresentationPipeline.PresentationResult result =
                pipeline.execute(
                        spec.index(),
                        spec
                );

        assertNotNull(result);

        assertNotNull(
                result.presentationId(),
                "Presentation ID must not be null"
        );

        assertFalse(
                result.presentationId().isBlank(),
                "Presentation ID must not be blank"
        );

        assertNotNull(
                result.presentationUrl(),
                "Presentation URL must not be null"
        );

        assertFalse(
                result.presentationUrl().isBlank(),
                "Presentation URL must not be blank"
        );

        assertNotNull(
                result.slideImages(),
                "Slide images must not be null"
        );

        assertEquals(
                spec.slides().size(),
                result.slideImages().size(),
                "Every specification slide must produce one thumbnail"
        );

        for (int i = 0;
             i < result.slideImages().size();
             i++) {

            var slideImage =
                    result.slideImages().get(i);

            assertNotNull(slideImage);

            assertEquals(
                    i + 1,
                    slideImage.index()
            );

            assertNotNull(
                    slideImage.png(),
                    "Slide thumbnail PNG must not be null"
            );

            assertTrue(
                    slideImage.png().length > 0,
                    "Slide thumbnail PNG must not be empty"
            );

            var image =
                    ImageIO.read(
                            new ByteArrayInputStream(
                                    slideImage.png()
                            )
                    );

            assertNotNull(
                    image,
                    "Slide thumbnail must be a readable image"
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
                    "Validated slide "
                            + slideImage.index()
                            + " | "
                            + image.getWidth()
                            + "x"
                            + image.getHeight()
                            + " | "
                            + slideImage.png().length
                            + " bytes"
            );
        }

        System.out.println(
                "Presentation pipeline smoke test passed"
        );

        System.out.println(
                "Presentation ID: "
                        + result.presentationId()
        );

        System.out.println(
                "Presentation URL: "
                        + result.presentationUrl()
        );

        System.out.println(
                "Slides: "
                        + result.slideImages().size()
        );
    }
}