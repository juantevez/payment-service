package com.bikefinder.payment.domain.model.vo;

import java.util.Objects;

public record GatewayReference(String value) {

    public GatewayReference {
        Objects.requireNonNull(value, "gateway reference must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("gateway reference must not be blank");
        }
    }

    public static GatewayReference of(String value) {
        return new GatewayReference(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
