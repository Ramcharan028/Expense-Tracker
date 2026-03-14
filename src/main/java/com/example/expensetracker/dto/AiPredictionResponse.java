package com.example.expensetracker.dto;

import java.math.BigDecimal;
import java.time.YearMonth;

public class AiPredictionResponse {

    private BigDecimal predictedMonthlyExpense;
    private String model;
    private YearMonth basedOnMonth;
    private int trainingMonths;

    public AiPredictionResponse(BigDecimal predictedMonthlyExpense, String model, YearMonth basedOnMonth, int trainingMonths) {
        this.predictedMonthlyExpense = predictedMonthlyExpense;
        this.model = model;
        this.basedOnMonth = basedOnMonth;
        this.trainingMonths = trainingMonths;
    }

    public BigDecimal getPredictedMonthlyExpense() {
        return predictedMonthlyExpense;
    }

    public String getModel() {
        return model;
    }

    public YearMonth getBasedOnMonth() {
        return basedOnMonth;
    }

    public int getTrainingMonths() {
        return trainingMonths;
    }
}
