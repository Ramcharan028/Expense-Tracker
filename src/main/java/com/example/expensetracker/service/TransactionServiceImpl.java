package com.example.expensetracker.service;

import com.example.expensetracker.ai.AiExpenseService;
import com.example.expensetracker.dto.BalanceSummary;
import com.example.expensetracker.dto.CategoryExpenseSummary;
import com.example.expensetracker.dto.MonthlyExpenseSummary;
import com.example.expensetracker.model.Category;
import com.example.expensetracker.model.Transaction;
import com.example.expensetracker.model.TransactionType;
import com.example.expensetracker.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final AiExpenseService aiExpenseService;

    public TransactionServiceImpl(TransactionRepository transactionRepository, AiExpenseService aiExpenseService) {
        this.transactionRepository = transactionRepository;
        this.aiExpenseService = aiExpenseService;
    }

    @Override
    public Transaction createTransaction(Transaction transaction) {
        enrichTransactionWithSuggestedCategory(transaction);
        return transactionRepository.save(transaction);
    }

    @Override
    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Transaction::getDate).reversed()
                        .thenComparing(Transaction::getId, Comparator.reverseOrder()))
                .toList();
    }

    @Override
    public Transaction getTransactionById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found with id: " + id));
    }

    @Override
    public Transaction updateTransaction(Long id, Transaction updatedTransaction) {
        Transaction existingTransaction = getTransactionById(id);
        enrichTransactionWithSuggestedCategory(updatedTransaction);
        existingTransaction.setTitle(updatedTransaction.getTitle());
        existingTransaction.setCategory(updatedTransaction.getCategory());
        existingTransaction.setType(updatedTransaction.getType());
        existingTransaction.setAmount(updatedTransaction.getAmount());
        existingTransaction.setDate(updatedTransaction.getDate());
        existingTransaction.setDescription(updatedTransaction.getDescription());
        return transactionRepository.save(existingTransaction);
    }

    @Override
    public void deleteTransaction(Long id) {
        Transaction transaction = getTransactionById(id);
        transactionRepository.delete(transaction);
    }

    @Override
    public BalanceSummary getBalanceSummary() {
        List<Transaction> transactions = transactionRepository.findAll();

        BigDecimal totalIncome = calculateTotalByType(transactions, TransactionType.INCOME);
        BigDecimal totalExpense = calculateTotalByType(transactions, TransactionType.EXPENSE);
        BigDecimal balance = totalIncome.subtract(totalExpense);

        return new BalanceSummary(totalIncome, totalExpense, balance);
    }

    @Override
    public List<CategoryExpenseSummary> getCategoryExpenseSummary() {
        List<Transaction> transactions = transactionRepository.findAll();

        Map<Category, BigDecimal> categoryTotals = transactions.stream()
                .filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        Transaction::getCategory,
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                Transaction::getAmount,
                                BigDecimal::add
                        )
                ));

        return Arrays.stream(Category.values())
                .map(category -> new CategoryExpenseSummary(
                        category,
                        categoryTotals.getOrDefault(category, BigDecimal.ZERO)
                ))
                .toList();
    }

    @Override
    public List<MonthlyExpenseSummary> getMonthlyExpenseSummary() {
        List<Transaction> transactions = transactionRepository.findAll();

        return transactions.stream()
                .filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        transaction -> YearMonth.from(transaction.getDate()),
                        Collectors.reducing(
                                BigDecimal.ZERO,
                                Transaction::getAmount,
                                BigDecimal::add
                        )
                ))
                .entrySet()
                .stream()
                .sorted(Map.Entry.<YearMonth, BigDecimal>comparingByKey().reversed())
                .map(entry -> new MonthlyExpenseSummary(entry.getKey(), entry.getValue()))
                .toList();
    }

    @Override
    public void enrichTransactionWithSuggestedCategory(Transaction transaction) {
        if (transaction.getType() == TransactionType.INCOME) {
            if (transaction.getCategory() == null) {
                transaction.setCategory(Category.OTHERS);
            }
            return;
        }

        boolean categoryMissing = transaction.getCategory() == null || transaction.getCategory() == Category.OTHERS;
        if (categoryMissing) {
            transaction.setCategory(aiExpenseService
                    .categorizeExpense(transaction.getTitle(), transaction.getDescription())
                    .getCategory());
        }
    }

    private BigDecimal calculateTotalByType(List<Transaction> transactions, TransactionType type) {
        return transactions.stream()
                .filter(transaction -> transaction.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
