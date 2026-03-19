package com.bikefinder.payment.application.usecase;

import com.bikefinder.payment.domain.model.Payment;
import com.bikefinder.payment.domain.port.in.QueryPaymentUseCase;
import com.bikefinder.payment.domain.port.out.PaymentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QueryPaymentUseCaseImpl implements QueryPaymentUseCase {

    private final PaymentRepositoryPort repositoryPort;

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findById(UUID id) {
        return repositoryPort.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByExternalOrderId(String externalOrderId) {
        return repositoryPort.findByExternalOrderId(externalOrderId);
    }
}
