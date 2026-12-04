package com.innomarket.briefings.service;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.innomarket.briefings.model.CheckoutResponse;
import com.innomarket.briefings.model.Membership;
import com.innomarket.briefings.model.Transaction;
import com.innomarket.briefings.repository.MembershipRepository;
import com.innomarket.briefings.repository.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class PaymentService {

    private static final String ACTIVE =
        "ACTIVE";

    private final RazorpayService razorpayService;

    private final TransactionRepository transactionRepository;

    private final MembershipRepository membershipRepository;

    public PaymentService(
        RazorpayService razorpayService,
        TransactionRepository transactionRepository
    ) {
        this(razorpayService, transactionRepository, null);
    }

    @Autowired
    public PaymentService(
        RazorpayService razorpayService,
        TransactionRepository transactionRepository,
        MembershipRepository membershipRepository
    ) {
        this.razorpayService =
            razorpayService;

        this.transactionRepository =
            transactionRepository;

        this.membershipRepository =
            membershipRepository;
    }

    public CheckoutResponse createCheckout(
        String cognitoSub,
        String category
    ) {
        validateCategory(category);

        JsonObject order =
            razorpayService.createOrder(
                category,
                cognitoSub
            );

        return new CheckoutResponse(
            razorpayService.getKeyId(),
            getString(order, "id"),
            getLong(order, "amount"),
            getString(order, "currency"),
            category
        );
    }

    public void confirmPayment(
        String cognitoSub,
        String orderId,
        String paymentId,
        String signature
    ) {
        if (
            !razorpayService
                .verifyPaymentSignature(
                    orderId,
                    paymentId,
                    signature
                )
        ) {
            throw new IllegalArgumentException(
                "Invalid Razorpay payment signature"
            );
        }

        JsonObject order =
            razorpayService.fetchOrder(
                orderId
            );

        String owner =
            note(order, "cognitoSub");

        if (
            owner == null ||
            !owner.equals(cognitoSub)
        ) {
            throw new IllegalArgumentException(
                "Payment does not belong to this account"
            );
        }

        String category =
            note(order, "category");

        validateCategory(category);

        JsonObject payment =
            razorpayService.fetchPayment(
                paymentId
            );

        if (
            !orderId.equals(
                getString(payment, "order_id")
            )
        ) {
            throw new IllegalArgumentException(
                "Payment does not match this order"
            );
        }

        String status =
            getString(payment, "status");

        if ("authorized".equals(status)) {
            try {
                JsonObject captured = razorpayService.capturePayment(
                    paymentId,
                    getLong(payment, "amount"),
                    getString(payment, "currency")
                );
                if (captured != null && "captured".equals(getString(captured, "status"))) {
                    payment = captured;
                    status = "captured";
                } else {
                    throw new IllegalArgumentException(
                        "Payment capture is pending. Your membership will activate after capture."
                    );
                }
            } catch (IllegalArgumentException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalArgumentException(
                    "Payment capture is pending. Your membership will activate after capture."
                );
            }
        }

        if (!"captured".equals(status)) {
            throw new IllegalArgumentException(
                "Payment is not complete"
            );
        }

        savePaymentTransaction(
            payment,
            cognitoSub,
            category
        );
    }

    public void processWebhook(
        String payload,
        String signature
    ) {
        if (
            !razorpayService
                .verifyWebhookSignature(
                    payload,
                    signature
                )
        ) {
            throw new IllegalArgumentException(
                "Invalid Razorpay webhook signature"
            );
        }

        JsonObject root =
            JsonParser
                .parseString(payload)
                .getAsJsonObject();

        String event =
            getString(
                root,
                "event"
            );

        if (event == null) {
            throw new IllegalArgumentException(
                "Razorpay webhook event is missing"
            );
        }

        switch (event) {

            case "payment.captured",
                 "order.paid" ->
                handleOrderPaid(root);

            default -> {
                // Ignore events that are not relevant
                // to membership state.
            }
        }
    }

    private void handleOrderPaid(
        JsonObject root
    ) {
        JsonObject payment =
            findPaymentEntity(root);

        if (payment == null) {
            return;
        }

        String orderId =
            getString(payment, "order_id");

        String cognitoSub =
            note(payment, "cognitoSub");

        String category =
            note(payment, "category");

        if (
            (cognitoSub == null ||
             category == null) &&
            orderId != null
        ) {
            JsonObject order =
                razorpayService.fetchOrder(
                    orderId
                );

            cognitoSub =
                note(order, "cognitoSub");

            category =
                note(order, "category");
        }

        if (
            cognitoSub == null ||
            category == null
        ) {
            return;
        }

        validateCategory(category);

        savePaymentTransaction(
            payment,
            cognitoSub,
            category
        );
    }

    private Membership activeMembership(String cognitoSub, String category) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate startDate = today;
        LocalDate endDate = today.plusMonths(1);

        if (membershipRepository != null) {
            try {
                Membership existing = membershipRepository.findMembership(cognitoSub, category);
                if (existing != null && ACTIVE.equals(existing.status()) && existing.endDate() != null) {
                    LocalDate existingEnd = LocalDate.parse(existing.endDate());
                    if (existingEnd.isAfter(today)) {
                        startDate = existing.startDate() != null ? LocalDate.parse(existing.startDate()) : today;
                        endDate = existingEnd.plusMonths(1);
                    }
                }
            } catch (Exception ignored) {
                // Keep default 1 month from today
            }
        }

        return new Membership(
            category,
            ACTIVE,
            startDate.toString(),
            endDate.toString()
        );
    }

    private void savePaymentTransaction(
        JsonObject payment,
        String cognitoSub,
        String category
    ) {
        String paymentId =
            getString(payment, "id");

        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("Razorpay payment ID is missing");
        }

        String method =
            getString(payment, "method");

        if (method == null) {
            method = "UNKNOWN";
        }

        long timestamp =
            getLong(payment, "created_at");

        Instant createdAt =
            timestamp > 0
                ? Instant.ofEpochSecond(
                    timestamp
                )
                : Instant.now();

        Transaction transaction =
            new Transaction(
                paymentId,
                category,
                getLong(payment, "amount"),
                getString(payment, "currency"),
                method,
                "SUCCESS",
                paymentId,
                createdAt.toString()
            );

        transactionRepository.savePayment(cognitoSub, activeMembership(cognitoSub, category), transaction);
    }

    private JsonObject findPaymentEntity(
        JsonObject root
    ) {
        JsonObject payload =
            root.getAsJsonObject(
                "payload"
            );

        if (payload == null) {
            return null;
        }

        JsonObject payment =
            payload.getAsJsonObject(
                "payment"
            );

        if (payment == null) {
            return null;
        }

        return payment.getAsJsonObject(
            "entity"
        );
    }

    private String note(
        JsonObject object,
        String name
    ) {
        if (
            object == null ||
            !object.has("notes") ||
            !object.get("notes").isJsonObject()
        ) {
            return null;
        }

        JsonObject notes =
            object.getAsJsonObject(
                "notes"
            );

        return getString(
            notes,
            name
        );
    }

    private String getString(
        JsonObject object,
        String name
    ) {
        if (
            object == null ||
            !object.has(name)
        ) {
            return null;
        }

        JsonElement value =
            object.get(name);

        if (
            value == null ||
            value.isJsonNull()
        ) {
            return null;
        }

        return value.getAsString();
    }

    private long getLong(
        JsonObject object,
        String name
    ) {
        if (
            object == null ||
            !object.has(name)
        ) {
            return 0L;
        }

        JsonElement value =
            object.get(name);

        if (
            value == null ||
            value.isJsonNull()
        ) {
            return 0L;
        }

        try {
            return value.getAsLong();
        } catch (Exception exception) {
            return 0L;
        }
    }

    private void validateCategory(
        String category
    ) {
        if (
            !"NIFTY50".equals(category) &&
            !"NASDAQ100".equals(category)
        ) {
            throw new IllegalArgumentException(
                "Unsupported category"
            );
        }
    }
}
