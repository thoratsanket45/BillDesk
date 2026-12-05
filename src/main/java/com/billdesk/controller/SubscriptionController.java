package com.billdesk.controller;

import com.billdesk.dto.RazorpayOrderResponse;
import com.billdesk.model.Subscription;
import com.billdesk.security.TenantContext;
import com.billdesk.service.RazorpayPaymentService;
import com.billdesk.service.SubscriptionService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
@RequestMapping("/subscription")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;
    private final RazorpayPaymentService paymentService;
    private final TenantContext tenantContext;

    public SubscriptionController(
            SubscriptionService subscriptionService,
            RazorpayPaymentService paymentService,
            TenantContext tenantContext) {
        this.subscriptionService = subscriptionService;
        this.paymentService = paymentService;
        this.tenantContext = tenantContext;
    }

    @GetMapping("/checkout")
    public String checkoutPage(Model model) {
        Long businessId = tenantContext.requireBusinessId();
        Subscription sub = subscriptionService.getForBusiness(businessId);
        model.addAttribute("subscription", sub);
        model.addAttribute("daysRemaining", subscriptionService.getDaysRemaining(businessId));
        model.addAttribute("payments", paymentService.listPaymentsForCurrentBusiness());
        model.addAttribute("bypassPayment", subscriptionService.isBypassPayment());
        return "subscription/checkout";
    }

    @GetMapping("/renew")
    public String renewPage(Model model) {
        Long businessId = tenantContext.requireBusinessId();
        Subscription sub = subscriptionService.getForBusiness(businessId);
        model.addAttribute("subscription", sub);
        return "subscription/renew";
    }

    @PostMapping("/create-order")
    @ResponseBody
    public ResponseEntity<RazorpayOrderResponse> createOrder() {
        return ResponseEntity.ok(paymentService.createOrderForCurrentBusiness());
    }

    @GetMapping("/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> status() {
        Long businessId = tenantContext.requireBusinessId();
        boolean active = subscriptionService.isSubscriptionActive(businessId);
        long days = subscriptionService.getDaysRemaining(businessId);
        return ResponseEntity.ok(Map.of("active", active, "daysRemaining", days));
    }
}
