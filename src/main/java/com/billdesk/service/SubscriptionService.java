package com.billdesk.service;

import com.billdesk.exception.ResourceNotFoundException;
import com.billdesk.model.Subscription;
import com.billdesk.model.SubscriptionStatus;
import com.billdesk.repository.SubscriptionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class SubscriptionService {

    private final SubscriptionRepository subscriptionRepository;
    private final int subscriptionDays;
    private final int subscriptionAmountPaise;
    private final boolean bypassPayment;

    public SubscriptionService(
            SubscriptionRepository subscriptionRepository,
            @Value("${app.razorpay.subscription-days:30}") int subscriptionDays,
            @Value("${app.razorpay.subscription-amount-paise:49900}") int subscriptionAmountPaise,
            @Value("${app.subscription.bypass-payment:false}") boolean bypassPayment) {
        this.subscriptionRepository = subscriptionRepository;
        this.subscriptionDays = subscriptionDays;
        this.subscriptionAmountPaise = subscriptionAmountPaise;
        this.bypassPayment = bypassPayment;
    }

    public boolean isBypassPayment() {
        return bypassPayment;
    }

    @Transactional(readOnly = true)
    public Subscription getForBusiness(Long businessId) {
        return subscriptionRepository.findByBusinessId(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found"));
    }

    @Transactional(readOnly = true)
    public boolean isSubscriptionActive(Long businessId) {
        if (bypassPayment) {
            return true;
        }
        return subscriptionRepository.findByBusinessId(businessId)
                .map(Subscription::isCurrentlyActive)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public long getDaysRemaining(Long businessId) {
        long days = subscriptionRepository.findByBusinessId(businessId)
                .filter(Subscription::isCurrentlyActive)
                .map(sub -> {
                    long hours = Duration.between(Instant.now(), sub.getEndsAt()).toHours();
                    return Math.max(1, (hours + 23) / 24);
                })
                .orElse(0L);
        if (days == 0L && bypassPayment) {
            return subscriptionDays;
        }
        return days;
    }

    @Transactional
    public Subscription activateOrExtend(Long businessId, int days) {
        int daysToAdd = days > 0 ? days : subscriptionDays;
        Subscription sub = subscriptionRepository.findByBusinessId(businessId)
                .orElseGet(() -> {
                    Subscription created = new Subscription();
                    created.setBusinessId(businessId);
                    created.setPlanName("MONTHLY_499");
                    created.setAmountPaise(subscriptionAmountPaise);
                    return created;
                });

        Instant now = Instant.now();
        Instant baseStart = (sub.isCurrentlyActive() && sub.getEndsAt() != null)
                ? sub.getEndsAt()
                : now;

        if (!sub.isCurrentlyActive() || sub.getStartsAt() == null) {
            sub.setStartsAt(now);
        }
        sub.setEndsAt(baseStart.plus(daysToAdd, ChronoUnit.DAYS));
        sub.setStatus(SubscriptionStatus.ACTIVE);
        return subscriptionRepository.save(sub);
    }

    @Transactional
    public Subscription deactivate(Long businessId) {
        Subscription sub = getForBusiness(businessId);
        sub.setStatus(SubscriptionStatus.CANCELLED);
        return subscriptionRepository.save(sub);
    }
}
