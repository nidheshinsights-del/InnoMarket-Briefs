package com.innomarket.briefings.model;

public record Membership(
        String category,
        String status,
        String startDate,
        String endDate
) {}