package com.innomarket.briefings.llm.grok;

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

public final class GrokProvider
        implements LlmProvider {

    private static final URI ENDPOINT =
            URI.create(
                    "https://api.x.ai/v1/responses"
            );

    private static final String MODEL =
            "grok-4.7";

    private static final String API_KEY_ENV =
            "XAI_API_KEY";

    private static final String TEMPLATE =
            "llm/grok.json";

    private final Gson gson;
    private final HttpClient httpClient;
    private final RequestTemplateLoader templateLoader;

    public GrokProvider() {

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
        return "grok";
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
                                Duration.ofMinutes(10)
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
                        "Grok API returned HTTP "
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
                    "Grok request interrupted",
                    e
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Grok API request failed",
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
                    "Grok response has no output"
            );
        }

        StringBuilder result =
                new StringBuilder();

        for (var element : output) {

            JsonObject outputItem =
                    element.getAsJsonObject();

            if (!"message".equals(
                    outputItem.get("type").getAsString())) {
                continue;
            }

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

                if (!"output_text".equals(
                        contentItem
                                .get("type")
                                .getAsString())) {
                    continue;
                }

                if (result.length() > 0) {
                    result.append('\n');
                }

                result.append(
                        contentItem
                                .get("text")
                                .getAsString()
                );
            }
        }

        if (result.isEmpty()) {
            throw new IllegalStateException(
                    "No output_text found in Grok response"
            );
        }

        return result.toString();
    }
}