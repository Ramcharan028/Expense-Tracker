package com.example.expensetracker.controller;

import com.example.expensetracker.ai.AiExpenseService;
import com.example.expensetracker.dto.AiInsightsResponse;
import com.example.expensetracker.dto.AiPredictionResponse;
import com.example.expensetracker.dto.CategorizeExpenseRequest;
import com.example.expensetracker.dto.CategorizeExpenseResponse;
import com.example.expensetracker.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
public class AiController {

    private final AiExpenseService aiExpenseService;
    private final TransactionService transactionService;

    public AiController(AiExpenseService aiExpenseService, TransactionService transactionService) {
        this.aiExpenseService = aiExpenseService;
        this.transactionService = transactionService;
    }

    @GetMapping("/prediction")
    public AiPredictionResponse getPrediction() {
        return aiExpenseService.predictMonthlyExpense(transactionService.getAllTransactions());
    }

    @GetMapping("/insights")
    public AiInsightsResponse getInsights() {
        return aiExpenseService.generateInsights(transactionService.getAllTransactions());
    }

    @PostMapping("/categorize")
    public CategorizeExpenseResponse categorizeExpense(@Valid @RequestBody CategorizeExpenseRequest request) {
        return aiExpenseService.categorizeExpense(request.getTitle(), request.getDescription());
    }
}
