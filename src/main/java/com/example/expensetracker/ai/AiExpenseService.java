package com.example.expensetracker.ai;

import com.example.expensetracker.dto.AiInsightsResponse;
import com.example.expensetracker.dto.AiPredictionResponse;
import com.example.expensetracker.dto.CategorizeExpenseResponse;
import com.example.expensetracker.model.Transaction;

import java.util.List;

public interface AiExpenseService {

    CategorizeExpenseResponse categorizeExpense(String title, String description);

    AiPredictionResponse predictMonthlyExpense(List<Transaction> transactions);

    AiInsightsResponse generateInsights(List<Transaction> transactions);
}
