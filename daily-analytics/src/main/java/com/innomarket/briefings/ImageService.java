package com.innomarket.briefings;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;

public final class ImageService {

    public ImageService(Config config) {
        ImageIO.scanForPlugins();
    }

    public List<NumberedImage> toWebp(List<PresentationService.SlideImage> slides) {

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {

            var futures = slides.stream()
                    .map(slide -> executor.submit(() -> convertSlide(slide)))
                    .toList();

            return futures.stream()
                    .map(future -> {
                        try {
                            return future.get();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new IllegalStateException(
                                    "WebP conversion interrupted",
                                    e
                            );
                        } catch (Exception e) {
                            throw new IllegalStateException(
                                    "WebP conversion failed",
                                    e
                            );
                        }
                    })
                    .toList();
        }
    }

    private NumberedImage convertSlide(PresentationService.SlideImage slide) {

        byte[] webp = convert(slide.png());

        return new NumberedImage(
                "%03d.webp".formatted(slide.index()),
                webp
        );
    }

    private byte[] convert(byte[] png) {

        try {
            BufferedImage image = ImageIO.read(
                    new ByteArrayInputStream(png)
            );

            if (image == null) {
                throw new IllegalArgumentException(
                        "Input bytes are not a readable image"
                );
            }

            var writers = ImageIO.getImageWritersByFormatName("webp");

            if (!writers.hasNext()) {
                throw new IllegalStateException(
                        "No WebP ImageIO writer is available"
                );
            }

            var writer = writers.next();

            try {
                var output = new ByteArrayOutputStream();

                try (var imageOutputStream =
                             ImageIO.createImageOutputStream(output)) {

                    writer.setOutput(imageOutputStream);
                    writer.write(image);
                }

                return output.toByteArray();

            } finally {
                writer.dispose();
            }

        } catch (Exception e) {
            throw new IllegalStateException(
                    "WebP encoding failed",
                    e
            );
        }
    }

    public record NumberedImage(
            String fileName,
            byte[] content
    ) {
    }
}