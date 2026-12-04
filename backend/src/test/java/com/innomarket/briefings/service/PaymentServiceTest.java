package com.innomarket.briefings.service;

import com.google.gson.JsonObject;
import com.innomarket.briefings.model.Membership;
import com.innomarket.briefings.model.Transaction;
import com.innomarket.briefings.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PaymentServiceTest {

    private static final String CUSTOMER = "customer";
    private static final String CATEGORY = "NASDAQ100";
    private static final String ORDER_ID = "order_test";
    private static final String PAYMENT_ID = "pay_test";
    private static final String SIGNATURE = "signature";

    private final RazorpayService razorpayService = mock(RazorpayService.class);
    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final PaymentService paymentService =
            new PaymentService(razorpayService, transactionRepository);

    @BeforeEach
    void configureValidOrder() {
        JsonObject notes = new JsonObject();
        notes.addProperty("cognitoSub", CUSTOMER);
        notes.addProperty("category", CATEGORY);
        JsonObject order = new JsonObject();
        order.add("notes", notes);

        when(razorpayService.verifyPaymentSignature(ORDER_ID, PAYMENT_ID, SIGNATURE)).thenReturn(true);
        when(razorpayService.fetchOrder(ORDER_ID)).thenReturn(order);
    }

    @Test
    void authorizedPaymentLeavesMembershipAndTransactionUntouched() {
        configurePayment("authorized");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.confirmPayment(CUSTOMER, ORDER_ID, PAYMENT_ID, SIGNATURE)
        );

        assertEquals("Payment capture is pending. Your membership will activate after capture.",
                exception.getMessage());
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void capturedPaymentActivatesMembershipAndRecordsTransaction() {
        configurePayment("captured");

        paymentService.confirmPayment(CUSTOMER, ORDER_ID, PAYMENT_ID, SIGNATURE);

        var membership = ArgumentCaptor.forClass(Membership.class);
        var transaction = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).savePayment(eq(CUSTOMER), membership.capture(), transaction.capture());
        assertEquals(CATEGORY, membership.getValue().category());
        assertEquals("ACTIVE", membership.getValue().status());
        assertEquals("SUCCESS", transaction.getValue().status());
    }

    @Test
    void signedCapturedWebhookUsesAtomicPaymentWrite() {
        String payload = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_test",
                        "order_id": "order_test",
                        "amount": 100,
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;
        when(razorpayService.verifyWebhookSignature(payload, SIGNATURE)).thenReturn(true);

        paymentService.processWebhook(payload, SIGNATURE);

        var membership = ArgumentCaptor.forClass(Membership.class);
        var transaction = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).savePayment(eq(CUSTOMER), membership.capture(), transaction.capture());
        assertEquals(CATEGORY, membership.getValue().category());
        assertEquals(PAYMENT_ID, transaction.getValue().transactionId());
    }

    private void configurePayment(String status) {
        JsonObject payment = new JsonObject();
        payment.addProperty("id", PAYMENT_ID);
        payment.addProperty("order_id", ORDER_ID);
        payment.addProperty("status", status);
        payment.addProperty("amount", 100);
        payment.addProperty("currency", "INR");
        when(razorpayService.fetchPayment(PAYMENT_ID)).thenReturn(payment);
    }
}
