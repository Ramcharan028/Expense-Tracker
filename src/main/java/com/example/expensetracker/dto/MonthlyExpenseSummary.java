package com.example.expensetracker.dto;

import java.math.BigDecimal;
import java.time.YearMonth;

public class MonthlyExpenseSummary {

    private YearMonth month;
    private BigDecimal totalExpense;

    public MonthlyExpenseSummary(YearMonth month, BigDecimal totalExpense) {
        this.month = month;
        this.totalExpense = totalExpense;
    }

    public YearMonth getMonth() {
        return month;
    }

    public BigDecimal getTotalExpense() {
        return totalExpense;
    }
}
