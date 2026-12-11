-- Create bills table for utility billing
CREATE TABLE bills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    meter_id BIGINT NOT NULL,
    billing_period VARCHAR(20) NOT NULL,
    consumption DECIMAL(15,4) NULL,
    rate_per_unit DECIMAL(15,6) NULL,
    tariff_id BIGINT NULL,
    fixed_charge DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    tax_percent DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(15,2) NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'ISSUED',
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at TIMESTAMP NULL,
    payment_reference VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bills_meter FOREIGN KEY (meter_id) REFERENCES meters(id)
);

CREATE INDEX idx_bills_meter ON bills (meter_id);
CREATE INDEX idx_bills_status ON bills (status);
CREATE INDEX idx_bills_period ON bills (billing_period);