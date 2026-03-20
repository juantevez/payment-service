package com.bikefinder.payment.infrastructure.adapter.in.rest;

import com.bikefinder.payment.domain.model.Payment;
import com.bikefinder.payment.domain.model.vo.Money;
import com.bikefinder.payment.domain.port.in.ProcessPaymentUseCase;
import com.bikefinder.payment.domain.port.in.ProcessPaymentUseCase.Command;
import com.bikefinder.payment.domain.port.in.QueryPaymentUseCase;
import com.bikefinder.payment.infrastructure.adapter.in.rest.dto.CreatePaymentRequest;
import com.bikefinder.payment.infrastructure.adapter.in.rest.dto.PaymentResponse;
import com.bikefinder.payment.infrastructure.adapter.out.persistence.PaymentRepositoryAdapter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment processing via Mercado Pago")
public class PaymentController {

    private final ProcessPaymentUseCase processPaymentUseCase;
    private final QueryPaymentUseCase queryPaymentUseCase;

    // ── POST /api/v1/payments ─────────────────────────────────────────────

    @PostMapping
    @Operation(
            summary = "Create and process a payment",
            description = "Initiates a charge via Mercado Pago. Idempotent: same key returns the same result.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Payment processed successfully"),
                    @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
                    @ApiResponse(responseCode = "422", description = "Payment rejected by gateway", content = @Content)
            }
    )
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody CreatePaymentRequest request,
            @Parameter(description = "Unique key to guarantee idempotency. Use UUID v4.", required = true)
            @RequestHeader("X-Idempotency-Key") String idempotencyKey
    ) {
        log.info("POST /payments orderId={} idempotencyKey={}", request.externalOrderId(), idempotencyKey);

        try {
            // Registrar la idempotency key en el contexto antes del UseCase
            PaymentRepositoryAdapter.setIdempotencyKey(idempotencyKey);

            Command command = new Command(
                    request.externalOrderId(),
                    Money.of(request.amount(), request.currency()),
                    request.payerEmail(),
                    request.description(),
                    idempotencyKey,
                    request.cardToken(),
                    request.paymentMethodId(),
                    request.installments()
            );

            ProcessPaymentUseCase.PaymentResult result = processPaymentUseCase.execute(command);

            // Consultar el agregado completo para armar la respuesta
            Payment payment = queryPaymentUseCase.findById(result.paymentId())
                    .orElseThrow(() -> new IllegalStateException("Payment not found after creation: " + result.paymentId()));

            PaymentResponse response = toResponse(payment);

            // 201 si completado, 422 si rechazado por el gateway
            if ("COMPLETED".equals(result.status())) {
                URI location = ServletUriComponentsBuilder
                        .fromCurrentRequest()
                        .path("/{id}")
                        .buildAndExpand(result.paymentId())
                        .toUri();
                return ResponseEntity.created(location).body(response);
            } else {
                return ResponseEntity.unprocessableEntity().body(response);
            }

        } finally {
            PaymentRepositoryAdapter.clearIdempotencyKey();
        }
    }

    // ── GET /api/v1/payments/{id} ─────────────────────────────────────────

    @GetMapping("/{id}")
    @Operation(
            summary = "Get payment by ID",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Payment found"),
                    @ApiResponse(responseCode = "404", description = "Payment not found", content = @Content)
            }
    )
    public ResponseEntity<PaymentResponse> getById(
            @PathVariable UUID id
    ) {
        return queryPaymentUseCase.findById(id)
                .map(p -> ResponseEntity.ok(toResponse(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ── GET /api/v1/payments?externalOrderId={id} ────────────────────────

    @GetMapping
    @Operation(
            summary = "Get payment by external order ID",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Payment found"),
                    @ApiResponse(responseCode = "404", description = "Payment not found", content = @Content)
            }
    )
    public ResponseEntity<PaymentResponse> getByExternalOrderId(
            @RequestParam String externalOrderId
    ) {
        return queryPaymentUseCase.findByExternalOrderId(externalOrderId)
                .map(p -> ResponseEntity.ok(toResponse(p)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ── Mapper interno ────────────────────────────────────────────────────

    private PaymentResponse toResponse(Payment payment) {
        return PaymentResponse.builder()
                .paymentId(payment.getId())
                .externalOrderId(payment.getExternalOrderId())
                .status(payment.getStatus().name())
                .amount(payment.getAmount().amount())
                .currency(payment.getAmount().currency().getCurrencyCode())
                .payerEmail(payment.getPayerEmail())
                .description(payment.getDescription())
                .gatewayReference(
                        payment.getGatewayReference() != null ? payment.getGatewayReference().value() : null
                )
                .failureReason(payment.getFailureReason())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
