package com.innomarket.briefings.service;

import com.innomarket.briefings.config.RazorpayProperties;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RazorpayServiceTest {

    private static final String KEY_SECRET = "test_key_secret";
    private static final String WEBHOOK_SECRET = "test_webhook_secret";

    private final RazorpayService razorpayService =
        new RazorpayService(properties());

    @Test
    void toHexKeepsTwoDigitsForHighBytes() {
        byte[] bytes = {
            0x00,
            0x0f,
            (byte) 0xab,
            (byte) 0xff
        };

        assertEquals(
            "000fabff",
            RazorpayService.toHex(bytes)
        );
    }

    @Test
    void validPaymentSignatureIsAccepted() throws Exception {
        String orderId = "order_123";
        String paymentId = "pay_456";
        String signature =
            hmacSha256Hex(KEY_SECRET, orderId + "|" + paymentId);

        assertTrue(
            razorpayService.verifyPaymentSignature(
                orderId,
                paymentId,
                signature
            )
        );
    }

    @Test
    void tamperedPaymentSignatureIsRejected() throws Exception {
        String orderId = "order_123";
        String paymentId = "pay_456";
        String signature =
            hmacSha256Hex(KEY_SECRET, orderId + "|pay_999");

        assertFalse(
            razorpayService.verifyPaymentSignature(
                orderId,
                paymentId,
                signature
            )
        );
    }

    @Test
    void malformedPaymentSignatureInputsAreRejected() {
        assertFalse(
            razorpayService.verifyPaymentSignature(null, "pay_456", "abc")
        );

        assertFalse(
            razorpayService.verifyPaymentSignature("order_123", null, "abc")
        );

        assertFalse(
            razorpayService.verifyPaymentSignature("order_123", "pay_456", null)
        );

        assertFalse(
            razorpayService.verifyPaymentSignature("order_123", "pay_456", "  ")
        );
    }

    @Test
    void validWebhookSignatureIsAccepted() throws Exception {
        String payload = "{\"event\":\"payment.captured\"}";
        String signature = hmacSha256Hex(WEBHOOK_SECRET, payload);

        assertTrue(
            razorpayService.verifyWebhookSignature(payload, signature)
        );
    }

    @Test
    void tamperedWebhookSignatureIsRejected() throws Exception {
        String payload = "{\"event\":\"payment.captured\"}";
        String signature =
            hmacSha256Hex(WEBHOOK_SECRET, payload + "tampered");

        assertFalse(
            razorpayService.verifyWebhookSignature(payload, signature)
        );
    }

    @Test
    void malformedWebhookSignatureInputsAreRejected() {
        assertFalse(razorpayService.verifyWebhookSignature(null, "abc"));
        assertFalse(razorpayService.verifyWebhookSignature("{}", null));
        assertFalse(razorpayService.verifyWebhookSignature("{}", ""));
    }

    private static RazorpayProperties properties() {
        return new RazorpayProperties() {
            @Override
            public String keyId() {
                return "rzp_test";
            }

            @Override
            public String keySecret() {
                return KEY_SECRET;
            }

            @Override
            public String webhookSecret() {
                return WEBHOOK_SECRET;
            }
        };
    }

    private static String hmacSha256Hex(
        String secret,
        String payload
    ) throws Exception {

        Mac mac = Mac.getInstance("HmacSHA256");

        mac.init(
            new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
            )
        );

        byte[] digest =
            mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));

        StringBuilder hex =
            new StringBuilder(digest.length * 2);

        for (byte value : digest) {
            hex.append(String.format("%02x", value & 0xff));
        }

        return hex.toString();
    }
}
