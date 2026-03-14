package com.example.expensetracker.dto;

import com.example.expensetracker.model.Category;

import java.math.BigDecimal;

public class CategoryExpenseSummary {

    private Category category;
    private BigDecimal amount;

    public CategoryExpenseSummary(Category category, BigDecimal amount) {
        this.category = category;
        this.amount = amount;
    }

    public Category getCategory() {
        return category;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
