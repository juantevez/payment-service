package com.bikefinder.payment.domain.event;

import com.bikefinder.payment.domain.model.vo.Money;

import java.time.Instant;
import java.util.UUID;

public record PaymentCompletedEvent(
        UUID paymentId,
        String externalOrderId,
        Money amount,
        Instant occurredAt
) {
    public PaymentCompletedEvent(UUID paymentId, String externalOrderId, Money amount) {
        this(paymentId, externalOrderId, amount, Instant.now());
    }
}
