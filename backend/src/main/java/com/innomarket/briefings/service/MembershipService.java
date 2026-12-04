package com.innomarket.briefings.service;

import com.innomarket.briefings.model.Membership;
import com.innomarket.briefings.repository.MembershipRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

@Service
public class MembershipService {

    private static final String NIFTY50 = "NIFTY50";
    private static final String NASDAQ100 = "NASDAQ100";
    private static final String ACTIVE = "ACTIVE";

    private static final Pattern DATE_PATTERN = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    private final MembershipRepository membershipRepository;

    public MembershipService(
            MembershipRepository membershipRepository
    ) {
        this.membershipRepository = membershipRepository;
    }

    public Membership getMembership(
            String cognitoSub,
            String category
    ) {
        validateCategory(category);

        return membershipRepository.findMembership(
                cognitoSub,
                category
        );
    }

    public boolean hasActiveMembership(
            String cognitoSub,
            String category
    ) {
        Membership membership =
                membershipRepository.findMembership(
                        cognitoSub,
                        category
                );

        if (membership == null) {
            return false;
        }

        if (!ACTIVE.equals(membership.status())) {
            return false;
        }

        LocalDate startDate = parseMembershipDate(membership.startDate());
        LocalDate endDate = parseMembershipDate(membership.endDate());
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        return startDate != null && endDate != null
                && !today.isBefore(startDate) && !today.isAfter(endDate);
    }

    private LocalDate parseMembershipDate(String value) {
        if (value == null || !DATE_PATTERN.matcher(value).matches()) {
            return null;
        }

        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private void validateCategory(
            String category
    ) {
        if (!NIFTY50.equals(category)
                && !NASDAQ100.equals(category)) {
            throw new IllegalArgumentException(
                    "Unsupported category"
            );
        }
    }
}