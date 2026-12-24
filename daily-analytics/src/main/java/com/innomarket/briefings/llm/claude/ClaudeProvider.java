package com.innomarket.briefings.llm.claude;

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

public final class ClaudeProvider
        implements LlmProvider {

    private static final URI ENDPOINT =
            URI.create(
                    "https://api.anthropic.com/v1/messages"
            );

    private static final String MODEL =
            "claude-sonnet-5";

    private static final String API_KEY_ENV =
            "ANTHROPIC_API_KEY";

    private static final String TEMPLATE =
            "llm/claude.json";

    private final Gson gson;
    private final HttpClient httpClient;
    private final RequestTemplateLoader templateLoader;

    public ClaudeProvider() {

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
        return "claude";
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
                                "anthropic-version",
                                "2023-06-01"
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
                        "Claude API returned HTTP "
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
                    "Claude request interrupted",
                    e
            );

        } catch (Exception e) {

            throw new IllegalStateException(
                    "Claude API request failed",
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

        JsonArray messages =
                json.getAsJsonArray("messages");

        JsonObject message =
                messages
                        .get(0)
                        .getAsJsonObject();

        JsonArray content =
                new JsonArray();

        JsonObject textBlock =
                new JsonObject();

        textBlock.addProperty(
                "type",
                "text"
        );

        textBlock.addProperty(
                "text",
                request.prompt()
        );

        content.add(textBlock);

        message.add(
                "content",
                content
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

        JsonArray content =
                response.getAsJsonArray("content");

        if (content == null) {
            throw new IllegalStateException(
                    "Claude response has no content"
            );
        }

        StringBuilder result =
                new StringBuilder();

        for (var element : content) {

            JsonObject block =
                    element.getAsJsonObject();

            if (!block.has("type")) {
                continue;
            }

            if ("text".equals(
                    block.get("type").getAsString())) {

                if (result.length() > 0) {
                    result.append('\n');
                }

                result.append(
                        block.get("text").getAsString()
                );
            }
        }

        if (result.isEmpty()) {
            throw new IllegalStateException(
                    "No text content found in Claude response"
            );
        }

        return result.toString();
    }
}