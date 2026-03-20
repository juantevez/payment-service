package com.bikefinder.payment.domain.port.in;

import com.bikefinder.payment.domain.model.vo.Money;

public interface PaymentGatewayPort {

    GatewayResponse charge(ChargeRequest request);

    record ChargeRequest(
            String externalOrderId,
            Money amount,
            String payerEmail,
            String description,
            String idempotencyKey,
            String cardToken,
            String paymentMethodId,
            Integer installments
    ) {}

    record GatewayResponse(
            boolean success,
            String gatewayReference,
            String rawResponse,
            String failureReason
    ) {
        public static GatewayResponse success(String reference, String raw) {
            return new GatewayResponse(true, reference, raw, null);
        }

        public static GatewayResponse failure(String reason, String raw) {
            return new GatewayResponse(false, null, raw, reason);
        }
    }
}
