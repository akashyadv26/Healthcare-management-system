package com.openhcms.payment.service;

import java.math.BigDecimal;

/**
 * Optional provider-independent payment gateway abstraction.
 * No external payment gateway is enabled by default.
 */
public interface PaymentGatewayProvider {
    String providerName();
    GatewayInitiationResult initiate(String invoiceNumber, BigDecimal amount, String currency);

    record GatewayInitiationResult(String referenceId, String status, String checkoutUrl) {}
}
