package com.innomarket.briefings.repository;

import com.innomarket.briefings.model.ContentItem;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class ContentRepository {

    private static final String TABLE_NAME = "MarketBriefings";

    private final DynamoDbClient dynamoDbClient;

    public ContentRepository(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    public ContentItem findContent(
            String category,
            String date
    ) {

        Map<String, AttributeValue> key = Map.of(
                "PK",
                AttributeValue.builder()
                        .s("CONTENT#" + category)
                        .build(),

                "SK",
                AttributeValue.builder()
                        .s(date)
                        .build()
        );

        var response = dynamoDbClient.getItem(
                GetItemRequest.builder()
                        .tableName(TABLE_NAME)
                        .key(key)
                        .build()
        );

        if (!response.hasItem()) {
            return null;
        }

        return toContentItem(response.item());
    }

    public List<ContentItem> findContentRange(
            String category,
            String fromDate,
            String toDate
    ) {
        QueryRequest queryRequest = QueryRequest.builder()
                .tableName(TABLE_NAME)
                .keyConditionExpression("PK = :pk AND SK BETWEEN :from AND :to")
                .expressionAttributeValues(Map.of(
                        ":pk", AttributeValue.builder().s("CONTENT#" + category).build(),
                        ":from", AttributeValue.builder().s(fromDate).build(),
                        ":to", AttributeValue.builder().s(toDate).build()
                ))
                .scanIndexForward(false)
                .build();

        var response = dynamoDbClient.query(queryRequest);
        if (!response.hasItems()) {
            return List.of();
        }

        List<ContentItem> items = new ArrayList<>();
        for (Map<String, AttributeValue> item : response.items()) {
            ContentItem contentItem = toContentItem(item);
            if (contentItem != null) {
                items.add(contentItem);
            }
        }
        return items;
    }

    private ContentItem toContentItem(Map<String, AttributeValue> item) {
        String type = getString(item, "type");
        String storedCategory = getString(item, "category");
        String storedDate = getString(item, "date");

        ContentItem.Research research = null;

        if (item.containsKey("research")) {
            Map<String, AttributeValue> researchMap =
                    item.get("research").m();

            research = new ContentItem.Research(
                    getString(researchMap, "r2Key")
            );
        }

        List<ContentItem.ImageItem> images = new ArrayList<>();

        if (item.containsKey("images")) {
            for (AttributeValue imageValue : item.get("images").l()) {

                Map<String, AttributeValue> imageMap =
                        imageValue.m();

                AttributeValue orderValue = imageMap.get("order");

                images.add(
                        new ContentItem.ImageItem(
                                orderValue != null && orderValue.n() != null
                                        ? Integer.parseInt(orderValue.n())
                                        : 0,
                                getString(imageMap, "r2Key")
                        )
                );
            }
        }

        return new ContentItem(
                type,
                storedCategory,
                storedDate,
                research,
                images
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