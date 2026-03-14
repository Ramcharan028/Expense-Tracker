package com.example.expensetracker.controller;

import com.example.expensetracker.dto.BalanceSummary;
import com.example.expensetracker.dto.CategoryExpenseSummary;
import com.example.expensetracker.dto.MonthlyExpenseSummary;
import com.example.expensetracker.model.Transaction;
import com.example.expensetracker.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Transaction createTransaction(@Valid @RequestBody Transaction transaction) {
        return transactionService.createTransaction(transaction);
    }

    @GetMapping
    public List<Transaction> getAllTransactions() {
        return transactionService.getAllTransactions();
    }

    @GetMapping("/{id}")
    public Transaction getTransactionById(@PathVariable Long id) {
        try {
            return transactionService.getTransactionById(id);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @PutMapping("/{id}")
    public Transaction updateTransaction(@PathVariable Long id, @Valid @RequestBody Transaction transaction) {
        try {
            return transactionService.updateTransaction(id, transaction);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTransaction(@PathVariable Long id) {
        try {
            transactionService.deleteTransaction(id);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @GetMapping("/summary/balance")
    public BalanceSummary getBalanceSummary() {
        return transactionService.getBalanceSummary();
    }

    @GetMapping("/summary/category-expenses")
    public List<CategoryExpenseSummary> getCategoryExpenseSummary() {
        return transactionService.getCategoryExpenseSummary();
    }

    @GetMapping("/summary/monthly-expenses")
    public List<MonthlyExpenseSummary> getMonthlyExpenseSummary() {
        return transactionService.getMonthlyExpenseSummary();
    }
}
