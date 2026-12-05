package com.billdesk.service;

import com.billdesk.dto.RazorpayOrderResponse;
import com.billdesk.exception.BusinessValidationException;
import com.billdesk.model.Business;
import com.billdesk.model.Payment;
import com.billdesk.model.PaymentStatus;
import com.billdesk.model.Subscription;
import com.billdesk.repository.PaymentRepository;
import com.billdesk.security.CustomUserDetails;
import com.billdesk.security.TenantContext;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;

@Service
public class RazorpayPaymentService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayPaymentService.class);

    private final PaymentRepository paymentRepository;
    private final BusinessService businessService;
    private final SubscriptionService subscriptionService;
    private final TenantContext tenantContext;
    private final String keyId;
    private final String keySecret;
    private final String webhookSecret;
    private final int amountPaise;
    private final int subscriptionDays;

    public RazorpayPaymentService(
            PaymentRepository paymentRepository,
            BusinessService businessService,
            SubscriptionService subscriptionService,
            TenantContext tenantContext,
            @Value("${app.razorpay.key-id:}") String keyId,
            @Value("${app.razorpay.key-secret:}") String keySecret,
            @Value("${app.razorpay.webhook-secret:}") String webhookSecret,
            @Value("${app.razorpay.subscription-amount-paise:49900}") int amountPaise,
            @Value("${app.razorpay.subscription-days:30}") int subscriptionDays) {
        this.paymentRepository = paymentRepository;
        this.businessService = businessService;
        this.subscriptionService = subscriptionService;
        this.tenantContext = tenantContext;
        this.keyId = keyId;
        this.keySecret = keySecret;
        this.webhookSecret = webhookSecret;
        this.amountPaise = amountPaise;
        this.subscriptionDays = subscriptionDays;
    }

    @Transactional
    public RazorpayOrderResponse createOrderForCurrentBusiness() {
        if (!StringUtils.hasText(keyId) || !StringUtils.hasText(keySecret)) {
            throw new BusinessValidationException("Razorpay keys are not configured on the server");
        }

        Business business = businessService.getCurrentBusiness();
        Subscription subscription = subscriptionService.getForBusiness(business.getId());
        CustomUserDetails user = tenantContext.getCurrentUser().orElseThrow();

        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", amountPaise);
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "bd_biz_" + business.getId() + "_" + System.currentTimeMillis());

            JSONObject notes = new JSONObject();
            notes.put("business_id", business.getId());
            orderRequest.put("notes", notes);

            Order order = client.orders.create(orderRequest);
            String razorpayOrderId = order.get("id");

            Payment payment = new Payment();
            payment.setBusinessId(business.getId());
            payment.setSubscriptionId(subscription.getId());
            payment.setRazorpayOrderId(razorpayOrderId);
            payment.setAmountPaise(amountPaise);
            payment.setCurrency("INR");
            payment.setStatus(PaymentStatus.CREATED);
            paymentRepository.save(payment);

            return new RazorpayOrderResponse(
                    razorpayOrderId,
                    amountPaise,
                    "INR",
                    keyId,
                    business.getName(),
                    business.getOwnerName(),
                    user.getUsername(),
                    business.getPhone()
            );
        } catch (RazorpayException ex) {
            log.error("Failed to create Razorpay order for business {}", business.getId(), ex);
            throw new BusinessValidationException("Unable to initiate payment. Please try again.");
        }
    }

    @Transactional
    public void handleWebhook(String payload, String signatureHeader) {
        if (!StringUtils.hasText(webhookSecret)) {
            throw new BusinessValidationException("Razorpay webhook secret is not configured");
        }
        if (!StringUtils.hasText(signatureHeader)) {
            throw new BusinessValidationException("Missing X-Razorpay-Signature header");
        }

        boolean valid;
        try {
            valid = Utils.verifyWebhookSignature(payload, signatureHeader, webhookSecret);
        } catch (RazorpayException ex) {
            log.warn("Razorpay webhook signature verification error", ex);
            throw new BusinessValidationException("Invalid webhook signature");
        }

        if (!valid) {
            log.warn("Invalid Razorpay webhook signature received");
            throw new BusinessValidationException("Invalid webhook signature");
        }

        JSONObject root = new JSONObject(payload);
        String event = root.optString("event", "");
        if (!"payment.captured".equals(event) && !"order.paid".equals(event)) {
            log.debug("Ignoring Razorpay webhook event: {}", event);
            return;
        }

        JSONObject paymentEntity = root.getJSONObject("payload")
                .getJSONObject("payment")
                .getJSONObject("entity");

        String orderId = paymentEntity.optString("order_id", "");
        String paymentId = paymentEntity.optString("id", "");

        if (!StringUtils.hasText(orderId)) {
            log.warn("Razorpay webhook missing order_id for event {}", event);
            return;
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(orderId).orElse(null);
        if (payment == null) {
            log.warn("Received webhook for unknown order_id: {}", orderId);
            return;
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            log.info("Payment {} already processed (idempotent)", orderId);
            return;
        }

        payment.setStatus(PaymentStatus.PAID);
        payment.setRazorpayPaymentId(paymentId);
        payment.setRazorpaySignature(signatureHeader);
        payment.setPaidAt(Instant.now());
        paymentRepository.save(payment);

        subscriptionService.activateOrExtend(payment.getBusinessId(), subscriptionDays);
        log.info("Activated/extended subscription for business {} via order {}", payment.getBusinessId(), orderId);
    }

    @Transactional(readOnly = true)
    public List<Payment> listPaymentsForCurrentBusiness() {
        Long businessId = tenantContext.requireBusinessId();
        return paymentRepository.findAllByBusinessIdOrderByCreatedAtDesc(businessId);
    }
}
