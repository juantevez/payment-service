-- V1__create_payments_table.sql

CREATE TABLE IF NOT EXISTS mercpago.payments (
    id                   UUID            NOT NULL,
    external_order_id    VARCHAR(255)    NOT NULL,
    idempotency_key      VARCHAR(255)    NOT NULL,
    amount               NUMERIC(19, 2)  NOT NULL,
    currency             VARCHAR(3)      NOT NULL,
    payer_email          VARCHAR(255)    NOT NULL,
    description          VARCHAR(255),
    status               VARCHAR(20)     NOT NULL,
    gateway_reference    VARCHAR(255),
    gateway_raw_response TEXT,
    failure_reason       VARCHAR(500),
    created_at           TIMESTAMPTZ     NOT NULL,
    updated_at           TIMESTAMPTZ     NOT NULL,

    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uq_payments_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT chk_payments_status CHECK (
        status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'CANCELLED')
    ),
    CONSTRAINT chk_payments_amount CHECK (amount >= 0)
);

CREATE INDEX idx_payments_external_order_id ON mercpago.payments (external_order_id);
CREATE INDEX idx_payments_status            ON mercpago.payments (status);
CREATE INDEX idx_payments_created_at        ON mercpago.payments (created_at DESC);

COMMENT ON TABLE  mercpago.payments                       IS 'Payment intents processed via Mercado Pago';
COMMENT ON COLUMN mercpago.payments.external_order_id     IS 'Reference to the order in the originating system';
COMMENT ON COLUMN mercpago.payments.idempotency_key       IS 'Client-provided key to prevent duplicate charges';
COMMENT ON COLUMN mercpago.payments.gateway_reference     IS 'Payment ID returned by Mercado Pago';
COMMENT ON COLUMN mercpago.payments.gateway_raw_response  IS 'Raw status string from gateway for auditing';
