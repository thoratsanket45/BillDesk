package com.billdesk.service;

import com.billdesk.model.Subscription;
import com.billdesk.model.SubscriptionStatus;
import com.billdesk.repository.SubscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    private SubscriptionService subscriptionService;

    @BeforeEach
    void setUp() {
        subscriptionService = new SubscriptionService(subscriptionRepository, 30, 49900, false);
    }

    @Test
    void activatesInactiveSubscriptionFor30Days() {
        Subscription inactive = new Subscription();
        inactive.setBusinessId(1L);
        inactive.setStatus(SubscriptionStatus.INACTIVE);

        when(subscriptionRepository.findByBusinessId(1L)).thenReturn(Optional.of(inactive));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        Subscription updated = subscriptionService.activateOrExtend(1L, 30);

        assertThat(updated.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(updated.isCurrentlyActive()).isTrue();
        assertThat(updated.getEndsAt()).isAfter(Instant.now().plus(29, ChronoUnit.DAYS));
    }

    @Test
    void extendsActiveSubscriptionFromCurrentEndDate() {
        Instant existingEnd = Instant.now().plus(10, ChronoUnit.DAYS);
        Subscription active = new Subscription();
        active.setBusinessId(2L);
        active.setStatus(SubscriptionStatus.ACTIVE);
        active.setStartsAt(Instant.now().minus(20, ChronoUnit.DAYS));
        active.setEndsAt(existingEnd);

        when(subscriptionRepository.findByBusinessId(2L)).thenReturn(Optional.of(active));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        Subscription updated = subscriptionService.activateOrExtend(2L, 30);

        assertThat(updated.getEndsAt()).isEqualTo(existingEnd.plus(30, ChronoUnit.DAYS));
    }

    @Test
    void deactivatesSubscription() {
        Subscription active = new Subscription();
        active.setBusinessId(3L);
        active.setStatus(SubscriptionStatus.ACTIVE);
        active.setEndsAt(Instant.now().plus(15, ChronoUnit.DAYS));

        when(subscriptionRepository.findByBusinessId(3L)).thenReturn(Optional.of(active));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        Subscription updated = subscriptionService.deactivate(3L);

        assertThat(updated.getStatus()).isEqualTo(SubscriptionStatus.CANCELLED);
        assertThat(updated.isCurrentlyActive()).isFalse();
    }
}
