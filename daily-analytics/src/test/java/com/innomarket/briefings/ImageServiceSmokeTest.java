package com.innomarket.briefings;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ImageServiceSmokeTest {

    @Test
    void convertsPngSlidesToWebpInParallel() throws Exception {

        ImageService imageService = new ImageService(null);

        List<PresentationService.SlideImage> slides = List.of(
                createSlide(1),
                createSlide(2),
                createSlide(3),
                createSlide(4),
                createSlide(5)
        );

        long start = System.currentTimeMillis();

        List<ImageService.NumberedImage> images =
                imageService.toWebp(slides);

        long elapsed = System.currentTimeMillis() - start;

        assertEquals(5, images.size());

        for (int i = 0; i < images.size(); i++) {

            ImageService.NumberedImage image = images.get(i);

            assertEquals(
                    "%03d.webp".formatted(i + 1),
                    image.fileName()
            );

            assertNotNull(image.content());
            assertTrue(
                    image.content().length > 0,
                    "WebP output must not be empty"
            );

            BufferedImage decoded = ImageIO.read(
                    new ByteArrayInputStream(image.content())
            );

            assertNotNull(
                    decoded,
                    "Generated WebP must be readable by ImageIO"
            );

            assertEquals(100, decoded.getWidth());
            assertEquals(100, decoded.getHeight());
        }

        System.out.println(
                "WebP conversion smoke test passed: "
                        + images.size()
                        + " images converted in "
                        + elapsed
                        + " ms"
        );

        images.forEach(image ->
                System.out.println(
                        image.fileName()
                                + " | "
                                + image.content().length
                                + " bytes"
                )
        );
    }

    private PresentationService.SlideImage createSlide(int index)
            throws Exception {

        BufferedImage image =
                new BufferedImage(
                        100,
                        100,
                        BufferedImage.TYPE_INT_RGB
                );

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        ImageIO.write(image, "png", output);

        return new PresentationService.SlideImage(
                index,
                output.toByteArray()
        );
    }
}
