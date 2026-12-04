package com.innomarket.briefings.storage;

import com.innomarket.briefings.config.R2Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.util.Base64;

@Service
public class ProfilePictureStorageService {

    private static final Logger log =
            LoggerFactory.getLogger(ProfilePictureStorageService.class);

    private final S3Client r2S3Client;
    private final R2PresignedUrlService r2PresignedUrlService;
    private final R2Properties r2Properties;

    public ProfilePictureStorageService(
            S3Client r2S3Client,
            R2PresignedUrlService r2PresignedUrlService,
            R2Properties r2Properties
    ) {
        this.r2S3Client = r2S3Client;
        this.r2PresignedUrlService = r2PresignedUrlService;
        this.r2Properties = r2Properties;
    }

    public record UploadResult(String key, String url) {}

    public UploadResult store(String cognitoSub, byte[] bytes, String contentType) {
        String ext = extensionFor(contentType);
        String key = "profile-pictures/" + cognitoSub + "/avatar." + ext;

        try {
            r2S3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(r2Properties.bucketName())
                            .key(key)
                            .contentType(contentType)
                            .build(),
                    RequestBody.fromBytes(bytes)
            );
            String url = r2PresignedUrlService.generateDownloadUrl(key);
            return new UploadResult(key, url);
        } catch (Exception e) {
            log.warn("Cloudflare R2 upload unavailable ({}), falling back to Data URL", e.getMessage());
            String base64 = Base64.getEncoder().encodeToString(bytes);
            String dataUrl = "data:" + contentType + ";base64," + base64;
            return new UploadResult("local:" + cognitoSub, dataUrl);
        }
    }

    public void delete(String key) {
        if (key == null || !key.startsWith("profile-pictures/")) {
            return;
        }

        try {
            r2S3Client.deleteObject(
                    DeleteObjectRequest.builder()
                            .bucket(r2Properties.bucketName())
                            .key(key)
                            .build()
            );
        } catch (Exception e) {
            log.warn("Failed to delete profile picture {} from R2: {}", key, e.getMessage());
        }
    }

    public String resolveUrl(String key, String existingUrl) {
        if (key != null && key.startsWith("profile-pictures/")) {
            try {
                return r2PresignedUrlService.generateDownloadUrl(key);
            } catch (Exception e) {
                log.warn("Failed to generate download URL for key {}: {}", key, e.getMessage());
                return existingUrl;
            }
        }
        return existingUrl;
    }

    private String extensionFor(String contentType) {
        if (contentType == null) {
            return "jpg";
        }
        return switch (contentType.toLowerCase()) {
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            case "image/gif" -> "gif";
            default -> "jpg";
        };
    }
}
