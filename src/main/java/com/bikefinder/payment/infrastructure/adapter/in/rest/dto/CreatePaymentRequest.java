package com.bikefinder.payment.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record CreatePaymentRequest(

        @NotBlank(message = "externalOrderId is required")
        String externalOrderId,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than 0")
        @Digits(integer = 15, fraction = 2, message = "amount format invalid")
        BigDecimal amount,

        @NotBlank(message = "currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a valid ISO 4217 code (e.g. ARS, USD)")
        String currency,

        @NotBlank(message = "payerEmail is required")
        @Email(message = "payerEmail must be a valid email address")
        String payerEmail,

        @NotBlank(message = "description is required")
        @Size(max = 255, message = "description must not exceed 255 characters")
        String description,

        @NotBlank(message = "cardToken is required")
        String cardToken,

        @NotBlank(message = "paymentMethodId is required — use 'visa' or 'master'")
        String paymentMethodId,

        @NotNull(message = "installments is required")
        @Min(value = 1, message = "installments must be at least 1")
        @Max(value = 48, message = "installments must not exceed 48")
        Integer installments
) {}
