package com.innomarket.briefings.llm.perplexity;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.innomarket.briefings.llm.LlmProvider;
import com.innomarket.briefings.llm.LlmRequest;
import com.innomarket.briefings.llm.LlmResponse;
import com.innomarket.briefings.llm.RequestTemplateLoader;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class PerplexityProvider
        implements LlmProvider {

    private static final URI ENDPOINT =
            URI.create(
                    "https://api.perplexity.ai/v1/responses"
            );

    private static final String MODEL =
            "perplexity/sonar";

    private static final String API_KEY_ENV =
            "PERPLEXITY_API_KEY";

    private static final String TEMPLATE =
            "llm/perplexity.json";

    private final Gson gson;
    private final HttpClient httpClient;
    private final RequestTemplateLoader templateLoader;

    public PerplexityProvider() {

        this.gson = new Gson();

        this.httpClient =
                HttpClient.newBuilder()
                        .connectTimeout(
                                Duration.ofSeconds(30)
                        )
                        .build();

        this.templateLoader =
                new RequestTemplateLoader();
    }

    @Override
    public String name() {
        return "perplexity";
    }

    @Override
    public LlmResponse generate(
            LlmRequest request) {

        String apiKey =
                System.getenv(API_KEY_ENV);

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Missing environment variable: "
                            + API_KEY_ENV
            );
        }

        String template =
                templateLoader.load(TEMPLATE);

        String requestBody =
                buildRequestBody(
                        template,
                        request
                );

        HttpRequest httpRequest =
                HttpRequest.newBuilder()
                        .uri(ENDPOINT)
                        .timeout(
                                Duration.ofMinutes(5)
                        )
                        .header(
                                "Authorization",
                                "Bearer " + apiKey
                        )
                        .header(
                                "Content-Type",
                                "application/json"
                        )
                        .POST(
                                HttpRequest.BodyPublishers
                                        .ofString(requestBody)
                        )
                        .build();

        try {

            HttpResponse<String> response =
                    httpClient.send(
                            httpRequest,
                            HttpResponse.BodyHandlers
                                    .ofString()
                    );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Perplexity API returned HTTP "
                                + response.statusCode()
                                + ": "
                                + response.body()
                );
            }

            String text =
                    extractOutputText(
                            response.body()
                    );

            return new LlmResponse(
                    name(),
                    MODEL,
                    text
            );

        } catch (InterruptedException e) {

            Thread.currentThread()
                    .interrupt();

            throw new IllegalStateException(
                    "Perplexity request interrupted",
                    e
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Perplexity API request failed",
                    e
            );
        }
    }

    private String buildRequestBody(
            String template,
            LlmRequest request) {

        JsonObject json =
                gson.fromJson(
                        template,
                        JsonObject.class
                );

        json.addProperty(
                "input",
                request.prompt()
        );

        return gson.toJson(json);
    }

    private String extractOutputText(
            String responseBody) {

        JsonObject response =
                gson.fromJson(
                        responseBody,
                        JsonObject.class
                );

        JsonArray output =
                response.getAsJsonArray("output");

        if (output == null) {
            throw new IllegalStateException(
                    "Perplexity response has no output"
            );
        }

        for (var outputElement : output) {

            JsonObject outputItem =
                    outputElement.getAsJsonObject();

            JsonArray content =
                    outputItem.getAsJsonArray(
                            "content"
                    );

            if (content == null) {
                continue;
            }

            for (var contentElement : content) {

                JsonObject contentItem =
                        contentElement.getAsJsonObject();

                if (!contentItem.has("type")) {
                    continue;
                }

                if ("output_text".equals(
                        contentItem
                                .get("type")
                                .getAsString())) {

                    return contentItem
                            .get("text")
                            .getAsString();
                }
            }
        }

        throw new IllegalStateException(
                "No output_text found in Perplexity response"
        );
    }
}