package com.innomarket.briefings.controller;

import com.innomarket.briefings.model.CheckoutResponse;
import com.innomarket.briefings.model.ConfirmPaymentRequest;
import com.innomarket.briefings.model.CreatePaymentRequest;
import com.innomarket.briefings.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(
            PaymentService paymentService
    ) {
        this.paymentService =
                paymentService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutResponse> checkout(
            Authentication authentication,
            @RequestBody CreatePaymentRequest request
    ) {
        return ResponseEntity.ok(
                paymentService.createCheckout(
                        authentication.getName(),
                        request.category()
                )
        );
    }

    @PostMapping("/confirm")
    public ResponseEntity<Void> confirm(
            Authentication authentication,
            @RequestBody ConfirmPaymentRequest request
    ) {
        paymentService.confirmPayment(
                authentication.getName(),
                request.razorpayOrderId(),
                request.razorpayPaymentId(),
                request.razorpaySignature()
        );

        return ResponseEntity.ok().build();
    }
}