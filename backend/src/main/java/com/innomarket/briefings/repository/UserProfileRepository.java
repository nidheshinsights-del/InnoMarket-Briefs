package com.innomarket.briefings.repository;

import com.innomarket.briefings.model.UserProfile;

import org.springframework.stereotype.Repository;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@Repository
public class UserProfileRepository {

    private static final String TABLE_NAME = "MarketBriefings";

    private static final String PROFILE_NOT_FOUND = "Profile not found";

    private final DynamoDbClient dynamoDbClient;

    public UserProfileRepository(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    public UserProfile findProfile(String cognitoSub) {

        Map<String, AttributeValue> key = Map.of(
                "PK",
                AttributeValue.builder()
                        .s("USER#" + cognitoSub)
                        .build(),
                "SK",
                AttributeValue.builder()
                        .s("PROFILE")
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

        return toUserProfile(response.item());
    }

    public UserProfile createProfile(
            String cognitoSub,
            String email
    ) {

        String now = java.time.Instant.now().toString();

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
                        .s("PROFILE")
                        .build()
        );

        item.put(
                "cognitoSub",
                AttributeValue.builder()
                        .s(cognitoSub)
                        .build()
        );

        if (email != null && !email.isBlank()) {
            item.put(
                    "email",
                    AttributeValue.builder()
                            .s(email)
                            .build()
            );
        }

        item.put(
                "createdAt",
                AttributeValue.builder()
                        .s(now)
                        .build()
        );

        item.put(
                "updatedAt",
                AttributeValue.builder()
                        .s(now)
                        .build()
        );

        dynamoDbClient.putItem(
                PutItemRequest.builder()
                        .tableName(TABLE_NAME)
                        .item(item)
                        .build()
        );

        return findProfile(cognitoSub);
    }

    public UserProfile updateEmail(
            String cognitoSub,
            String email
    ) {

        String now = java.time.Instant.now().toString();

        Map<String, AttributeValue> key = Map.of(
                "PK",
                AttributeValue.builder()
                        .s("USER#" + cognitoSub)
                        .build(),
                "SK",
                AttributeValue.builder()
                        .s("PROFILE")
                        .build()
        );

        Map<String, String> expressionAttributeNames = Map.of(
                "#email", "email",
                "#updatedAt", "updatedAt"
        );

        Map<String, AttributeValue> expressionAttributeValues = Map.of(
                ":email",
                AttributeValue.builder()
                        .s(email)
                        .build(),
                ":updatedAt",
                AttributeValue.builder()
                        .s(now)
                        .build()
        );

        try {
            dynamoDbClient.updateItem(
                    UpdateItemRequest.builder()
                            .tableName(TABLE_NAME)
                            .key(key)
                            .conditionExpression("attribute_exists(PK)")
                            .updateExpression(
                                    "SET #email = :email, #updatedAt = :updatedAt"
                            )
                            .expressionAttributeNames(
                                    expressionAttributeNames
                            )
                            .expressionAttributeValues(
                                    expressionAttributeValues
                            )
                            .build()
            );
        } catch (ConditionalCheckFailedException exception) {
            throw new NoSuchElementException(
                    PROFILE_NOT_FOUND,
                    exception
            );
        }

        return findProfile(cognitoSub);
    }

    public UserProfile updateProfile(
            String cognitoSub,
            String firstName,
            String lastName,
            String displayName
    ) {

        String now = java.time.Instant.now().toString();

        Map<String, String> expressionAttributeNames = new HashMap<>();
        Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();

        StringBuilder setExpression = new StringBuilder("SET #updatedAt = :updatedAt");
        expressionAttributeNames.put("#updatedAt", "updatedAt");
        expressionAttributeValues.put(
                ":updatedAt",
                AttributeValue.builder()
                        .s(now)
                        .build()
        );

        if (firstName != null) {
            setExpression.append(", #firstName = :firstName");
            expressionAttributeNames.put("#firstName", "firstName");
            expressionAttributeValues.put(
                    ":firstName",
                    AttributeValue.builder()
                            .s(firstName)
                            .build()
            );
        }

        if (lastName != null) {
            setExpression.append(", #lastName = :lastName");
            expressionAttributeNames.put("#lastName", "lastName");
            expressionAttributeValues.put(
                    ":lastName",
                    AttributeValue.builder()
                            .s(lastName)
                            .build()
            );
        }

        if (displayName != null) {
            setExpression.append(", #displayName = :displayName");
            expressionAttributeNames.put("#displayName", "displayName");
            expressionAttributeValues.put(
                    ":displayName",
                    AttributeValue.builder()
                            .s(displayName)
                            .build()
            );
        }

        Map<String, AttributeValue> key = Map.of(
                "PK",
                AttributeValue.builder()
                        .s("USER#" + cognitoSub)
                        .build(),
                "SK",
                AttributeValue.builder()
                        .s("PROFILE")
                        .build()
        );

        try {
            dynamoDbClient.updateItem(
                    UpdateItemRequest.builder()
                            .tableName(TABLE_NAME)
                            .key(key)
                            .conditionExpression("attribute_exists(PK)")
                            .updateExpression(setExpression.toString())
                            .expressionAttributeNames(
                                    expressionAttributeNames
                            )
                            .expressionAttributeValues(
                                    expressionAttributeValues
                            )
                            .build()
            );
        } catch (ConditionalCheckFailedException exception) {
            throw new NoSuchElementException(
                    PROFILE_NOT_FOUND,
                    exception
            );
        }

        return findProfile(cognitoSub);
    }

    public UserProfile updateProfilePicture(
            String cognitoSub,
            String pictureUrl,
            String pictureKey
    ) {

        String now = java.time.Instant.now().toString();

        Map<String, AttributeValue> key = Map.of(
                "PK",
                AttributeValue.builder()
                        .s("USER#" + cognitoSub)
                        .build(),
                "SK",
                AttributeValue.builder()
                        .s("PROFILE")
                        .build()
        );

        Map<String, String> names = new HashMap<>();
        Map<String, AttributeValue> values = new HashMap<>();

        names.put("#updatedAt", "updatedAt");
        values.put(
                ":updatedAt",
                AttributeValue.builder()
                        .s(now)
                        .build()
        );

        String updateExpression;
        if (pictureUrl == null || pictureUrl.isBlank()) {
            names.put("#picUrl", "profilePictureUrl");
            names.put("#picKey", "profilePictureKey");
            updateExpression = "SET #updatedAt = :updatedAt REMOVE #picUrl, #picKey";
        } else {
            names.put("#picUrl", "profilePictureUrl");
            names.put("#picKey", "profilePictureKey");
            values.put(
                    ":picUrl",
                    AttributeValue.builder()
                            .s(pictureUrl)
                            .build()
            );
            values.put(
                    ":picKey",
                    AttributeValue.builder()
                            .s(pictureKey != null ? pictureKey : "")
                            .build()
            );
            updateExpression = "SET #picUrl = :picUrl, #picKey = :picKey, #updatedAt = :updatedAt";
        }

        try {
            dynamoDbClient.updateItem(
                    UpdateItemRequest.builder()
                            .tableName(TABLE_NAME)
                            .key(key)
                            .conditionExpression("attribute_exists(PK)")
                            .updateExpression(updateExpression)
                            .expressionAttributeNames(names)
                            .expressionAttributeValues(values)
                            .build()
            );
        } catch (ConditionalCheckFailedException exception) {
            throw new NoSuchElementException(
                    PROFILE_NOT_FOUND,
                    exception
            );
        }

        return findProfile(cognitoSub);
    }

    private UserProfile toUserProfile(
            Map<String, AttributeValue> item
    ) {

        return new UserProfile(
                getString(item, "cognitoSub"),
                getString(item, "email"),
                getString(item, "firstName"),
                getString(item, "lastName"),
                getString(item, "displayName"),
                getString(item, "profilePictureUrl"),
                getString(item, "profilePictureKey"),
                getString(item, "createdAt"),
                getString(item, "updatedAt")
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
