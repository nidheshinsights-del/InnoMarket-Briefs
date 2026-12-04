package com.innomarket.briefings;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class R2ServiceSmokeTest {

    @Test
    void uploadsSmokeTestObjectsToR2() {

        org.junit.jupiter.api.Assumptions.assumeTrue(
                System.getenv("R2_ENDPOINT") != null && !System.getenv("R2_ENDPOINT").isBlank(),
                "Skipping test: R2_ENDPOINT environment variable not configured"
        );

        Config config = Config.load();

        R2Service r2Service =
                new R2Service(config);

        GoogleService.DocumentArtifact document =
                new GoogleService.DocumentArtifact(
                        "research.txt",
                        "R2 smoke test from daily-analytics\n"
                                .getBytes(StandardCharsets.UTF_8),
                        "text/plain; charset=utf-8",
                        "smoke-test-document"
                );

        ImageService.NumberedImage image =
                new ImageService.NumberedImage(
                        "001.webp",
                        "R2 WebP smoke test\n"
                                .getBytes(StandardCharsets.UTF_8)
                );

        assertDoesNotThrow(
                () -> r2Service.upload(
                        "NIFTY-50",
                        LocalDate.of(2099, 1, 1),
                        document,
                        List.of(image)
                )
        );

        System.out.println(
                "R2 service smoke test passed"
        );
    }
}