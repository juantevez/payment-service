package com.bikefinder.payment.domain.port.in;

import com.bikefinder.payment.domain.model.vo.Money;

import java.util.UUID;

public interface ProcessPaymentUseCase {

    PaymentResult execute(Command command);

    record Command(
            String externalOrderId,
            Money amount,
            String payerEmail,
            String description,
            String idempotencyKey,
            String cardToken,
            String paymentMethodId,
            Integer installments
    ) {}

    record PaymentResult(
            UUID paymentId,
            String status,
            String gatewayReference,
            String failureReason
    ) {}
}
