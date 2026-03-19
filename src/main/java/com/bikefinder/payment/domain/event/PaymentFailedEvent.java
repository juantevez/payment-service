package com.bikefinder.payment.domain.event;

import java.time.Instant;
import java.util.UUID;

public record PaymentFailedEvent(
        UUID paymentId,
        String externalOrderId,
        String reason,
        Instant occurredAt
) {
    public PaymentFailedEvent(UUID paymentId, String externalOrderId, String reason) {
        this(paymentId, externalOrderId, reason, Instant.now());
    }
}
