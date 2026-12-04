package com.innomarket.briefings.service;

import com.innomarket.briefings.auth.CognitoUserService;
import com.innomarket.briefings.model.UpdateProfileRequest;
import com.innomarket.briefings.model.UserProfile;
import com.innomarket.briefings.repository.UserProfileRepository;

import org.springframework.stereotype.Service;

@Service
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final CognitoUserService cognitoUserService;

    public UserProfileService(
            UserProfileRepository userProfileRepository,
            CognitoUserService cognitoUserService
    ) {
        this.userProfileRepository = userProfileRepository;
        this.cognitoUserService = cognitoUserService;
    }

    public UserProfile getOrCreateProfile(
            String cognitoSub,
            String username
    ) {

        UserProfile existing =
                userProfileRepository.findProfile(cognitoSub);

        if (existing != null) {

            if (existing.email() == null
                    || existing.email().isBlank()) {

                String email =
                        cognitoUserService.getEmail(username);

                if (email != null && !email.isBlank()) {
                    return userProfileRepository.updateEmail(
                            cognitoSub,
                            email
                    );
                }
            }

            return existing;
        }

        String email =
                cognitoUserService.getEmail(username);
        String firstName =
                cognitoUserService.getAttribute(username, "given_name");
        String lastName =
                cognitoUserService.getAttribute(username, "family_name");
        String displayName =
                cognitoUserService.getAttribute(username, "name");

        if (displayName == null && (firstName != null || lastName != null)) {
            displayName = String.join(" ",
                    java.util.stream.Stream.of(firstName, lastName)
                            .filter(s -> s != null && !s.isBlank())
                            .toList());
        }

        UserProfile created = userProfileRepository.createProfile(
                cognitoSub,
                email
        );

        if ((firstName != null && !firstName.isBlank()) ||
                (lastName != null && !lastName.isBlank()) ||
                (displayName != null && !displayName.isBlank())) {
            return userProfileRepository.updateProfile(
                    cognitoSub,
                    firstName,
                    lastName,
                    displayName
            );
        }

        return created;
    }

    public UserProfile updateProfile(
            String cognitoSub,
            UpdateProfileRequest request
    ) {

        validate(request);

        return userProfileRepository.updateProfile(
                cognitoSub,
                request.firstName(),
                request.lastName(),
                request.displayName()
        );
    }

    public UserProfile updateProfilePicture(
            String cognitoSub,
            String pictureUrl,
            String pictureKey
    ) {
        return userProfileRepository.updateProfilePicture(
                cognitoSub,
                pictureUrl,
                pictureKey
        );
    }

    private void validate(
            UpdateProfileRequest request
    ) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Profile request is required"
            );
        }

        validateLength(
                request.firstName(),
                "firstName",
                100
        );

        validateLength(
                request.lastName(),
                "lastName",
                100
        );

        validateLength(
                request.displayName(),
                "displayName",
                150
        );
    }

    private void validateLength(
            String value,
            String field,
            int maxLength
    ) {

        if (value == null) {
            return;
        }

        if (value.length() > maxLength) {
            throw new IllegalArgumentException(
                    field + " exceeds maximum length"
            );
        }
    }
}
