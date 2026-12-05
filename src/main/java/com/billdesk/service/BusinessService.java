package com.billdesk.service;

import com.billdesk.dto.BusinessProfileRequest;
import com.billdesk.dto.BusinessSetupRequest;
import com.billdesk.exception.BusinessValidationException;
import com.billdesk.exception.ResourceNotFoundException;
import com.billdesk.model.AppUser;
import com.billdesk.model.Business;
import com.billdesk.model.Subscription;
import com.billdesk.model.SubscriptionStatus;
import com.billdesk.repository.AppUserRepository;
import com.billdesk.repository.BusinessRepository;
import com.billdesk.repository.SubscriptionRepository;
import com.billdesk.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class BusinessService {

    private final BusinessRepository businessRepository;
    private final AppUserRepository userRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final StarterItemService starterItemService;
    private final AuthService authService;
    private final TenantContext tenantContext;

    public BusinessService(
            BusinessRepository businessRepository,
            AppUserRepository userRepository,
            SubscriptionRepository subscriptionRepository,
            StarterItemService starterItemService,
            AuthService authService,
            TenantContext tenantContext) {
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.starterItemService = starterItemService;
        this.authService = authService;
        this.tenantContext = tenantContext;
    }

    @Transactional
    public Business completeOnboarding(BusinessSetupRequest request) {
        Long userId = tenantContext.requireUserId();
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        if (user.getBusinessId() != null) {
            throw new BusinessValidationException("Business setup is already completed");
        }

        Business business = new Business();
        business.setName(request.getName().trim());
        business.setBusinessType(request.getBusinessType());
        business.setOwnerName(request.getOwnerName().trim());
        business.setPhone(request.getPhone().trim());
        business.setAddress(request.getAddress().trim());
        business.setGstin(StringUtils.hasText(request.getGstin()) ? request.getGstin().trim().toUpperCase() : null);
        business.setDefaultGstPercent(request.getDefaultGstPercent());
        business.setNextBillSeq(1L);
        business.setActive(true);
        business = businessRepository.save(business);

        user.setBusinessId(business.getId());
        user = userRepository.save(user);

        Subscription subscription = new Subscription();
        subscription.setBusinessId(business.getId());
        subscription.setStatus(SubscriptionStatus.INACTIVE);
        subscription.setPlanName("MONTHLY_499");
        subscription.setAmountPaise(49900);
        subscriptionRepository.save(subscription);

        starterItemService.preloadStarterItems(
                business.getId(),
                business.getBusinessType(),
                business.getDefaultGstPercent()
        );

        authService.refreshAuthenticatedUser(user);
        return business;
    }

    @Transactional(readOnly = true)
    public Business getCurrentBusiness() {
        Long businessId = tenantContext.requireBusinessId();
        return businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
    }

    @Transactional
    public Business updateProfile(BusinessProfileRequest request) {
        Business business = getCurrentBusiness();
        business.setName(request.getName().trim());
        business.setBusinessType(request.getBusinessType());
        business.setOwnerName(request.getOwnerName().trim());
        business.setPhone(request.getPhone().trim());
        business.setAddress(request.getAddress().trim());
        business.setGstin(StringUtils.hasText(request.getGstin()) ? request.getGstin().trim().toUpperCase() : null);
        business.setDefaultGstPercent(request.getDefaultGstPercent());
        return businessRepository.save(business);
    }
}
