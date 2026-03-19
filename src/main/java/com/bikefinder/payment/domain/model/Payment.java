package com.bikefinder.payment.domain.model;

import com.bikefinder.payment.domain.event.PaymentCompletedEvent;
import com.bikefinder.payment.domain.event.PaymentFailedEvent;
import com.bikefinder.payment.domain.model.vo.GatewayReference;
import com.bikefinder.payment.domain.model.vo.Money;
import com.bikefinder.payment.domain.model.vo.PaymentStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Agregado raíz del dominio de pagos.
 * Toda modificación de estado pasa por métodos de dominio explícitos.
 * Los eventos se acumulan internamente y el UseCase los extrae post-persistencia.
 */
public class Payment {

    private final UUID id;
    private final String externalOrderId;   // ID del pedido en el sistema externo (ej: bike registration)
    private final Money amount;
    private final String payerEmail;
    private final String description;
    private PaymentStatus status;
    private GatewayReference gatewayReference;
    private String gatewayRawResponse;
    private String failureReason;
    private final Instant createdAt;
    private Instant updatedAt;

    private final List<Object> domainEvents = new ArrayList<>();

    // Constructor de creación (factory method)
    private Payment(UUID id, String externalOrderId, Money amount,
                    String payerEmail, String description, Instant createdAt) {
        this.id = id;
        this.externalOrderId = externalOrderId;
        this.amount = amount;
        this.payerEmail = payerEmail;
        this.description = description;
        this.status = PaymentStatus.PENDING;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public static Payment create(String externalOrderId, Money amount,
                                 String payerEmail, String description) {
        return new Payment(
                UUID.randomUUID(),
                externalOrderId,
                amount,
                payerEmail,
                description,
                Instant.now()
        );
    }

    // Constructor de reconstitución desde persistencia
    public static Payment reconstitute(UUID id, String externalOrderId, Money amount,
                                       String payerEmail, String description,
                                       PaymentStatus status, GatewayReference gatewayReference,
                                       String gatewayRawResponse, String failureReason,
                                       Instant createdAt, Instant updatedAt) {
        Payment p = new Payment(id, externalOrderId, amount, payerEmail, description, createdAt);
        p.status = status;
        p.gatewayReference = gatewayReference;
        p.gatewayRawResponse = gatewayRawResponse;
        p.failureReason = failureReason;
        p.updatedAt = updatedAt;
        return p;
    }

    // ── Transiciones de estado ──────────────────────────────────────────────

    public void markAsProcessing() {
        assertCanTransitionTo(PaymentStatus.PROCESSING);
        this.status = PaymentStatus.PROCESSING;
        this.updatedAt = Instant.now();
    }

    public void complete(GatewayReference reference, String rawResponse) {
        assertCanTransitionTo(PaymentStatus.COMPLETED);
        this.status = PaymentStatus.COMPLETED;
        this.gatewayReference = reference;
        this.gatewayRawResponse = rawResponse;
        this.updatedAt = Instant.now();
        domainEvents.add(new PaymentCompletedEvent(this.id, this.externalOrderId, this.amount));
    }

    public void fail(String reason, String rawResponse) {
        assertCanTransitionTo(PaymentStatus.FAILED);
        this.status = PaymentStatus.FAILED;
        this.failureReason = reason;
        this.gatewayRawResponse = rawResponse;
        this.updatedAt = Instant.now();
        domainEvents.add(new PaymentFailedEvent(this.id, this.externalOrderId, reason));
    }

    public void cancel() {
        assertCanTransitionTo(PaymentStatus.CANCELLED);
        this.status = PaymentStatus.CANCELLED;
        this.updatedAt = Instant.now();
    }

    private void assertCanTransitionTo(PaymentStatus next) {
        if (!this.status.canTransitionTo(next)) {
            throw new IllegalStateException(
                    "Cannot transition payment %s from %s to %s".formatted(id, this.status, next));
        }
    }

    // ── Domain events ───────────────────────────────────────────────────────

    public List<Object> pullDomainEvents() {
        List<Object> events = new ArrayList<>(domainEvents);
        domainEvents.clear();
        return Collections.unmodifiableList(events);
    }

    // ── Getters (sin setters — inmutabilidad controlada por métodos de dominio) ──

    public UUID getId()                         { return id; }
    public String getExternalOrderId()          { return externalOrderId; }
    public Money getAmount()                    { return amount; }
    public String getPayerEmail()               { return payerEmail; }
    public String getDescription()              { return description; }
    public PaymentStatus getStatus()            { return status; }
    public GatewayReference getGatewayReference() { return gatewayReference; }
    public String getGatewayRawResponse()       { return gatewayRawResponse; }
    public String getFailureReason()            { return failureReason; }
    public Instant getCreatedAt()               { return createdAt; }
    public Instant getUpdatedAt()               { return updatedAt; }
}
