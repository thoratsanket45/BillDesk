package com.billdesk.dto;

import com.billdesk.model.Bill;
import com.billdesk.model.Business;
import com.billdesk.model.Subscription;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummary(
        Business business,
        Subscription subscription,
        boolean subscriptionActive,
        long daysLeft,
        long billsToday,
        BigDecimal thisMonthRevenue,
        List<Bill> recentBills
) {}
