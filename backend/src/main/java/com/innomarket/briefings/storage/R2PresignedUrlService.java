package com.innomarket.briefings.storage;

import com.innomarket.briefings.config.R2Properties;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.time.Duration;

@Service
public class R2PresignedUrlService {

    private final S3Presigner r2S3Presigner;
    private final R2Properties r2Properties;

    public R2PresignedUrlService(
            S3Presigner r2S3Presigner,
            R2Properties r2Properties
    ) {
        this.r2S3Presigner = r2S3Presigner;
        this.r2Properties = r2Properties;
    }

    public String generateDownloadUrl(String r2Key) {

        GetObjectRequest getObjectRequest =
                GetObjectRequest.builder()
                        .bucket(r2Properties.bucketName())
                        .key(r2Key)
                        .build();

        GetObjectPresignRequest presignRequest =
                GetObjectPresignRequest.builder()
                        .signatureDuration(
                                Duration.ofMinutes(
                                        r2Properties.presignedUrlDurationMinutes()
                                )
                        )
                        .getObjectRequest(getObjectRequest)
                        .build();

        PresignedGetObjectRequest presignedRequest =
                r2S3Presigner.presignGetObject(presignRequest);

        return presignedRequest.url().toString();
    }
}
