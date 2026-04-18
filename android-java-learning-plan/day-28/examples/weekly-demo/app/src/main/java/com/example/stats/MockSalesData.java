package com.example.stats;

import java.util.ArrayList;
import java.util.List;

public class MockSalesData {

    public static List<SalesData> getWeeklySales() {
        List<SalesData> list = new ArrayList<>();
        list.add(new SalesData("周一", "04-10", 1250));
        list.add(new SalesData("周二", "04-11", 2180));
        list.add(new SalesData("周三", "04-12", 890));
        list.add(new SalesData("周四", "04-13", 2560));
        list.add(new SalesData("周五", "04-14", 1890));
        list.add(new SalesData("周六", "04-15", 3120));
        list.add(new SalesData("周日", "04-16", 2750));
        return list;
    }

    public static int getMaxSales(List<SalesData> list) {
        int max = 0;
        for (SalesData data : list) {
            if (data.getAmount() > max) {
                max = data.getAmount();
            }
        }
        return max;
    }

    public static int getTotalSales(List<SalesData> list) {
        int total = 0;
        for (SalesData data : list) {
            total += data.getAmount();
        }
        return total;
    }

    public static int getAverageSales(List<SalesData> list) {
        if (list.isEmpty()) return 0;
        return getTotalSales(list) / list.size();
    }
}
