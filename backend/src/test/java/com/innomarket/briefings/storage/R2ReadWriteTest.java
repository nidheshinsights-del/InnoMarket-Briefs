package com.innomarket.briefings.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@EnabledIfEnvironmentVariable(
        named = "RUN_LIVE_INTEGRATION_TESTS",
        matches = "true"
)
class R2ReadWriteTest {

    private static final String BUCKET =
            "market-briefings-storage";

    private static final String TEST_KEY =
            "test/r2-connectivity.txt";

    private static final String TEST_CONTENT =
            "InnoMarket Briefings R2 connectivity test";

    @Autowired
    private S3Client r2S3Client;

    @Test
    void canWriteReadAndDeleteFromR2() {

        System.out.println();
        System.out.println("=== CLOUDFLARE R2 READ/WRITE TEST ===");

        try {
            r2S3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(BUCKET)
                            .key(TEST_KEY)
                            .contentType("text/plain")
                            .build(),
                    RequestBody.fromString(
                            TEST_CONTENT,
                            StandardCharsets.UTF_8
                    )
            );

            System.out.println("PUT: SUCCESS");

            var headResponse = r2S3Client.headObject(
                    HeadObjectRequest.builder()
                            .bucket(BUCKET)
                            .key(TEST_KEY)
                            .build()
            );

            System.out.println(
                    "HEAD: SUCCESS (" +
                    headResponse.contentLength() +
                    " bytes)"
            );

            String downloadedContent =
                    r2S3Client.getObjectAsBytes(
                            GetObjectRequest.builder()
                                    .bucket(BUCKET)
                                    .key(TEST_KEY)
                                    .build()
                    ).asUtf8String();

            assertEquals(TEST_CONTENT, downloadedContent);

            System.out.println("GET: SUCCESS");
            System.out.println("Content verified: SUCCESS");

        } finally {

            r2S3Client.deleteObject(
                    DeleteObjectRequest.builder()
                            .bucket(BUCKET)
                            .key(TEST_KEY)
                            .build()
            );

            System.out.println("DELETE: SUCCESS");
            System.out.println("Test object cleaned up");
            System.out.println("====================================");
            System.out.println();
        }
    }
}
