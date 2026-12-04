package com.innomarket.briefings.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@EnabledIfEnvironmentVariable(
        named = "RUN_LIVE_INTEGRATION_TESTS",
        matches = "true"
)
class R2ConnectivityTest {

    private static final String BUCKET =
            "market-briefings-storage";

    @Autowired
    private S3Client r2S3Client;

    @Test
    void canConnectToR2Bucket() {

        var response = r2S3Client.listObjectsV2(
                ListObjectsV2Request.builder()
                        .bucket(BUCKET)
                        .maxKeys(1)
                        .build()
        );

        assertTrue(
                response.sdkHttpResponse().isSuccessful(),
                "R2 listObjectsV2 returned HTTP "
                        + response.sdkHttpResponse().statusCode()
        );

        assertEquals(BUCKET, response.name());

        System.out.println();
        System.out.println("=== CLOUDFLARE R2 CONNECTIVITY TEST ===");
        System.out.println("Bucket: " + BUCKET);
        System.out.println("R2 connection: SUCCESS");
        System.out.println("Objects returned: " + response.contents().size());
        System.out.println("========================================");
        System.out.println();
    }
}
