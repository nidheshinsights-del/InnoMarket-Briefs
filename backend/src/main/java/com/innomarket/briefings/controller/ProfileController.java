package com.innomarket.briefings.controller;

import com.innomarket.briefings.error.ApiError;
import com.innomarket.briefings.model.UpdateProfileRequest;
import com.innomarket.briefings.model.UserProfile;
import com.innomarket.briefings.service.UserProfileService;

import com.innomarket.briefings.storage.ProfilePictureStorageService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserProfileService userProfileService;
    private final ProfilePictureStorageService profilePictureStorageService;

    public ProfileController(
            UserProfileService userProfileService,
            ProfilePictureStorageService profilePictureStorageService
    ) {
        this.userProfileService = userProfileService;
        this.profilePictureStorageService = profilePictureStorageService;
    }

    @GetMapping
    public ResponseEntity<UserProfile> getProfile(
            Authentication authentication
    ) {

        String cognitoSub = authentication.getName();
        String username = extractUsername(authentication);

        UserProfile profile =
                userProfileService.getOrCreateProfile(
                        cognitoSub,
                        username
                );

        if (profile != null && profile.profilePictureKey() != null
                && profile.profilePictureKey().startsWith("profile-pictures/")) {
            String freshUrl = profilePictureStorageService.resolveUrl(
                    profile.profilePictureKey(),
                    profile.profilePictureUrl()
            );
            if (freshUrl != null && !freshUrl.equals(profile.profilePictureUrl())) {
                profile = new UserProfile(
                        profile.cognitoSub(),
                        profile.email(),
                        profile.firstName(),
                        profile.lastName(),
                        profile.displayName(),
                        freshUrl,
                        profile.profilePictureKey(),
                        profile.createdAt(),
                        profile.updatedAt()
                );
            }
        }

        return ResponseEntity.ok(profile);
    }

    @PutMapping
    public ResponseEntity<UserProfile> updateProfile(
            Authentication authentication,
            @RequestBody UpdateProfileRequest request
    ) {

        String cognitoSub = authentication.getName();

        UserProfile profile =
                userProfileService.updateProfile(
                        cognitoSub,
                        request
                );

        return ResponseEntity.ok(profile);
    }

    @PostMapping("/picture")
    public ResponseEntity<?> uploadPicture(
            Authentication authentication,
            @RequestParam("file") MultipartFile file
    ) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    new ApiError(400, "BAD_REQUEST", "File is required")
            );
        }

        String cognitoSub = authentication.getName();

        try {
            byte[] bytes = file.getBytes();
            String contentType = file.getContentType() != null && !file.getContentType().isBlank()
                    ? file.getContentType()
                    : "image/jpeg";

            var result = profilePictureStorageService.store(cognitoSub, bytes, contentType);
            userProfileService.updateProfilePicture(cognitoSub, result.url(), result.key());

            return ResponseEntity.ok(Map.of(
                    "profilePictureUrl", result.url(),
                    "profilePictureKey", result.key()
            ));
        } catch (IOException e) {
            return ResponseEntity.internalServerError().body(
                    new ApiError(500, "INTERNAL_SERVER_ERROR", "Failed to process image")
            );
        }
    }

    @DeleteMapping("/picture")
    public ResponseEntity<Void> deletePicture(
            Authentication authentication
    ) {
        String cognitoSub = authentication.getName();
        UserProfile current = userProfileService.getOrCreateProfile(
                cognitoSub,
                extractUsername(authentication)
        );
        if (current != null && current.profilePictureKey() != null) {
            profilePictureStorageService.delete(current.profilePictureKey());
        }
        userProfileService.updateProfilePicture(cognitoSub, null, null);
        return ResponseEntity.ok().build();
    }

    private String extractUsername(
            Authentication authentication
    ) {

        Object details = authentication.getDetails();

        if (details instanceof Map<?, ?> claims) {
            Object username = claims.get("username");
            if (username != null && !username.toString().isBlank()) {
                return username.toString();
            }
        }

        return authentication.getName();
    }
}
