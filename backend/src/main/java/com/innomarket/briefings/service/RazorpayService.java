package com.innomarket.briefings.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.innomarket.briefings.config.RazorpayProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

@Service
public class RazorpayService {

    private static final String API_BASE =
        "https://api.razorpay.com/v1";

    private static final Duration HTTP_CONNECT_TIMEOUT =
        Duration.ofSeconds(5);

    private static final Duration HTTP_REQUEST_TIMEOUT =
        Duration.ofSeconds(10);

    private final HttpClient httpClient =
        HttpClient.newBuilder()
            .connectTimeout(HTTP_CONNECT_TIMEOUT)
            .build();

    private final RazorpayProperties properties;

    public RazorpayService(
        RazorpayProperties properties
    ) {
        this.properties = properties;
    }

    public JsonObject createOrder(
        String category,
        String cognitoSub
    ) {
        JsonObject body = new JsonObject();

        body.addProperty(
            "amount",
            properties.orderAmountPaise()
        );

        body.addProperty(
            "currency",
            "INR"
        );

        body.addProperty(
            "receipt",
            receipt(category)
        );

        JsonObject notes = new JsonObject();

        notes.addProperty(
            "cognitoSub",
            cognitoSub
        );

        notes.addProperty(
            "category",
            category
        );

        body.add(
            "notes",
            notes
        );

        JsonObject json =
            JsonParser
                .parseString(
                    post(
                        "/orders",
                        body.toString()
                    )
                )
                .getAsJsonObject();

        return json;
    }

    public JsonObject fetchOrder(
        String orderId
    ) {
        return JsonParser
            .parseString(
                get("/orders/" + orderId)
            )
            .getAsJsonObject();
    }

    public JsonObject fetchPayment(
        String paymentId
    ) {
        return JsonParser
            .parseString(
                get("/payments/" + paymentId)
            )
            .getAsJsonObject();
    }

    public JsonObject capturePayment(
        String paymentId,
        long amount,
        String currency
    ) {
        JsonObject body = new JsonObject();
        body.addProperty("amount", amount);
        body.addProperty("currency", currency != null && !currency.isBlank() ? currency : "INR");

        return JsonParser
            .parseString(
                post("/payments/" + paymentId + "/capture", body.toString())
            )
            .getAsJsonObject();
    }

    public boolean verifyPaymentSignature(
        String orderId,
        String paymentId,
        String signature
    ) {
        if (
            orderId == null ||
            paymentId == null ||
            signature == null ||
            orderId.isBlank() ||
            paymentId.isBlank() ||
            signature.isBlank()
        ) {
            return false;
        }

        String payload =
            orderId + "|" + paymentId;

        try {
            Mac mac =
                Mac.getInstance(
                    "HmacSHA256"
                );

            SecretKeySpec key =
                new SecretKeySpec(
                    properties
                        .keySecret()
                        .getBytes(
                            StandardCharsets.UTF_8
                        ),
                    "HmacSHA256"
                );

            mac.init(key);

            String expected =
                toHex(
                    mac.doFinal(
                        payload.getBytes(
                            StandardCharsets.UTF_8
                        )
                    )
                );

            return MessageDigest.isEqual(
                expected.getBytes(
                    StandardCharsets.UTF_8
                ),
                signature.getBytes(
                    StandardCharsets.UTF_8
                )
            );
        } catch (Exception exception) {
            return false;
        }
    }

    public boolean verifyWebhookSignature(
        String payload,
        String signature
    ) {
        if (
            payload == null ||
            signature == null ||
            signature.isBlank()
        ) {
            return false;
        }

        try {
            Mac mac =
                Mac.getInstance(
                    "HmacSHA256"
                );

            SecretKeySpec key =
                new SecretKeySpec(
                    properties
                        .webhookSecret()
                        .getBytes(
                            StandardCharsets.UTF_8
                        ),
                    "HmacSHA256"
                );

            mac.init(key);

            byte[] digest =
                mac.doFinal(
                    payload.getBytes(
                        StandardCharsets.UTF_8
                    )
                );

            String expected =
                toHex(digest);

            return MessageDigest.isEqual(
                expected.getBytes(
                    StandardCharsets.UTF_8
                ),
                signature.getBytes(
                    StandardCharsets.UTF_8
                )
            );

        } catch (Exception exception) {
            return false;
        }
    }

    public String getKeyId() {
        return properties.keyId();
    }

    private String receipt(
        String category
    ) {
        String suffix =
            UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        String receipt =
            category + "-" + suffix;

        if (receipt.length() <= 40) {
            return receipt;
        }

        return receipt.substring(0, 40);
    }

    private String post(
        String path,
        String body
    ) {
        try {
            HttpRequest request =
                HttpRequest
                    .newBuilder()
                    .uri(
                        URI.create(
                            API_BASE + path
                        )
                    )
                    .header(
                        "Authorization",
                        basicAuth()
                    )
                    .header(
                        "Content-Type",
                        "application/json"
                    )
                    .timeout(HTTP_REQUEST_TIMEOUT)
                    .POST(
                        HttpRequest
                            .BodyPublishers
                            .ofString(body)
                    )
                    .build();

            HttpResponse<String> response =
                httpClient.send(
                    request,
                    HttpResponse
                        .BodyHandlers
                        .ofString()
                );

            if (
                response.statusCode() < 200 ||
                response.statusCode() >= 300
            ) {
                throw new IllegalStateException(
                    "Razorpay API error: " +
                    response.body()
                );
            }

            return response.body();

        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(
                "Unable to call Razorpay",
                exception
            );
        }
    }

    private String get(
        String path
    ) {
        try {
            HttpRequest request =
                HttpRequest
                    .newBuilder()
                    .uri(
                        URI.create(
                            API_BASE + path
                        )
                    )
                    .header(
                        "Authorization",
                        basicAuth()
                    )
                    .timeout(HTTP_REQUEST_TIMEOUT)
                    .GET()
                    .build();

            HttpResponse<String> response =
                httpClient.send(
                    request,
                    HttpResponse
                        .BodyHandlers
                        .ofString()
                );

            if (
                response.statusCode() < 200 ||
                response.statusCode() >= 300
            ) {
                throw new IllegalStateException(
                    "Razorpay API error: " +
                    response.body()
                );
            }

            return response.body();

        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException(
                "Unable to call Razorpay",
                exception
            );
        }
    }

    private String basicAuth() {
        String credentials =
            properties.keyId() +
            ":" +
            properties.keySecret();

        return "Basic " +
            Base64
                .getEncoder()
                .encodeToString(
                    credentials.getBytes(
                        StandardCharsets.UTF_8
                    )
                );
    }

    static String toHex(byte[] bytes) {
        StringBuilder result =
            new StringBuilder(
                bytes.length * 2
            );

        for (byte value : bytes) {
            result.append(
                String.format(
                    "%02x",
                    value & 0xff
                )
            );
        }

        return result.toString();
    }
}