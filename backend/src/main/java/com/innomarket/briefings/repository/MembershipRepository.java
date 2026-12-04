package com.innomarket.briefings.repository;

import com.innomarket.briefings.model.Membership;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

import java.util.HashMap;
import java.util.Map;

@Repository
public class MembershipRepository {

    private static final String TABLE_NAME = "MarketBriefings";

    private final DynamoDbClient dynamoDbClient;

    public MembershipRepository(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    public Membership findMembership(
            String cognitoSub,
            String category
    ) {
        Map<String, AttributeValue> key = Map.of(
                "PK",
                AttributeValue.builder()
                        .s("USER#" + cognitoSub)
                        .build(),
                "SK",
                AttributeValue.builder()
                        .s("MEMBERSHIP#" + category)
                        .build()
        );

        var response = dynamoDbClient.getItem(
                GetItemRequest.builder()
                        .tableName(TABLE_NAME)
                        .key(key)
                        .consistentRead(true)
                        .build()
        );

        if (!response.hasItem()) {
            return null;
        }

        return toMembership(response.item());
    }

    public Membership saveMembership(
            String cognitoSub,
            Membership membership
    ) {
        dynamoDbClient.putItem(
                PutItemRequest.builder()
                        .tableName(TABLE_NAME)
                        .item(membershipItem(cognitoSub, membership))
                        .build()
        );

        return findMembership(
                cognitoSub,
                membership.category()
        );
    }

    static Map<String, AttributeValue> membershipItem(String cognitoSub, Membership membership) {
        Map<String, AttributeValue> item = new HashMap<>();

        item.put(
                "PK",
                AttributeValue.builder()
                        .s("USER#" + cognitoSub)
                        .build()
        );

        item.put(
                "SK",
                AttributeValue.builder()
                        .s("MEMBERSHIP#" + membership.category())
                        .build()
        );

        item.put(
                "category",
                AttributeValue.builder()
                        .s(membership.category())
                        .build()
        );

        item.put(
                "status",
                AttributeValue.builder()
                        .s(membership.status())
                        .build()
        );

        if (membership.startDate() != null) {
            item.put(
                    "startDate",
                    AttributeValue.builder()
                            .s(membership.startDate())
                            .build()
            );
        }

        if (membership.endDate() != null) {
            item.put(
                    "endDate",
                    AttributeValue.builder()
                            .s(membership.endDate())
                            .build()
            );
        }

        return item;
    }

    private Membership toMembership(
            Map<String, AttributeValue> item
    ) {
        return new Membership(
                getString(item, "category"),
                getString(item, "status"),
                getString(item, "startDate"),
                getString(item, "endDate")
        );
    }

    private String getString(
            Map<String, AttributeValue> item,
            String attributeName
    ) {
        AttributeValue value = item.get(attributeName);

        if (value == null || value.s() == null) {
            return null;
        }

        return value.s();
    }
}