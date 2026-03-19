package com.bikefinder.payment.domain.port.in;

import com.bikefinder.payment.domain.model.Payment;

import java.util.Optional;
import java.util.UUID;

public interface QueryPaymentUseCase {

    Optional<Payment> findById(UUID id);

    Optional<Payment> findByExternalOrderId(String externalOrderId);
}
