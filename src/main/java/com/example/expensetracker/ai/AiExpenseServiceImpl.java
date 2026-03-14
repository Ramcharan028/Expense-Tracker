package com.example.expensetracker.ai;

import com.example.expensetracker.dto.AiInsightsResponse;
import com.example.expensetracker.dto.AiPredictionResponse;
import com.example.expensetracker.dto.CategorizeExpenseResponse;
import com.example.expensetracker.model.Category;
import com.example.expensetracker.model.Transaction;
import com.example.expensetracker.model.TransactionType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AiExpenseServiceImpl implements AiExpenseService {

    private static final Locale LOCALE = Locale.ENGLISH;

    private static final Map<Category, List<String>> CATEGORY_KEYWORDS = Map.of(
            Category.FOOD, List.of("food", "grocery", "groceries", "restaurant", "dinner", "lunch", "breakfast", "swiggy", "zomato", "cafe"),
            Category.TRAVEL, List.of("travel", "trip", "flight", "uber", "ola", "taxi", "fuel", "petrol", "diesel", "train", "bus", "hotel"),
            Category.SHOPPING, List.of("shopping", "amazon", "flipkart", "mall", "clothes", "fashion", "shoes", "electronics"),
            Category.BILLS, List.of("bill", "electricity", "water", "rent", "internet", "wifi", "recharge", "emi", "insurance", "gas")
    );

    @Override
    public CategorizeExpenseResponse categorizeExpense(String title, String description) {
        String combinedText = (title + " " + (description == null ? "" : description)).toLowerCase(LOCALE);

        for (Map.Entry<Category, List<String>> entry : CATEGORY_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (combinedText.contains(keyword)) {
                    return new CategorizeExpenseResponse(entry.getKey(),
                            "Matched keyword '" + keyword + "' from the title or description.");
                }
            }
        }

        return new CategorizeExpenseResponse(Category.OTHERS,
                "No strong keyword match was found, so the expense was placed in Others.");
    }

    @Override
    public AiPredictionResponse predictMonthlyExpense(List<Transaction> transactions) {
        Map<YearMonth, BigDecimal> monthlyTotals = buildMonthlyExpenseTotals(transactions);
        List<Map.Entry<YearMonth, BigDecimal>> orderedMonths = monthlyTotals.entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .toList();

        if (orderedMonths.isEmpty()) {
            return new AiPredictionResponse(BigDecimal.ZERO, "Linear regression on monthly expense totals", YearMonth.now(), 0);
        }

        if (orderedMonths.size() == 1) {
            return new AiPredictionResponse(orderedMonths.get(0).getValue(), "Single-month fallback", orderedMonths.get(0).getKey(), 1);
        }

        int n = orderedMonths.size();
        double sumX = 0;
        double sumY = 0;
        double sumXY = 0;
        double sumX2 = 0;

        for (int i = 0; i < n; i++) {
            double x = i + 1;
            double y = orderedMonths.get(i).getValue().doubleValue();
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumX2 += x * x;
        }

        double denominator = (n * sumX2) - (sumX * sumX);
        double slope = denominator == 0 ? 0 : ((n * sumXY) - (sumX * sumY)) / denominator;
        double intercept = (sumY - (slope * sumX)) / n;
        double predictedValue = intercept + (slope * (n + 1));
        BigDecimal predictedAmount = BigDecimal.valueOf(Math.max(predictedValue, 0))
                .setScale(2, RoundingMode.HALF_UP);

        return new AiPredictionResponse(
                predictedAmount,
                "Linear regression on monthly expense totals",
                orderedMonths.get(orderedMonths.size() - 1).getKey(),
                n
        );
    }

    @Override
    public AiInsightsResponse generateInsights(List<Transaction> transactions) {
        List<String> insights = new ArrayList<>();
        List<String> unusualAlerts = detectUnusualSpending(transactions);

        Map<YearMonth, BigDecimal> monthlyTotals = buildMonthlyExpenseTotals(transactions);
        List<YearMonth> orderedMonths = monthlyTotals.keySet().stream().sorted().toList();

        if (!orderedMonths.isEmpty()) {
            YearMonth currentMonth = orderedMonths.get(orderedMonths.size() - 1);
            BigDecimal currentTotal = monthlyTotals.getOrDefault(currentMonth, BigDecimal.ZERO);
            insights.add("This month's total expense is Rs " + currentTotal.setScale(2, RoundingMode.HALF_UP) + ".");

            if (orderedMonths.size() > 1) {
                YearMonth previousMonth = orderedMonths.get(orderedMonths.size() - 2);
                addMonthOverMonthInsights(transactions, currentMonth, previousMonth, insights);
            }
        } else {
            insights.add("Add a few expenses to unlock AI insights and monthly predictions.");
        }

        AiPredictionResponse predictionResponse = predictMonthlyExpense(transactions);
        insights.add("Predicted expense for the next month is Rs " + predictionResponse.getPredictedMonthlyExpense() + ".");

        if (unusualAlerts.isEmpty()) {
            insights.add("No unusual spending spikes were detected in the latest expense history.");
        }

        return new AiInsightsResponse(insights, unusualAlerts);
    }

    private void addMonthOverMonthInsights(List<Transaction> transactions, YearMonth currentMonth,
                                           YearMonth previousMonth, List<String> insights) {
        Map<Category, BigDecimal> currentCategoryTotals = getCategoryTotalsForMonth(transactions, currentMonth);
        Map<Category, BigDecimal> previousCategoryTotals = getCategoryTotalsForMonth(transactions, previousMonth);

        for (Category category : List.of(Category.FOOD, Category.TRAVEL, Category.SHOPPING, Category.BILLS, Category.OTHERS)) {
            BigDecimal current = currentCategoryTotals.getOrDefault(category, BigDecimal.ZERO);
            BigDecimal previous = previousCategoryTotals.getOrDefault(category, BigDecimal.ZERO);

            if (current.compareTo(BigDecimal.ZERO) > 0 && previous.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal changePercent = current.subtract(previous)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(previous, 2, RoundingMode.HALF_UP);

                if (changePercent.compareTo(BigDecimal.valueOf(20)) >= 0) {
                    insights.add("You spent " + changePercent.stripTrailingZeros().toPlainString()
                            + "% more on " + formatCategory(category) + " this month.");
                } else if (changePercent.compareTo(BigDecimal.valueOf(-20)) <= 0) {
                    insights.add("Your " + formatCategory(category) + " spending dropped by "
                            + changePercent.abs().stripTrailingZeros().toPlainString() + "% compared to last month.");
                }
            } else if (current.compareTo(BigDecimal.ZERO) > 0 && previous.compareTo(BigDecimal.ZERO) == 0) {
                insights.add("You started spending on " + formatCategory(category) + " this month after no spending last month.");
            }
        }
    }

    private List<String> detectUnusualSpending(List<Transaction> transactions) {
        List<Transaction> expenses = transactions.stream()
                .filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
                .sorted(Comparator.comparing(Transaction::getDate))
                .toList();

        if (expenses.size() < 4) {
            return List.of();
        }

        double average = expenses.stream()
                .map(Transaction::getAmount)
                .mapToDouble(BigDecimal::doubleValue)
                .average()
                .orElse(0);

        double variance = expenses.stream()
                .map(Transaction::getAmount)
                .mapToDouble(BigDecimal::doubleValue)
                .map(amount -> Math.pow(amount - average, 2))
                .average()
                .orElse(0);

        double standardDeviation = Math.sqrt(variance);
        double threshold = average + (2 * standardDeviation);

        return expenses.stream()
                .filter(transaction -> transaction.getAmount().doubleValue() > threshold && transaction.getAmount().doubleValue() > average * 1.5)
                .sorted(Comparator.comparing(Transaction::getDate).reversed())
                .limit(3)
                .map(transaction -> "Unusual spend detected: Rs "
                        + transaction.getAmount().setScale(2, RoundingMode.HALF_UP)
                        + " on " + transaction.getTitle()
                        + " (" + formatDateLabel(transaction.getDate()) + ").")
                .toList();
    }

    private Map<YearMonth, BigDecimal> buildMonthlyExpenseTotals(List<Transaction> transactions) {
        return transactions.stream()
                .filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
                .collect(Collectors.groupingBy(
                        transaction -> YearMonth.from(transaction.getDate()),
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)
                ));
    }

    private Map<Category, BigDecimal> getCategoryTotalsForMonth(List<Transaction> transactions, YearMonth month) {
        Map<Category, BigDecimal> totals = new EnumMap<>(Category.class);

        transactions.stream()
                .filter(transaction -> transaction.getType() == TransactionType.EXPENSE)
                .filter(transaction -> YearMonth.from(transaction.getDate()).equals(month))
                .forEach(transaction -> totals.merge(transaction.getCategory(), transaction.getAmount(), BigDecimal::add));

        return totals;
    }

    private String formatCategory(Category category) {
        String lower = category.name().toLowerCase(LOCALE);
        return lower.substring(0, 1).toUpperCase(LOCALE) + lower.substring(1);
    }

    private String formatDateLabel(LocalDate date) {
        return date.getMonth().getDisplayName(TextStyle.SHORT, LOCALE) + " " + date.getDayOfMonth();
    }
}
