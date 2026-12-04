package com.innomarket.briefings.controller;

import com.innomarket.briefings.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentWebhookController {

    private final PaymentService paymentService;

    public PaymentWebhookController(
            PaymentService paymentService
    ) {
        this.paymentService =
                paymentService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestHeader(
                    "X-Razorpay-Signature"
            )
            String signature,
            @RequestBody String payload
    ) {
        paymentService.processWebhook(
                payload,
                signature
        );

        return ResponseEntity.ok().build();
    }
}