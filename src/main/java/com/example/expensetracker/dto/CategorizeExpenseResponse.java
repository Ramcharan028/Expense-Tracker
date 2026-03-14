package com.example.expensetracker.dto;

import com.example.expensetracker.model.Category;

public class CategorizeExpenseResponse {

    private Category category;
    private String reason;

    public CategorizeExpenseResponse(Category category, String reason) {
        this.category = category;
        this.reason = reason;
    }

    public Category getCategory() {
        return category;
    }

    public String getReason() {
        return reason;
    }
}
