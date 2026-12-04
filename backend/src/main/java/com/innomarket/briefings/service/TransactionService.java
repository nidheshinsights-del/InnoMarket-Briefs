package com.innomarket.briefings.service;

import com.innomarket.briefings.model.Transaction;
import com.innomarket.briefings.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(
        TransactionRepository transactionRepository
    ) {
        this.transactionRepository =
            transactionRepository;
    }

    public List<Transaction> getTransactions(
        String cognitoSub
    ) {
        return transactionRepository
            .findTransactions(cognitoSub);
    }
}