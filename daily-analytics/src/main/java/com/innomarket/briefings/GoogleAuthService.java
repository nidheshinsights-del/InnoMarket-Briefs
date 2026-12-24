package com.innomarket.briefings;

import com.google.api.client.auth.oauth2.BearerToken;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.auth.oauth2.ClientParametersAuthentication;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.http.GenericUrl;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.gson.GsonFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public final class GoogleAuthService {

    private static final GsonFactory JSON_FACTORY =
            GsonFactory.getDefaultInstance();

    private static final String CLIENT_SECRET_RESOURCE =
            "/google/client_secret.json";

    private static final String REFRESH_TOKEN_RESOURCE =
            "/google/google-refresh-token.txt";

    private static final String TOKEN_SERVER_URL =
            "https://oauth2.googleapis.com/token";

    private GoogleAuthService() {
    }

    public static Credential createCredential(
            HttpTransport httpTransport) {

        try {
            GoogleClientSecrets clientSecrets =
                    loadClientSecrets();

            String clientId =
                    clientSecrets
                            .getDetails()
                            .getClientId();

            String clientSecret =
                    clientSecrets
                            .getDetails()
                            .getClientSecret();

            String refreshToken =
                    loadRefreshToken();

            if (clientId == null || clientId.isBlank()) {
                throw new IllegalStateException(
                        "Google OAuth client ID is missing."
                );
            }

            if (clientSecret == null || clientSecret.isBlank()) {
                throw new IllegalStateException(
                        "Google OAuth client secret is missing."
                );
            }

            Credential credential =
                    new Credential.Builder(
                            BearerToken.authorizationHeaderAccessMethod()
                    )
                            .setTransport(httpTransport)
                            .setJsonFactory(JSON_FACTORY)
                            .setTokenServerUrl(
                                    new GenericUrl(TOKEN_SERVER_URL)
                            )
                            .setClientAuthentication(
                                    new ClientParametersAuthentication(
                                            clientId,
                                            clientSecret
                                    )
                            )
                            .build();

            credential.setRefreshToken(refreshToken);

            /*
             * Refresh immediately.
             *
             * This verifies during Lambda startup that:
             * 1. the OAuth client is valid,
             * 2. the refresh token is valid,
             * 3. Google accepts the credential.
             */
            boolean refreshed =
                    credential.refreshToken();

            if (!refreshed) {
                throw new IllegalStateException(
                        "Google OAuth refresh token could not be refreshed."
                );
            }

            return credential;

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to initialize Google user OAuth credential",
                    e
            );
        }
    }

    private static GoogleClientSecrets loadClientSecrets()
            throws Exception {

        try (InputStream input =
                     GoogleAuthService.class
                             .getResourceAsStream(
                                     CLIENT_SECRET_RESOURCE
                             )) {

            if (input == null) {
                throw new IllegalStateException(
                        "Google OAuth client_secret.json not found at "
                                + CLIENT_SECRET_RESOURCE
                );
            }

            return GoogleClientSecrets.load(
                    JSON_FACTORY,
                    new InputStreamReader(
                            input,
                            StandardCharsets.UTF_8
                    )
            );
        }
    }

    private static String loadRefreshToken()
            throws Exception {

        try (InputStream input =
                     GoogleAuthService.class
                             .getResourceAsStream(
                                     REFRESH_TOKEN_RESOURCE
                             )) {

            if (input == null) {
                throw new IllegalStateException(
                        "Google OAuth refresh token not found at "
                                + REFRESH_TOKEN_RESOURCE
                );
            }

            String refreshToken =
                    new String(
                            input.readAllBytes(),
                            StandardCharsets.UTF_8
                    ).trim();

            if (refreshToken.isBlank()) {
                throw new IllegalStateException(
                        "Google OAuth refresh token is empty."
                );
            }

            return refreshToken;
        }
    }
}
