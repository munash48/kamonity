package com.kamonity.service;

import org.springframework.stereotype.Component;
import java.util.UUID;

/**
 * Payment abstraction layer.
 * Supports card payments and mobile money via configurable provider.
 * Transaction IDs are unique across adverts.
 */
@Component
public class PaymentProvider {

    // TODO: Implement actual payment gateway integration
    // Options: Stripe, PayPal, Mobile Money (bKash, M-Pesa), etc.

    private String providerName = System.getenv().getOrDefault("PAYMENT_PROVIDER", "stub");
    private String apiKey = System.getenv().getOrDefault("PAYMENT_API_KEY", "");
    private String webhookSecret = System.getenv().getOrDefault("PAYMENT_WEBHOOK_SECRET", "");

    public PaymentResult initiatePayment(Long userId, Double amount, String currency, String description) {
        // Stub implementation - generates a transaction ID
        // In production: redirect to payment gateway
        String transactionId = UUID.randomUUID().toString();

        String paymentUrl = buildPaymentUrl(transactionId, amount, currency, description);

        return new PaymentResult(true, paymentUrl, transactionId);
    }

    public boolean verifyPayment(String transactionId) {
        // Stub implementation - always returns true for testing
        // In production: verify with gateway API
        return transactionId != null && !transactionId.isEmpty();
    }

    public boolean refund(String transactionId) {
        // Stub implementation
        // In production: call gateway refund API
        return true;
    }

    private String buildPaymentUrl(String transactionId, Double amount, String currency, String description) {
        if ("stripe".equalsIgnoreCase(providerName)) {
            return "https://buy.stripe.com/test/" + transactionId;
        } else if ("paypal".equalsIgnoreCase(providerName)) {
            return "https://www.paypal.com/checkoutnow?transaction=" + transactionId;
        }
        // Stub mode
        return "/payment?transaction=" + transactionId + "&amount=" + amount + "&currency=" + currency;
    }

    public record PaymentResult(boolean success, String paymentUrl, String transactionId) {}
}