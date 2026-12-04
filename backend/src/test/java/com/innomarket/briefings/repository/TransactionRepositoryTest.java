package com.innomarket.briefings.repository;

import com.innomarket.briefings.model.Membership;
import com.innomarket.briefings.model.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.paginators.QueryIterable;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionRepositoryTest {

    private static final Membership MEMBERSHIP =
            new Membership("NASDAQ100", "ACTIVE", "2026-11-23", "2026-12-23");
    private static final Transaction PAYMENT = new Transaction(
            "pay_test", "NASDAQ100", 100, "INR", "card", "SUCCESS",
            "pay_test", "2026-11-23T00:00:00Z"
    );

    private final DynamoDbClient client = mock(DynamoDbClient.class);
    private final TransactionRepository repository = new TransactionRepository(client);

    @BeforeEach
    void mockHistoryLookup() {
        when(client.queryPaginator(any(QueryRequest.class)))
                .thenAnswer(call -> new QueryIterable(client, call.getArgument(0)));
        when(client.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().build());
    }

    @Test
    void writesPaymentMarkerHistoryAndMembershipTogether() {
        repository.savePayment("customer", MEMBERSHIP, PAYMENT);

        var request = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
        verify(client).transactWriteItems(request.capture());
        var writes = request.getValue().transactItems();
        assertEquals(3, writes.size());
        assertEquals("PAYMENT#pay_test", writes.get(0).put().item().get("SK").s());
        assertEquals("attribute_not_exists(PK) AND attribute_not_exists(SK)",
                writes.get(0).put().conditionExpression());
        assertEquals("TRANSACTION#2026-11-23T00:00:00Z#pay_test",
                writes.get(1).put().item().get("SK").s());
        assertEquals("MEMBERSHIP#NASDAQ100", writes.get(2).put().item().get("SK").s());
        assertEquals("ACTIVE", writes.get(2).put().item().get("status").s());
    }

    @Test
    void skipsPaymentAlreadyRecordedInLegacyHistory() {
        var cursor = Map.of("PK", AttributeValue.fromS("USER#customer"),
                "SK", AttributeValue.fromS("TRANSACTION#older"));
        when(client.query(any(QueryRequest.class))).thenReturn(
                QueryResponse.builder().lastEvaluatedKey(cursor).build(),
                QueryResponse.builder().items(Map.of("transactionId", AttributeValue.fromS("pay_test"))).build()
        );

        repository.savePayment("customer", MEMBERSHIP, PAYMENT);

        verify(client, never()).transactWriteItems(any(TransactWriteItemsRequest.class));
    }

    @Test
    void treatsDuplicateMarkerAsSuccessfulReplay() {
        when(client.transactWriteItems(any(TransactWriteItemsRequest.class)))
                .thenThrow(canceled("ConditionalCheckFailed", "None", "None"));

        repository.savePayment("customer", MEMBERSHIP, PAYMENT);
    }

    @Test
    void propagatesTransactionConflictsForRetry() {
        when(client.transactWriteItems(any(TransactWriteItemsRequest.class)))
                .thenThrow(canceled("None", "None", "TransactionConflict"));

        assertThrows(TransactionCanceledException.class,
                () -> repository.savePayment("customer", MEMBERSHIP, PAYMENT));
    }

    private TransactionCanceledException canceled(String marker, String history, String membership) {
        return TransactionCanceledException.builder().cancellationReasons(
                CancellationReason.builder().code(marker).build(),
                CancellationReason.builder().code(history).build(),
                CancellationReason.builder().code(membership).build()
        ).build();
    }
}
