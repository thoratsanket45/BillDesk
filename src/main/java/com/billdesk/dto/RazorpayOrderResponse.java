package com.billdesk.dto;

public record RazorpayOrderResponse(
        String orderId,
        int amountPaise,
        String currency,
        String keyId,
        String businessName,
        String ownerName,
        String email,
        String phone
) {}
