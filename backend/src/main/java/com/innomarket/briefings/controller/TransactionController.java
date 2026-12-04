package com.innomarket.briefings.controller;

import com.innomarket.briefings.model.Transaction;
import com.innomarket.briefings.service.TransactionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService
            transactionService;

    public TransactionController(
            TransactionService transactionService
    ) {
        this.transactionService =
                transactionService;
    }

    @GetMapping
    public ResponseEntity<List<Transaction>>
    getTransactions(
            Authentication authentication
    ) {
        String cognitoSub =
                authentication.getName();

        return ResponseEntity.ok(
                transactionService
                        .getTransactions(
                                cognitoSub
                        )
        );
    }
}