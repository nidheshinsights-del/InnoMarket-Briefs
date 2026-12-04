package com.innomarket.briefings.repository;

import com.innomarket.briefings.model.Membership;
import com.innomarket.briefings.model.Transaction;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class TransactionRepository {

    private static final String TABLE_NAME =
        "MarketBriefings";

    private final DynamoDbClient dynamoDbClient;

    public TransactionRepository(
        DynamoDbClient dynamoDbClient
    ) {
        this.dynamoDbClient =
            dynamoDbClient;
    }

    public List<Transaction> findTransactions(
        String cognitoSub
    ) {
        Map<String, AttributeValue> values =
            Map.of(
                ":pk",
                AttributeValue.builder()
                    .s("USER#" + cognitoSub)
                    .build(),

                ":skPrefix",
                AttributeValue.builder()
                    .s("TRANSACTION#")
                    .build()
            );

        QueryRequest request =
            QueryRequest.builder()
                .tableName(TABLE_NAME)
                .keyConditionExpression(
                    "PK = :pk AND " +
                    "begins_with(SK, :skPrefix)"
                )
                .expressionAttributeValues(
                    values
                )
                .scanIndexForward(false)
                .consistentRead(true)
                .build();

        List<Transaction> transactions =
            new ArrayList<>();

        // DynamoDB caps a single Query at 1 MB, so page through every
        // response instead of silently dropping older transactions.
        for (
            Map<String, AttributeValue> item :
            dynamoDbClient
                .queryPaginator(request)
                .items()
        ) {
            transactions.add(
                toTransaction(item)
            );
        }

        return transactions;
    }

    public void savePayment(String cognitoSub, Membership membership, Transaction transaction) {
        // Older payments have history rows but no payment marker.
        if (findByTransactionId(cognitoSub, transaction.transactionId()) != null) {
            return;
        }

        String insertOnly = "attribute_not_exists(PK) AND attribute_not_exists(SK)";
        Map<String, AttributeValue> marker = Map.of(
                "PK", AttributeValue.fromS("USER#" + cognitoSub),
                "SK", AttributeValue.fromS("PAYMENT#" + transaction.transactionId())
        );

        try {
            dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(
                    paymentPut(marker, insertOnly),
                    paymentPut(transactionItem(cognitoSub, transaction), insertOnly),
                    paymentPut(MembershipRepository.membershipItem(cognitoSub, membership), null)
            ).build());
        } catch (TransactionCanceledException exception) {
            var reasons = exception.cancellationReasons();
            // Only the payment marker and history insert carry duplicate conditions.
            boolean duplicate = reasons.size() == 3
                    && ("ConditionalCheckFailed".equals(reasons.get(0).code())
                        || "ConditionalCheckFailed".equals(reasons.get(1).code()))
                    && reasons.stream().allMatch(reason ->
                            "None".equals(reason.code()) || "ConditionalCheckFailed".equals(reason.code()));
            if (!duplicate) {
                throw exception;
            }
        }
    }

    private TransactWriteItem paymentPut(Map<String, AttributeValue> item, String condition) {
        return TransactWriteItem.builder()
                .put(Put.builder().tableName(TABLE_NAME).item(item).conditionExpression(condition).build())
                .build();
    }

    private Map<String, AttributeValue> transactionItem(String cognitoSub, Transaction transaction) {
        String transactionKey =
            transaction.transactionId();

        Map<String, AttributeValue> item =
            new HashMap<>();

        item.put(
            "PK",
            AttributeValue.builder()
                .s("USER#" + cognitoSub)
                .build()
        );

        item.put(
            "SK",
            AttributeValue.builder()
                .s(
                    "TRANSACTION#" +
                    transaction.createdAt() +
                    "#" +
                    transactionKey
                )
                .build()
        );

        item.put(
            "transactionId",
            AttributeValue.builder()
                .s(transaction.transactionId())
                .build()
        );

        item.put(
            "category",
            AttributeValue.builder()
                .s(transaction.category())
                .build()
        );

        item.put(
            "amount",
            AttributeValue.builder()
                .n(
                    Long.toString(
                        transaction.amount()
                    )
                )
                .build()
        );

        item.put(
            "currency",
            AttributeValue.builder()
                .s(transaction.currency())
                .build()
        );

        item.put(
            "paymentMethod",
            AttributeValue.builder()
                .s(transaction.paymentMethod())
                .build()
        );

        item.put(
            "status",
            AttributeValue.builder()
                .s(transaction.status())
                .build()
        );

        if (
            transaction.razorpayPaymentId()
            != null
        ) {
            item.put(
                "razorpayPaymentId",
                AttributeValue.builder()
                    .s(
                        transaction
                            .razorpayPaymentId()
                    )
                    .build()
            );
        }

        item.put(
            "createdAt",
            AttributeValue.builder()
                .s(transaction.createdAt())
                .build()
        );

        return item;
    }

    public Transaction findByTransactionId(String cognitoSub, String transactionId) {
        QueryRequest request = QueryRequest.builder()
                .tableName(TABLE_NAME)
                .keyConditionExpression("PK = :pk AND begins_with(SK, :prefix)")
                .filterExpression("#transactionId = :id")
                .expressionAttributeNames(Map.of("#transactionId", "transactionId"))
                .expressionAttributeValues(Map.of(
                        ":pk", AttributeValue.fromS("USER#" + cognitoSub),
                        ":prefix", AttributeValue.fromS("TRANSACTION#"),
                        ":id", AttributeValue.fromS(transactionId)
                ))
                .consistentRead(true)
                .build();

        for (var item : dynamoDbClient.queryPaginator(request).items()) {
            return toTransaction(item);
        }
        return null;
    }

    private Transaction toTransaction(
        Map<String, AttributeValue> item
    ) {
        return new Transaction(
            getString(
                item,
                "transactionId"
            ),
            getString(
                item,
                "category"
            ),
            getLong(
                item,
                "amount"
            ),
            getString(
                item,
                "currency"
            ),
            getString(
                item,
                "paymentMethod"
            ),
            getString(
                item,
                "status"
            ),
            getString(
                item,
                "razorpayPaymentId"
            ),
            getString(
                item,
                "createdAt"
            )
        );
    }

    private String getString(
        Map<String, AttributeValue> item,
        String attributeName
    ) {
        AttributeValue value =
            item.get(attributeName);

        if (
            value == null ||
            value.s() == null
        ) {
            return null;
        }

        return value.s();
    }

    private long getLong(
        Map<String, AttributeValue> item,
        String attributeName
    ) {
        AttributeValue value =
            item.get(attributeName);

        if (
            value == null ||
            value.n() == null
        ) {
            return 0L;
        }

        return Long.parseLong(
            value.n()
        );
    }
}