package com.example.expensetracker.dto;

import jakarta.validation.constraints.NotBlank;

public class CategorizeExpenseRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
