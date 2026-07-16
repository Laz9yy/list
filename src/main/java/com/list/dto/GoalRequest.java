package com.list.dto;

public class GoalRequest {
    private String goal;
    private String startDate;
    private String endDate;

    // AI API 配置（全部可选，为空时使用服务端默认值）
    private String provider;
    private String apiKey;
    private String apiUrl;
    private String model;

    public String getGoal() { return goal; }
    public void setGoal(String goal) { this.goal = goal; }
    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getApiUrl() { return apiUrl; }
    public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
}
