package com.bikefinder.payment.domain.model.vo;

public enum PaymentStatus {

    PENDING,        // Creado, aún no procesado
    PROCESSING,     // Enviado al gateway, esperando respuesta
    COMPLETED,      // Cobro exitoso confirmado
    FAILED,         // Rechazado por el gateway
    CANCELLED;      // Cancelado antes de procesar

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }

    public boolean canTransitionTo(PaymentStatus next) {
        return switch (this) {
            case PENDING     -> next == PROCESSING || next == CANCELLED;
            case PROCESSING  -> next == COMPLETED  || next == FAILED;
            case COMPLETED, FAILED, CANCELLED -> false;
        };
    }
}
