package com.innomarket.briefings.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@EnabledIfEnvironmentVariable(
        named = "RUN_LIVE_INTEGRATION_TESTS",
        matches = "true"
)
class R2PresignedUrlTest {

    private static final String BUCKET =
            "market-briefings-storage";

    private static final String TEST_KEY =
            "test/presigned-url-test.txt";

    private static final String TEST_CONTENT =
            "InnoMarket Briefings presigned URL test";

    @Autowired
    private S3Client r2S3Client;

    @Autowired
    private R2PresignedUrlService r2PresignedUrlService;

    @Test
    void generatedPresignedUrlCanDownloadObject() throws Exception {

        System.out.println();
        System.out.println("=== CLOUDFLARE R2 PRESIGNED URL TEST ===");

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

            System.out.println("Test object uploaded: SUCCESS");

            String presignedUrl =
                    r2PresignedUrlService.generateDownloadUrl(TEST_KEY);

            System.out.println("Presigned URL generated: SUCCESS");
            System.out.println("Presigned URL contains credentials: "
                    + presignedUrl.contains("X-Amz-Credential"));

            HttpClient httpClient =
                    HttpClient.newHttpClient();

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(URI.create(presignedUrl))
                            .GET()
                            .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            System.out.println(
                    "HTTP status: " + response.statusCode()
            );

            assertEquals(200, response.statusCode());
            assertEquals(TEST_CONTENT, response.body());

            System.out.println("Presigned URL download: SUCCESS");
            System.out.println("Content verified: SUCCESS");

        } finally {

            r2S3Client.deleteObject(
                    DeleteObjectRequest.builder()
                            .bucket(BUCKET)
                            .key(TEST_KEY)
                            .build()
            );

            System.out.println("Test object deleted: SUCCESS");
            System.out.println("=========================================");
            System.out.println();
        }
    }
}
