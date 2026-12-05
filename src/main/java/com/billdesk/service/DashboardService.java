package com.billdesk.service;

import com.billdesk.dto.DashboardSummary;
import com.billdesk.model.Bill;
import com.billdesk.model.Business;
import com.billdesk.model.Subscription;
import com.billdesk.repository.BillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {

    private final BusinessService businessService;
    private final SubscriptionService subscriptionService;
    private final BillRepository billRepository;

    public DashboardService(
            BusinessService businessService,
            SubscriptionService subscriptionService,
            BillRepository billRepository) {
        this.businessService = businessService;
        this.subscriptionService = subscriptionService;
        this.billRepository = billRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary getSummary() {
        Business business = businessService.getCurrentBusiness();
        Long businessId = business.getId();
        Subscription subscription = subscriptionService.getForBusiness(businessId);
        boolean active = subscriptionService.isSubscriptionActive(businessId);
        long daysLeft = subscriptionService.getDaysRemaining(businessId);

        LocalDate today = LocalDate.now();
        long billsToday = billRepository.countByBusinessIdAndBillDate(businessId, today);
        BigDecimal monthRevenue = billRepository.sumTotalAmountByBusinessIdAndDateRange(
                businessId,
                today.withDayOfMonth(1),
                today.withDayOfMonth(today.lengthOfMonth())
        );

        List<Bill> recentBills = billRepository.searchBills(businessId, null, null, null)
                .stream()
                .limit(5)
                .toList();

        return new DashboardSummary(
                business,
                subscription,
                active,
                daysLeft,
                billsToday,
                monthRevenue,
                recentBills
        );
    }
}
