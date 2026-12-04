package com.innomarket.briefings.controller;

import com.innomarket.briefings.error.ApiError;
import com.innomarket.briefings.model.Membership;
import com.innomarket.briefings.service.MembershipService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/memberships")
public class MembershipController {

    private final MembershipService membershipService;

    public MembershipController(
            MembershipService membershipService
    ) {
        this.membershipService = membershipService;
    }

    @GetMapping("/{category}")
    public ResponseEntity<?> getMembership(
            Authentication authentication,
            @PathVariable String category
    ) {
        String cognitoSub = authentication.getName();

        Membership membership =
                membershipService.getMembership(
                        cognitoSub,
                        category
                );

        if (membership == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError(404, "NOT_FOUND", "Membership not found"));
        }

        return ResponseEntity.ok(membership);
    }
}