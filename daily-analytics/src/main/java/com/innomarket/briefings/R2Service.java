package com.innomarket.briefings;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

public final class R2Service {

    private final Config config;

    public R2Service(Config config) {
        this.config = config;
    }

    public void upload(
            String indexName,
            LocalDate runDate,
            GoogleService.DocumentArtifact document,
            List<ImageService.NumberedImage> images) {

        if (indexName == null || indexName.isBlank()) {
            throw new IllegalArgumentException(
                    "Index name must not be blank"
            );
        }

        if (runDate == null) {
            throw new IllegalArgumentException(
                    "Run date must not be null"
            );
        }

        if (document == null) {
            throw new IllegalArgumentException(
                    "Document must not be null"
            );
        }

        if (images == null) {
            throw new IllegalArgumentException(
                    "Images must not be null"
            );
        }

        String normalizedIndex =
                normalizeIndexName(indexName);

        String datePath =
                runDate.toString();

        String prefix =
                System.getenv().getOrDefault(
                        "R2_PREFIX",
                        config.r2Prefix()
                );

        String objectPrefix =
                prefix
                        + "/"
                        + datePath
                        + "/"
                        + normalizedIndex;

        if (config.mock()) {

            System.out.println(
                    "R2 upload skipped (mock mode)"
            );

            System.out.println(
                    "Index: " + indexName
            );

            System.out.println(
                    "Date: " + runDate
            );

            System.out.println(
                    "Document: "
                            + objectPrefix
                            + "/research.txt"
            );

            System.out.println(
                    "Images: "
                            + images.size()
            );

            for (ImageService.NumberedImage image : images) {

                System.out.println(
                        "  "
                                + objectPrefix
                                + "/"
                                + image.fileName()
                                + " ("
                                + image.content().length
                                + " bytes)"
                );
            }

            return;
        }

        String endpoint =
                config.requiredEnv(
                        "R2_ENDPOINT"
                );

        String accessKey =
                config.requiredEnv(
                        "R2_ACCESS_KEY"
                );

        String secretKey =
                config.requiredEnv(
                        "R2_SECRET_KEY"
                );

        String bucket =
                config.requiredEnv(
                        "R2_BUCKET"
                );

        var credentials =
                AwsBasicCredentials.create(
                        accessKey,
                        secretKey
                );

        var serviceConfiguration =
                S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .chunkedEncodingEnabled(false)
                        .build();

        try (var s3 =
                     S3Client.builder()
                             .endpointOverride(
                                     URI.create(endpoint)
                             )
                             .credentialsProvider(
                                     StaticCredentialsProvider.create(
                                             credentials
                                     )
                             )
                             .region(
                                     Region.of("auto")
                             )
                             .serviceConfiguration(
                                     serviceConfiguration
                             )
                             .build()) {

            upload(
                    s3,
                    bucket,
                    objectPrefix
                            + "/research.txt",
                    document.content(),
                    document.contentType()
            );

            for (ImageService.NumberedImage image : images) {

                upload(
                        s3,
                        bucket,
                        objectPrefix
                                + "/"
                                + image.fileName(),
                        image.content(),
                        "image/webp"
                );
            }
        }

        System.out.println(
                "Uploaded document + "
                        + images.size()
                        + " WebP images to R2."
        );

        System.out.println(
                "R2 object prefix: "
                        + objectPrefix
        );
    }

    private void upload(
            S3Client s3,
            String bucket,
            String key,
            byte[] content,
            String contentType) {

        if (content == null || content.length == 0) {
            throw new IllegalArgumentException(
                    "Cannot upload empty content: "
                            + key
            );
        }

        var request =
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .contentType(contentType)
                        .contentLength(
                                (long) content.length
                        )
                        .build();

        s3.putObject(
                request,
                RequestBody.fromBytes(content)
        );

        System.out.println(
                "Uploaded: "
                        + key
                        + " ("
                        + content.length
                        + " bytes)"
        );
    }

    private String normalizeIndexName(
            String indexName) {

        return indexName
                .trim()
                .toLowerCase()
                .replaceAll(
                        "[^a-z0-9]+",
                        "-"
                )
                .replaceAll(
                        "^-+|-+$",
                        ""
                );
    }
}