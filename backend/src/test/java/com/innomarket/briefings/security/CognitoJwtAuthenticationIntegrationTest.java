package com.innomarket.briefings.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(
        named = "RUN_LIVE_INTEGRATION_TESTS",
        matches = "true"
)
class CognitoJwtAuthenticationIntegrationTest {

    private static final String TABLE_NAME =
            "MarketBriefings";

    private static final String TEST_COGNITO_SUB =
            "e4b8e408-60b1-70e8-3606-4337d6337e8d";

    private static final String TEST_CATEGORY =
            "NASDAQ100";

    private static final String OTHER_CATEGORY =
            "NIFTY50";

    private static final Path TOKEN_FILE =
            Path.of(
                    System.getProperty("user.dir"),
                    "target",
                    "cognito-access-token.txt"
            );

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DynamoDbClient dynamoDbClient;

    @AfterEach
    void cleanup() throws Exception {

        deleteTestMembership(TEST_CATEGORY);
        deleteTestMembership(OTHER_CATEGORY);

        Files.deleteIfExists(TOKEN_FILE);
    }

    /*
     * ============================================================
     * 200 TESTS
     * ============================================================
     */

    @Test
    void activeMembershipAllowsContentAccess()
            throws Exception {

        createMembership(
                TEST_CATEGORY,
                true
        );

        String accessToken =
                acquireAccessToken();

        int status =
                mockMvc.perform(
                                get(
                                        "/api/content/NASDAQ100/2026-09-24"
                                )
                                .header(
                                        "Authorization",
                                        "Bearer " + accessToken
                                )
                        )
                        .andReturn()
                        .getResponse()
                        .getStatus();

        assertTrue(
                status == 200,
                "Expected HTTP 200 for authenticated user with active membership, but received "
                        + status
        );
    }

    @Test
    void contentResponseContainsSignedUrls()
            throws Exception {

        createMembership(
                TEST_CATEGORY,
                true
        );

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/NASDAQ100/2026-09-24"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        jsonPath("$.type")
                                .value("DAILY_CONTENT")
                )
                .andExpect(
                        jsonPath("$.category")
                                .value("NASDAQ100")
                )
                .andExpect(
                        jsonPath("$.date")
                                .value("2026-09-24")
                )
                .andExpect(
                        jsonPath("$.research.r2Key")
                                .value(
                                        "research/nasdaq100/2026-09-24/research.pdf"
                                )
                )
                .andExpect(
                        jsonPath("$.research.url")
                                .isNotEmpty()
                )
                .andExpect(
                        jsonPath("$.images[0].r2Key")
                                .value(
                                        "images/nasdaq100/2026-09-24/001.webp"
                                )
                )
                .andExpect(
                        jsonPath("$.images[0].url")
                                .isNotEmpty()
                );
    }

    /*
     * ============================================================
     * 403 TESTS
     * ============================================================
     */

    @Test
    void missingMembershipReturnsForbidden()
            throws Exception {

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/NASDAQ100/2026-09-24"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 403,
                                        "Expected HTTP 403"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(403)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("FORBIDDEN")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Active membership required"
                                )
                );
    }

    @Test
    void inactiveMembershipReturnsForbidden()
            throws Exception {

        createMembership(
                TEST_CATEGORY,
                false
        );

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/NASDAQ100/2026-09-24"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 403,
                                        "Expected HTTP 403"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(403)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("FORBIDDEN")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Active membership required"
                                )
                );
    }

    @Test
    void wrongCategoryMembershipReturnsForbidden()
            throws Exception {

        createMembership(
                TEST_CATEGORY,
                true
        );

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/NIFTY50/2026-09-24"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 403,
                                        "Expected HTTP 403"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(403)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("FORBIDDEN")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Active membership required"
                                )
                );
    }

    /*
     * ============================================================
     * 404 TESTS
     * ============================================================
     */

    @Test
    void missingContentReturnsNotFound()
            throws Exception {

        createMembership(
                TEST_CATEGORY,
                true
        );

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/NASDAQ100/2099-01-01"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 404,
                                        "Expected HTTP 404"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(404)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("NOT_FOUND")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Content not found"
                                )
                );
    }

    /*
     * ============================================================
     * 400 TESTS
     * ============================================================
     */

    @Test
    void unsupportedCategoryReturnsBadRequest()
            throws Exception {

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/APPLE/2026-09-24"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 400,
                                        "Expected HTTP 400"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(400)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("BAD_REQUEST")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Unsupported content category"
                                )
                );
    }

    @Test
    void lowercaseCategoryReturnsBadRequest()
            throws Exception {

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/nasdaq100/2026-09-24"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 400,
                                        "Expected HTTP 400"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(400)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("BAD_REQUEST")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Unsupported content category"
                                )
                );
    }

    @Test
    void invalidDateFormatReturnsBadRequest()
            throws Exception {

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/NASDAQ100/24-09-2026"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 400,
                                        "Expected HTTP 400"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(400)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("BAD_REQUEST")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Invalid date. Expected YYYY-MM-DD"
                                )
                );
    }

    @Test
    void impossibleDateReturnsBadRequest()
            throws Exception {

        String accessToken =
                acquireAccessToken();

        mockMvc.perform(
                        get(
                                "/api/content/NASDAQ100/2026-02-30"
                        )
                        .header(
                                "Authorization",
                                "Bearer " + accessToken
                        )
                )
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getStatus() == 400,
                                        "Expected HTTP 400"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value(400)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value("BAD_REQUEST")
                )
                .andExpect(
                        jsonPath("$.message")
                                .value(
                                        "Invalid date. Expected YYYY-MM-DD"
                                )
                );
    }

    /*
     * ============================================================
     * 401 TESTS
     * ============================================================
     */

    @Test
    void missingJwtReturnsUnauthorized()
            throws Exception {

        mockMvc.perform(
                    get(
                            "/api/content/NASDAQ100/2026-09-24"
                    )
            )
            .andExpect(
                    result ->
                            assertTrue(
                                    result.getResponse()
                                            .getStatus() == 401,
                                    "Expected HTTP 401"
                            )
            )
            .andExpect(
                    jsonPath("$.status")
                            .value(401)
            )
            .andExpect(
                    jsonPath("$.error")
                            .value("UNAUTHORIZED")
            )
            .andExpect(
                    jsonPath("$.message")
                            .value("Authentication required")
            );

    }

    @Test
    void invalidJwtReturnsUnauthorized()
            throws Exception {

        mockMvc.perform(
                    get(
                            "/api/content/NASDAQ100/2026-09-24"
                    )
                    .header(
                            "Authorization",
                            "Bearer invalid.jwt.token"
                    )
            )
            .andExpect(
                    result ->
                            assertTrue(
                                    result.getResponse()
                                            .getStatus() == 401,
                                    "Expected HTTP 401"
                            )
            )
            .andExpect(
                    jsonPath("$.status")
                            .value(401)
            )
            .andExpect(
                    jsonPath("$.error")
                            .value("UNAUTHORIZED")
            )
            .andExpect(
                    jsonPath("$.message")
                            .value("Authentication required")
            );

    }

    /*
     * ============================================================
     * TEST HELPERS
     * ============================================================
     */

    private String acquireAccessToken()
            throws Exception {

        String password =
                System.getenv("COGNITO_TEST_PASSWORD");

        Assumptions.assumeTrue(
                password != null && !password.isBlank(),
                "COGNITO_TEST_PASSWORD environment variable is not set"
        );

        runCognitoTokenAcquisition();

        assertTrue(
                Files.exists(TOKEN_FILE),
                "Cognito access token file was not created"
        );

        String accessToken =
                Files.readString(
                        TOKEN_FILE,
                        StandardCharsets.UTF_8
                ).trim();

        assertTrue(
                !accessToken.isBlank(),
                "Cognito access token is empty"
        );

        return accessToken;
    }

    private void createMembership(
                String category,
                boolean active
        ) {
        Map<String, AttributeValue> item =
                Map.of(
                        "PK",
                        AttributeValue.builder()
                                .s(
                                        "USER#"
                                                + TEST_COGNITO_SUB
                                )
                                .build(),

                        "SK",
                        AttributeValue.builder()
                                .s(
                                        "MEMBERSHIP#"
                                                + category
                                )
                                .build(),

                        "cognitoSub",
                        AttributeValue.builder()
                                .s(TEST_COGNITO_SUB)
                                .build(),

                        "category",
                        AttributeValue.builder()
                                .s(category)
                                .build(),

                        "status",
                        AttributeValue.builder()
                                .s(active ? "ACTIVE" : "INACTIVE")
                                .build()
                );

        dynamoDbClient.putItem(
                PutItemRequest.builder()
                        .tableName(TABLE_NAME)
                        .item(item)
                        .build()
        );
        }

    private void deleteTestMembership(
            String category
    ) {

        dynamoDbClient.deleteItem(
                DeleteItemRequest.builder()
                        .tableName(TABLE_NAME)
                        .key(
                                Map.of(
                                        "PK",
                                        AttributeValue.builder()
                                                .s(
                                                        "USER#"
                                                                + TEST_COGNITO_SUB
                                                )
                                                .build(),

                                        "SK",
                                        AttributeValue.builder()
                                                .s(
                                                        "MEMBERSHIP#"
                                                                + category
                                                )
                                                .build()
                                )
                        )
                        .build()
        );
    }

    private void runCognitoTokenAcquisition()
            throws Exception {

        Path jsDirectory =
                Path.of(
                        System.getProperty("user.dir"),
                        "cognito-js-test"
                );

        Path jsTestFile =
                jsDirectory.resolve(
                        "test-token.js"
                );

        assertTrue(
                Files.exists(jsTestFile),
                "Cognito JS token test not found: "
                        + jsTestFile
        );

        ProcessBuilder processBuilder =
                new ProcessBuilder(
                        "node",
                        jsTestFile.toString()
                );

        processBuilder
                .directory(jsDirectory.toFile())
                .redirectErrorStream(true);

        Process process =
                processBuilder.start();

        String output =
                new String(
                        process.getInputStream()
                                .readAllBytes(),
                        StandardCharsets.UTF_8
                );

        int exitCode =
                process.waitFor();

        System.out.print(output);

        assertTrue(
                exitCode == 0,
                "Cognito JS token acquisition failed"
        );
    }
}