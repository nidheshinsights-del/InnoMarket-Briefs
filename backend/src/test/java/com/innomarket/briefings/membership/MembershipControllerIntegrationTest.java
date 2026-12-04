package com.innomarket.briefings.membership;

import com.innomarket.briefings.auth.CognitoJwtValidator;
import com.innomarket.briefings.model.Membership;
import com.innomarket.briefings.repository.MembershipRepository;
import com.innomarket.briefings.service.ContentService;
import java.time.LocalDate;
import java.time.ZoneOffset;

import com.nimbusds.jwt.JWTClaimsSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MembershipControllerIntegrationTest {

    private static final String TEST_SUBJECT = "test-customer";
    private static final String TEST_TOKEN = "test-access-token";
    private static final String TEST_CATEGORY = "NASDAQ100";
    private static final String MEMBERSHIP_URL = "/api/memberships/" + TEST_CATEGORY;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CognitoJwtValidator jwtValidator;

    @MockitoBean
    private MembershipRepository membershipRepository;

    @MockitoBean
    private ContentService contentService;

    @BeforeEach
    void mockCustomerToken() {
        when(jwtValidator.validate(TEST_TOKEN)).thenReturn(
                new JWTClaimsSet.Builder()
                        .subject(TEST_SUBJECT)
                        .claim("username", TEST_SUBJECT)
                        .build()
        );
    }

    @Test
    void membershipWriteEndpointIsNotExposed() throws Exception {
        mockMvc.perform(
                        put("/api/memberships")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "category": "NASDAQ100",
                                          "status": "ACTIVE",
                                          "startDate": "2026-09-27",
                                          "endDate": "2026-12-31"
                                        }
                                        """)
                )
                .andExpect(status().is4xxClientError());

        verifyNoInteractions(membershipRepository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"start", "end", "expired", "future", "missing", "invalid", "reversed"})
    void contentAccessRequiresCurrentMembershipDates(String scenario) throws Exception {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String yesterday = today.minusDays(1).toString();
        String tomorrow = today.plusDays(1).toString();
        String start = switch (scenario) {
            case "start" -> today.toString();
            case "future", "reversed" -> tomorrow;
            default -> yesterday;
        };
        String end = switch (scenario) {
            case "end" -> today.toString();
            case "expired", "reversed" -> yesterday;
            case "missing" -> null;
            case "invalid" -> "2026-02-30";
            default -> tomorrow;
        };
        when(membershipRepository.findMembership(TEST_SUBJECT, TEST_CATEGORY))
                .thenReturn(new Membership(TEST_CATEGORY, "ACTIVE", start, end));

        // Malformed or out-of-window entitlements are rejected before content lookup.
        int expectedStatus = switch (scenario) {
            case "start", "end" -> 404;
            default -> 403;
        };
        mockMvc.perform(
                        get("/api/content/" + TEST_CATEGORY + "/" + today)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                )
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void missingMembershipReturnsNotFound() throws Exception {
        mockMvc.perform(
                        get(MEMBERSHIP_URL)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                )
                .andExpect(status().isNotFound());
    }

    @Test
    void getReturnsPersistedMembership() throws Exception {
        when(membershipRepository.findMembership(TEST_SUBJECT, TEST_CATEGORY))
                .thenReturn(new Membership(TEST_CATEGORY, "ACTIVE", "2026-09-27", "2026-12-31"));

        mockMvc.perform(
                        get(MEMBERSHIP_URL)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value(TEST_CATEGORY))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startDate").value("2026-09-27"))
                .andExpect(jsonPath("$.endDate").value("2026-12-31"));
    }

    @Test
    void unsupportedCategoryReturnsBadRequest() throws Exception {
        mockMvc.perform(
                        get("/api/memberships/APPLE")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TEST_TOKEN)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @Test
    void unauthenticatedRequestReturnsUnauthorized() throws Exception {
        mockMvc.perform(get(MEMBERSHIP_URL))
                .andExpect(status().isUnauthorized());
    }
}
