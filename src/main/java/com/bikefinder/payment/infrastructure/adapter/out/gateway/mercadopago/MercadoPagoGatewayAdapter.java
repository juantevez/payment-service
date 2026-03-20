package com.bikefinder.payment.infrastructure.adapter.out.gateway.mercadopago;

import com.bikefinder.payment.domain.port.in.PaymentGatewayPort;
import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.payment.PaymentCreateRequest;
import com.mercadopago.client.payment.PaymentPayerRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
public class MercadoPagoGatewayAdapter implements PaymentGatewayPort {

    private static final String APPROVED = "approved";

    public MercadoPagoGatewayAdapter(@Value("${mercadopago.access-token}") String accessToken) {
        MercadoPagoConfig.setAccessToken(accessToken);
        log.info("MercadoPago gateway adapter initialized");
    }

    @Override
    public GatewayResponse charge(ChargeRequest request) {
        log.info("Charging via MercadoPago orderId={} amount={}",
                request.externalOrderId(), request.amount());
        try {
            PaymentClient client = new PaymentClient();

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("external_order_id", request.externalOrderId());

            PaymentCreateRequest mpRequest = PaymentCreateRequest.builder()
                    .transactionAmount(request.amount().amount())
                    .description(request.description())
                    .token(request.cardToken())
                    .paymentMethodId(request.paymentMethodId())
                    .installments(request.installments())
                    .payer(PaymentPayerRequest.builder()
                            .email(request.payerEmail())
                            .build())
                    .externalReference(request.externalOrderId())
                    .metadata(metadata)
                    .build();

            Payment response = client.create(mpRequest, buildRequestOptions(request.idempotencyKey()));

            String rawResponse = "status=%s statusDetail=%s mpId=%d"
                    .formatted(response.getStatus(), response.getStatusDetail(), response.getId());

            if (APPROVED.equals(response.getStatus())) {
                return GatewayResponse.success(String.valueOf(response.getId()), rawResponse);
            } else {
                return GatewayResponse.failure(
                        response.getStatusDetail() != null ? response.getStatusDetail() : response.getStatus(),
                        rawResponse
                );
            }

        } catch (MPApiException ex) {
            String raw = "MPApiException status=%d body=%s".formatted(
                    ex.getApiResponse().getStatusCode(), ex.getApiResponse().getContent());
            log.error("MercadoPago API error for orderId={}: {}", request.externalOrderId(), raw);
            return GatewayResponse.failure("MP_API_ERROR: " + ex.getMessage(), raw);

        } catch (MPException ex) {
            log.error("MercadoPago SDK error for orderId={}", request.externalOrderId(), ex);
            return GatewayResponse.failure("MP_SDK_ERROR: " + ex.getMessage(), ex.getMessage());
        }
    }

    private MPRequestOptions buildRequestOptions(String idempotencyKey) {
        Map<String, String> headers = new HashMap<>();
        headers.put("x-idempotency-key", idempotencyKey);
        return MPRequestOptions.builder()
                .customHeaders(headers)
                .build();
    }
}
