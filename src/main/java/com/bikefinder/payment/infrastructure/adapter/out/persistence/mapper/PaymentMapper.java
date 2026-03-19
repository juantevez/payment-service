package com.bikefinder.payment.infrastructure.adapter.out.persistence.mapper;

import com.bikefinder.payment.domain.model.Payment;
import com.bikefinder.payment.domain.model.vo.GatewayReference;
import com.bikefinder.payment.domain.model.vo.Money;
import com.bikefinder.payment.infrastructure.adapter.out.persistence.entity.PaymentJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "amount",   expression = "java(domain.getAmount().amount())")
    @Mapping(target = "currency", expression = "java(domain.getAmount().currency().getCurrencyCode())")
    @Mapping(target = "gatewayReference",
            expression = "java(domain.getGatewayReference() != null ? domain.getGatewayReference().value() : null)")
    @Mapping(target = "idempotencyKey", ignore = true)  // se setea en el adapter
    PaymentJpaEntity toEntity(Payment domain);

    default Payment toDomain(PaymentJpaEntity entity) {
        return Payment.reconstitute(
                entity.getId(),
                entity.getExternalOrderId(),
                Money.of(entity.getAmount(), entity.getCurrency()),
                entity.getPayerEmail(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getGatewayReference() != null
                        ? GatewayReference.of(entity.getGatewayReference())
                        : null,
                entity.getGatewayRawResponse(),
                entity.getFailureReason(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
