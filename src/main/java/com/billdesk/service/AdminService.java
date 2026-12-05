package com.billdesk.service;

import com.billdesk.exception.ResourceNotFoundException;
import com.billdesk.model.Business;
import com.billdesk.model.Payment;
import com.billdesk.model.Subscription;
import com.billdesk.repository.BusinessRepository;
import com.billdesk.repository.PaymentRepository;
import com.billdesk.repository.SubscriptionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final BusinessRepository businessRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final SubscriptionService subscriptionService;

    public AdminService(
            BusinessRepository businessRepository,
            SubscriptionRepository subscriptionRepository,
            PaymentRepository paymentRepository,
            SubscriptionService subscriptionService) {
        this.businessRepository = businessRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.subscriptionService = subscriptionService;
    }

    public record BusinessOverview(Business business, Subscription subscription) {}

    @Transactional(readOnly = true)
    public List<BusinessOverview> listAllBusinesses() {
        List<Business> businesses = businessRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        Map<Long, Subscription> subByBiz = subscriptionRepository.findAll().stream()
                .collect(Collectors.toMap(Subscription::getBusinessId, Function.identity(), (a, b) -> a));

        return businesses.stream()
                .map(b -> new BusinessOverview(b, subByBiz.get(b.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Payment> listRecentPayments() {
        return paymentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .limit(25)
                .toList();
    }

    @Transactional(readOnly = true)
    public Business getBusiness(Long businessId) {
        return businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
    }

    @Transactional(readOnly = true)
    public Subscription getSubscription(Long businessId) {
        return subscriptionRepository.findByBusinessId(businessId).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Payment> getBusinessPayments(Long businessId) {
        return paymentRepository.findAllByBusinessIdOrderByCreatedAtDesc(businessId);
    }

    @Transactional
    public void extendSubscription(Long businessId, int days) {
        getBusiness(businessId);
        subscriptionService.activateOrExtend(businessId, days);
    }

    @Transactional
    public void deactivateSubscription(Long businessId) {
        getBusiness(businessId);
        subscriptionService.deactivate(businessId);
    }
}
