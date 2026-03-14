package com.example.expensetracker.service;

import com.example.expensetracker.dto.BalanceSummary;
import com.example.expensetracker.dto.CategoryExpenseSummary;
import com.example.expensetracker.dto.MonthlyExpenseSummary;
import com.example.expensetracker.model.Transaction;

import java.util.List;

public interface TransactionService {

    Transaction createTransaction(Transaction transaction);

    List<Transaction> getAllTransactions();

    Transaction getTransactionById(Long id);

    Transaction updateTransaction(Long id, Transaction updatedTransaction);

    void deleteTransaction(Long id);

    BalanceSummary getBalanceSummary();

    List<CategoryExpenseSummary> getCategoryExpenseSummary();

    List<MonthlyExpenseSummary> getMonthlyExpenseSummary();

    void enrichTransactionWithSuggestedCategory(Transaction transaction);
}
