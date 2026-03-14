package com.example.expensetracker.dto;

import java.util.List;

public class AiInsightsResponse {

    private List<String> insights;
    private List<String> unusualSpendingAlerts;

    public AiInsightsResponse(List<String> insights, List<String> unusualSpendingAlerts) {
        this.insights = insights;
        this.unusualSpendingAlerts = unusualSpendingAlerts;
    }

    public List<String> getInsights() {
        return insights;
    }

    public List<String> getUnusualSpendingAlerts() {
        return unusualSpendingAlerts;
    }
}
