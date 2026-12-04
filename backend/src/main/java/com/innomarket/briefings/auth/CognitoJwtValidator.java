package com.innomarket.briefings.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Component
public class CognitoJwtValidator {

    private static final Duration JWKS_CACHE_TTL =
            Duration.ofHours(1);

    private static final Duration HTTP_CONNECT_TIMEOUT =
            Duration.ofSeconds(5);

    private static final Duration HTTP_REQUEST_TIMEOUT =
            Duration.ofSeconds(10);

    private final CognitoProperties properties;
    private final HttpClient httpClient;

    private final Object jwksLock = new Object();

    private volatile JWKSet cachedJwkSet;
    private volatile Instant cachedUntil = Instant.EPOCH;

    public CognitoJwtValidator(CognitoProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(HTTP_CONNECT_TIMEOUT)
                .build();
    }

    public JWTClaimsSet validate(String token) {

        try {
            SignedJWT signedJWT = SignedJWT.parse(token);

            JWSHeader header = signedJWT.getHeader();

            if (!JWSAlgorithm.RS256.equals(header.getAlgorithm())) {
                throw new SecurityException("Unsupported JWT algorithm");
            }

            String keyId = header.getKeyID();

            if (keyId == null || keyId.isBlank()) {
                throw new SecurityException("JWT is missing key ID");
            }

            JWKSet jwkSet = getJwkSet(keyId);

            JWK jwk = jwkSet.getKeyByKeyId(keyId);

            if (!(jwk instanceof RSAKey rsaKey)) {
                throw new SecurityException("JWT signing key is not RSA");
            }

            boolean signatureValid =
                    signedJWT.verify(
                            new RSASSAVerifier(rsaKey.toRSAPublicKey())
                    );

            if (!signatureValid) {
                throw new SecurityException("Invalid JWT signature");
            }

            JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

            String expectedIssuer =
                    "https://cognito-idp."
                            + properties.region()
                            + ".amazonaws.com/"
                            + properties.userPoolId();

            if (!expectedIssuer.equals(claims.getIssuer())) {
                throw new SecurityException("Invalid JWT issuer");
            }

            Date expirationTime = claims.getExpirationTime();

            if (expirationTime == null
                    || expirationTime.toInstant().isBefore(Instant.now())) {
                throw new SecurityException("JWT has expired");
            }

            String tokenUse = claims.getStringClaim("token_use");

            if (!"access".equals(tokenUse)) {
                throw new SecurityException("JWT is not an access token");
            }

            String clientId = claims.getStringClaim("client_id");

            if (!properties.clientId().equals(clientId)) {
                throw new SecurityException(
                        "JWT was issued to an unexpected app client"
                );
            }

            String subject = claims.getSubject();

            if (subject == null || subject.isBlank()) {
                throw new SecurityException("JWT is missing subject");
            }

            return claims;

        } catch (SecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new SecurityException(
                    "Unable to validate Cognito JWT",
                    e
            );
        }
    }

    /**
     * Returns a cached JWKS while it is still fresh and contains the
     * requested key. Otherwise refetches it, so a rotated signing key
     * is picked up without an outbound call on every authenticated request.
     */
    private JWKSet getJwkSet(String keyId) throws Exception {

        JWKSet current = cachedJwkSet;

        if (current != null
                && Instant.now().isBefore(cachedUntil)
                && current.getKeyByKeyId(keyId) != null) {
            return current;
        }

        synchronized (jwksLock) {

            current = cachedJwkSet;

            if (current != null
                    && Instant.now().isBefore(cachedUntil)
                    && current.getKeyByKeyId(keyId) != null) {
                return current;
            }

            JWKSet fetched = fetchJwkSet();

            cachedJwkSet = fetched;
            cachedUntil = Instant.now().plus(JWKS_CACHE_TTL);

            return fetched;
        }
    }

    private JWKSet fetchJwkSet() throws Exception {

        String jwksUrl =
                "https://cognito-idp."
                        + properties.region()
                        + ".amazonaws.com/"
                        + properties.userPoolId()
                        + "/.well-known/jwks.json";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(jwksUrl))
                .timeout(HTTP_REQUEST_TIMEOUT)
                .GET()
                .build();

        HttpResponse<String> response =
                httpClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofString()
                );

        if (response.statusCode() != 200) {
            throw new SecurityException(
                    "Unable to retrieve Cognito JWKS"
            );
        }

        return JWKSet.parse(response.body());
    }
}