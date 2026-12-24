package com.innomarket.briefings;

import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.google.genai.types.Schema;
import com.google.genai.types.Type;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PresentationService implements AutoCloseable {

    private static final String MODEL = "gemini-3.8-flash";
    private static final String FALLBACK_MODEL = "gemini-3.5-flash-lite";

    private static final int MAX_ATTEMPTS = 6;

    private static final Pattern RETRY_AFTER_PATTERN = 
            Pattern.compile("retry in ([0-9]+(?:\\.[0-9]+)?)s", Pattern.CASE_INSENSITIVE);

    private final Client client;

    public PresentationService() {
        String apiKey = System.getenv("GEMINI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "GEMINI_API_KEY environment variable is not set"
            );
        }

        this.client = Client.builder()
                .apiKey(apiKey)
                .build();
    }

    @Override
    public void close() {
        // Shuts down internal OkHttp resources to eliminate Maven thread-leak warnings
        if (this.client != null) {
            try {
                this.client.close();
            } catch (Exception e) {
                System.err.println("Failed to close Gemini client: " + e.getMessage());
            }
        }
    }

    public String generatePresentationSpec(
            String indexName,
            String researchContent) {

        byte[] templatePdf = loadTemplatePdf();

        String prompt = buildPrompt(
                indexName,
                researchContent
        );

        GenerateContentConfig config =
                GenerateContentConfig.builder()
                        .responseMimeType("application/json")
                        .responseSchema(buildSchema())
                        .build();

        Content content = Content.fromParts(
                Part.fromText(prompt),
                Part.fromBytes(
                        templatePdf,
                        "application/pdf"
                )
        );

        GenerateContentResponse response =
                generateWithRetry(
                        indexName,
                        content,
                        config
                );

        String text = response.text();

        if (text == null || text.isBlank()) {
            throw new IllegalStateException(
                    "Gemini returned an empty presentation specification"
            );
        }

        return text;
    }

    private GenerateContentResponse generateWithRetry(
            String indexName,
            Content content,
            GenerateContentConfig config) {

        String currentModel = MODEL;
        long nextDelayOverride = -1L;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            if (attempt > 1) {
                long delayMs = (nextDelayOverride > 0) ? nextDelayOverride : getDelayMs(attempt);
                nextDelayOverride = -1L; // Reset override after use

                System.out.println(
                        "Gemini retry for "
                                + indexName
                                + " | attempt="
                                + attempt
                                + "/"
                                + MAX_ATTEMPTS
                                + " | delayMs="
                                + delayMs
                );

                sleep(delayMs);
            }

            try {
                System.out.println(
                        "Gemini presentation generation: "
                                + indexName
                                + " | model="
                                + currentModel
                                + " | attempt="
                                + attempt
                                + "/"
                                + MAX_ATTEMPTS
                );

                GenerateContentResponse response =
                        client.models.generateContent(
                                currentModel,
                                content,
                                config
                        );

                System.out.println(
                        "Gemini presentation generation completed: "
                                + indexName
                                + " | attempt="
                                + attempt
                );

                return response;

            } catch (Exception e) {

                String message = e.getMessage() != null ? e.getMessage() : "";

                // 1. Immediately switch model if primary model experiences high demand / 503
                if (currentModel.equals(MODEL) && is503Error(message)) {
                    System.out.println(
                            "Capacity spike detected on " 
                                    + MODEL 
                                    + ". Switching model to " 
                                    + FALLBACK_MODEL
                    );
                    currentModel = FALLBACK_MODEL;
                }

                // 2. Reject non-retryable errors
                if (!isRetryableServerError(message)) {
                    throw e;
                }

                System.out.println(
                        "Gemini returned a retryable server error for "
                                + indexName
                                + " | model="
                                + currentModel
                                + " | attempt="
                                + attempt
                                + "/"
                                + MAX_ATTEMPTS
                                + " | message="
                                + message
                );

                if (attempt == MAX_ATTEMPTS) {
                    throw new IllegalStateException(
                            "Gemini presentation generation failed after "
                                    + MAX_ATTEMPTS
                                    + " attempts for "
                                    + indexName,
                            e
                    );
                }

                // 3. Extract exact wait duration from 429 quota error messages if present
                long quotaDelayMs = parseQuotaRetryDelayMs(message);
                if (quotaDelayMs > 0) {
                    System.out.println("Rate limit active. Respecting requested backoff: " + quotaDelayMs + "ms");
                    nextDelayOverride = quotaDelayMs;
                }
            }
        }

        throw new IllegalStateException(
                "Gemini presentation generation failed for "
                        + indexName
        );
    }

    private long getDelayMs(int attempt) {
        if (attempt <= 1) return 0;

        // Base exponential delay: 2s, 4s, 8s, 16s... capped at 20s
        long baseDelayMs = (long) (Math.pow(2, attempt - 2) * 2_000);
        long cap = Math.min(baseDelayMs, 20_000);

        // Full Jitter
        return ThreadLocalRandom.current().nextLong(0, cap + 1);
    }

    private boolean is503Error(String message) {
        return message.contains("503")
                || message.contains("high demand")
                || message.contains("Service Unavailable");
    }

    private boolean isRetryableServerError(String message) {
        return is503Error(message)
                || message.contains("429")
                || message.contains("Quota exceeded")
                || message.contains("RESOURCE_EXHAUSTED")
                || message.contains("rate limit");
    }

    private long parseQuotaRetryDelayMs(String message) {
        if (message == null || message.isBlank()) {
            return -1L;
        }

        Matcher matcher = RETRY_AFTER_PATTERN.matcher(message);
        if (matcher.find()) {
            try {
                double seconds = Double.parseDouble(matcher.group(1));
                // Add 1 second safety buffer
                return (long) ((seconds + 1.0) * 1000);
            } catch (NumberFormatException ignored) {
            }
        }
        return -1L;
    }

    private void sleep(long milliseconds) {

        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while waiting to retry Gemini request",
                    e
            );
        }
    }

    private byte[] loadTemplatePdf() {

        String resourcePath =
                "presentation/template/Final-Template.pdf";

        try (InputStream input =
                     getClass()
                             .getClassLoader()
                             .getResourceAsStream(resourcePath)) {

            if (input == null) {
                throw new IllegalStateException(
                        "Presentation template not found: "
                                + resourcePath
                );
            }

            return input.readAllBytes();

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to load presentation template: "
                            + resourcePath,
                    e
            );
        }
    }

    private String buildPrompt(
            String indexName,
            String researchContent) {

        return """
                You are creating the presentation specification for a
                professional daily financial-market briefing.

                INDEX:
                %s

                You have been given TWO inputs:

                1. RESEARCH CONTENT

                This contains the factual research collected from the
                market-research process.

                2. PRESENTATION TEMPLATE

                The attached PDF is a visual representation of the
                approved presentation template.

                IMPORTANT TEMPLATE INSTRUCTIONS:

                Treat the attached presentation template as the
                SOURCE OF TRUTH for the presentation's visual and
                structural design.

                Study the template carefully.

                Preserve its:

                - slide structure
                - visual hierarchy
                - layout patterns
                - title placement
                - subtitle placement
                - content density
                - information grouping
                - metric/KPI treatment
                - source treatment
                - overall professional financial-news style

                Do NOT redesign the presentation.

                Do NOT invent a new visual style.

                Do NOT introduce arbitrary slide layouts that are not
                represented by the supplied template.

                Use the template's existing structure as the basis for
                deciding how the research information should be organized.

                CONTENT RULES:

                Use ONLY information contained in the research content.

                Do not invent:

                - facts
                - numbers
                - companies
                - events
                - dates
                - market movements
                - sources
                - conclusions

                Preserve source URLs whenever they are present in the
                research content.

                Do not perform additional web research.

                The presentation must remain factual and suitable for
                a professional daily market briefing.

                IMPORTANT:

                The response must be a PRESENTATION SPECIFICATION,
                not a rendered presentation.

                The specification will subsequently be used by a
                deterministic Google Slides renderer.

                Therefore every piece of information required to render
                the presentation must be explicitly represented in the
                JSON response.

                RESEARCH CONTENT:

                %s
                """.formatted(
                indexName,
                researchContent
        );
    }

    private Schema buildSchema() {

        Schema itemSchema =
                Schema.builder()
                        .type(Type.Known.OBJECT)
                        .properties(
                                Map.of(
                                        "name",
                                        Schema.builder()
                                                .type(Type.Known.STRING)
                                                .build(),

                                        "headline",
                                        Schema.builder()
                                                .type(Type.Known.STRING)
                                                .build(),

                                        "details",
                                        Schema.builder()
                                                .type(Type.Known.STRING)
                                                .build(),

                                        "source",
                                        Schema.builder()
                                                .type(Type.Known.STRING)
                                                .build()
                                )
                        )
                        .required(Arrays.asList(
                                "name",
                                "headline",
                                "details",
                                "source"
                        ))
                        .build();

        Schema slideSchema =
                Schema.builder()
                        .type(Type.Known.OBJECT)
                        .properties(
                                Map.of(
                                        "slide_number",
                                        Schema.builder()
                                                .type(Type.Known.INTEGER)
                                                .build(),

                                        "slide_type",
                                        Schema.builder()
                                                .type(Type.Known.STRING)
                                                .build(),

                                        "title",
                                        Schema.builder()
                                                .type(Type.Known.STRING)
                                                .build(),

                                        "subtitle",
                                        Schema.builder()
                                                .type(Type.Known.STRING)
                                                .build(),

                                        "bullets",
                                        Schema.builder()
                                                .type(Type.Known.ARRAY)
                                                .items(
                                                        Schema.builder()
                                                                .type(Type.Known.STRING)
                                                                .build()
                                                )
                                                .build(),

                                        "items",
                                        Schema.builder()
                                                .type(Type.Known.ARRAY)
                                                .items(itemSchema)
                                                .build(),

                                        "sources",
                                        Schema.builder()
                                                .type(Type.Known.ARRAY)
                                                .items(
                                                        Schema.builder()
                                                                .type(Type.Known.STRING)
                                                                .build()
                                                )
                                                .build()
                                )
                        )
                        .required(Arrays.asList(
                                "slide_number",
                                "slide_type",
                                "title",
                                "subtitle",
                                "bullets",
                                "items",
                                "sources"
                        ))
                        .build();

        return Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(
                        Map.of(
                                "index",
                                Schema.builder()
                                        .type(Type.Known.STRING)
                                        .build(),

                                "title",
                                Schema.builder()
                                        .type(Type.Known.STRING)
                                        .build(),

                                "subtitle",
                                Schema.builder()
                                        .type(Type.Known.STRING)
                                        .build(),

                                "slides",
                                Schema.builder()
                                        .type(Type.Known.ARRAY)
                                        .items(slideSchema)
                                        .build()
                        )
                )
                .required(Arrays.asList(
                        "index",
                        "title",
                        "subtitle",
                        "slides"
                ))
                .build();
    }

    public record SlideImage(
            int index,
            byte[] png
    ) {
    }
}