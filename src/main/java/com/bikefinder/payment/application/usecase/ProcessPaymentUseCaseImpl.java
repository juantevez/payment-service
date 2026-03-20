package com.bikefinder.payment.application.usecase;

import com.bikefinder.payment.domain.model.Payment;
import com.bikefinder.payment.domain.model.vo.GatewayReference;
import com.bikefinder.payment.domain.port.in.PaymentGatewayPort;
import com.bikefinder.payment.domain.port.in.ProcessPaymentUseCase;
import com.bikefinder.payment.domain.port.out.PaymentRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessPaymentUseCaseImpl implements ProcessPaymentUseCase {

    private final PaymentGatewayPort gatewayPort;
    private final PaymentRepositoryPort repositoryPort;

    @Override
    @Transactional
    public PaymentResult execute(Command command) {

        // 1. Idempotencia: si ya procesamos este key, devolvemos el resultado anterior
        Optional<Payment> existing = repositoryPort.findByIdempotencyKey(command.idempotencyKey());
        if (existing.isPresent()) {
            log.info("Idempotent payment request detected for key={}", command.idempotencyKey());
            return toResult(existing.get());
        }

        // 2. Crear el agregado en estado PENDING
        Payment payment = Payment.create(
                command.externalOrderId(),
                command.amount(),
                command.payerEmail(),
                command.description()
        );
        repositoryPort.save(payment);
        log.info("Payment created id={} orderId={}", payment.getId(), command.externalOrderId());

        // 3. Marcar como PROCESSING antes de llamar al gateway
        payment.markAsProcessing();
        repositoryPort.save(payment);

        // 4. Llamar al gateway
        PaymentGatewayPort.GatewayResponse response;
        try {
            response = gatewayPort.charge(new PaymentGatewayPort.ChargeRequest(
                    command.externalOrderId(),
                    command.amount(),
                    command.payerEmail(),
                    command.description(),
                    command.idempotencyKey(),
                    command.cardToken(),      // ← nuevo
                    command.paymentMethodId(),
                    command.installments()    // ← nuevo
            ));
        } catch (Exception ex) {
            log.error("Gateway call failed for paymentId={}", payment.getId(), ex);
            payment.fail("Gateway communication error: " + ex.getMessage(), null);
            repositoryPort.save(payment);
            return toResult(payment);
        }

        // 5. Aplicar resultado al agregado
        if (response.success()) {
            payment.complete(GatewayReference.of(response.gatewayReference()), response.rawResponse());
            log.info("Payment completed id={} ref={}", payment.getId(), response.gatewayReference());
        } else {
            payment.fail(response.failureReason(), response.rawResponse());
            log.warn("Payment failed id={} reason={}", payment.getId(), response.failureReason());
        }

        // 6. Persistir estado final
        Payment saved = repositoryPort.save(payment);

        // 7. Publicar domain events (extensión futura: Kafka, ApplicationEventPublisher, etc.)
        saved.pullDomainEvents().forEach(event ->
                log.info("Domain event raised: {}", event.getClass().getSimpleName())
        );

        return toResult(saved);
    }

    private PaymentResult toResult(Payment payment) {
        return new PaymentResult(
                payment.getId(),
                payment.getStatus().name(),
                payment.getGatewayReference() != null ? payment.getGatewayReference().value() : null,
                payment.getFailureReason()
        );
    }
}
