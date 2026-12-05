package com.billdesk.controller;

import com.billdesk.exception.BusinessValidationException;
import com.billdesk.service.RazorpayPaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhooks")
public class RazorpayWebhookController {

    private final RazorpayPaymentService paymentService;

    public RazorpayWebhookController(RazorpayPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/razorpay")
    public ResponseEntity<String> handleRazorpayWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        try {
            paymentService.handleWebhook(payload, signature);
            return ResponseEntity.ok("OK");
        } catch (BusinessValidationException ex) {
            return ResponseEntity.badRequest().body(ex.getMessage());
        }
    }
}
