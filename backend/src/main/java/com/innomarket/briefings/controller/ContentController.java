package com.innomarket.briefings.controller;

import com.innomarket.briefings.error.ApiError;
import com.innomarket.briefings.model.ContentItem;
import com.innomarket.briefings.service.ContentService;
import com.innomarket.briefings.service.MembershipService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/content")
public class ContentController {

    private static final Set<String> SUPPORTED_CATEGORIES =
            Set.of(
                    "NIFTY50",
                    "NASDAQ100"
            );

    private final ContentService contentService;
    private final MembershipService membershipService;

    public ContentController(
            ContentService contentService,
            MembershipService membershipService
    ) {
        this.contentService = contentService;
        this.membershipService = membershipService;
    }

    @GetMapping("/{category}/{date}")
    public ResponseEntity<?> getContent(
            @PathVariable String category,
            @PathVariable String date,
            Authentication authentication
    ) {

        if (!SUPPORTED_CATEGORIES.contains(category)) {
            return ResponseEntity
                    .badRequest()
                    .body(
                            new ApiError(
                                    HttpStatus.BAD_REQUEST.value(),
                                    "BAD_REQUEST",
                                    "Unsupported content category"
                            )
                    );
        }

        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            return ResponseEntity
                    .badRequest()
                    .body(
                            new ApiError(
                                    HttpStatus.BAD_REQUEST.value(),
                                    "BAD_REQUEST",
                                    "Invalid date. Expected YYYY-MM-DD"
                            )
                    );
        }

        String cognitoSub =
                authentication.getName();

        boolean hasActiveMembership =
                membershipService.hasActiveMembership(
                        cognitoSub,
                        category
                );

        if (!hasActiveMembership) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(
                            new ApiError(
                                    HttpStatus.FORBIDDEN.value(),
                                    "FORBIDDEN",
                                    "Active membership required"
                            )
                    );
        }

        ContentItem content =
                contentService.getContent(
                        category,
                        date
                );

        if (content == null) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(
                            new ApiError(
                                    HttpStatus.NOT_FOUND.value(),
                                    "NOT_FOUND",
                                    "Content not found"
                            )
                    );
        }

        return ResponseEntity.ok(content);
    }

    @GetMapping("/{category}")
    public ResponseEntity<?> getContentRange(
            @PathVariable String category,
            @RequestParam("from") String from,
            @RequestParam("to") String to,
            Authentication authentication
    ) {
        if (!SUPPORTED_CATEGORIES.contains(category)) {
            return ResponseEntity
                    .badRequest()
                    .body(
                            new ApiError(
                                    HttpStatus.BAD_REQUEST.value(),
                                    "BAD_REQUEST",
                                    "Unsupported content category"
                            )
                    );
        }

        try {
            LocalDate startDate = LocalDate.parse(from);
            LocalDate endDate = LocalDate.parse(to);
            if (endDate.isBefore(startDate)) {
                return ResponseEntity
                        .badRequest()
                        .body(
                                new ApiError(
                                        HttpStatus.BAD_REQUEST.value(),
                                        "BAD_REQUEST",
                                        "Invalid date range: 'to' date must be on or after 'from' date"
                                )
                        );
            }
        } catch (DateTimeParseException e) {
            return ResponseEntity
                    .badRequest()
                    .body(
                            new ApiError(
                                    HttpStatus.BAD_REQUEST.value(),
                                    "BAD_REQUEST",
                                    "Invalid date format. Expected YYYY-MM-DD"
                            )
                    );
        }

        String cognitoSub = authentication.getName();
        boolean hasActiveMembership =
                membershipService.hasActiveMembership(
                        cognitoSub,
                        category
                );

        if (!hasActiveMembership) {
            return ResponseEntity
                    .status(HttpStatus.FORBIDDEN)
                    .body(
                            new ApiError(
                                    HttpStatus.FORBIDDEN.value(),
                                    "FORBIDDEN",
                                    "Active membership required"
                            )
                    );
        }

        List<ContentItem> contents =
                contentService.getContentRange(
                        category,
                        from,
                        to
                );

        return ResponseEntity.ok(contents);
    }
}