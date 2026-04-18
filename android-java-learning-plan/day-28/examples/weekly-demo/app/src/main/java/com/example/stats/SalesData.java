package com.example.stats;

public class SalesData {
    private final String day;
    private final int amount;
    private final String date;

    public SalesData(String day, String date, int amount) {
        this.day = day;
        this.date = date;
        this.amount = amount;
    }

    public String getDay() {
        return day;
    }

    public int getAmount() {
        return amount;
    }

    public String getDate() {
        return date;
    }
}
