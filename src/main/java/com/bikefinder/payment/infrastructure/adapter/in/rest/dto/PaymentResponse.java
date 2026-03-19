package com.bikefinder.payment.infrastructure.adapter.in.rest.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Builder
public record PaymentResponse(
        UUID paymentId,
        String externalOrderId,
        String status,
        BigDecimal amount,
        String currency,
        String payerEmail,
        String description,
        String gatewayReference,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) {}
