package com.bikefinder.payment.infrastructure.adapter.out.persistence;

import com.bikefinder.payment.domain.model.Payment;
import com.bikefinder.payment.domain.port.out.PaymentRepositoryPort;
import com.bikefinder.payment.infrastructure.adapter.out.persistence.entity.PaymentJpaEntity;
import com.bikefinder.payment.infrastructure.adapter.out.persistence.mapper.PaymentMapper;
import com.bikefinder.payment.infrastructure.adapter.out.persistence.repository.PaymentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PaymentRepositoryAdapter implements PaymentRepositoryPort {

    private final PaymentJpaRepository jpaRepository;
    private final PaymentMapper mapper;

    // Nota: idempotencyKey vive en la infraestructura, no en el agregado de dominio.
    // Se almacena como contexto de la request, no como parte del Payment.
    // Para manejarlo correctamente necesitamos pasarlo desde el UseCase.
    // Solución: el Command lo trae, y el adapter lo toma del ThreadLocal o del contexto.
    // Por simplicidad en V1 usamos un holder de contexto.

    private static final ThreadLocal<String> idempotencyKeyHolder = new ThreadLocal<>();

    public static void setIdempotencyKey(String key) {
        idempotencyKeyHolder.set(key);
    }

    public static void clearIdempotencyKey() {
        idempotencyKeyHolder.remove();
    }

    @Override
    public Payment save(Payment payment) {
        PaymentJpaEntity entity = mapper.toEntity(payment);

        // Idempotency key: si ya existe en la BD la preservamos, si no la tomamos del holder
        String existingKey = jpaRepository.findById(payment.getId())
                .map(PaymentJpaEntity::getIdempotencyKey)
                .orElse(idempotencyKeyHolder.get());
        entity.setIdempotencyKey(existingKey);

        PaymentJpaEntity saved = jpaRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Payment> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Payment> findByIdempotencyKey(String idempotencyKey) {
        return jpaRepository.findByIdempotencyKey(idempotencyKey).map(mapper::toDomain);
    }

    @Override
    public Optional<Payment> findByExternalOrderId(String externalOrderId) {
        return jpaRepository.findByExternalOrderId(externalOrderId).map(mapper::toDomain);
    }
}
