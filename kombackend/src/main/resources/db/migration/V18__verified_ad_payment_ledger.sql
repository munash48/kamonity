CREATE TABLE ad_payment_ledger (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    advert_id BIGINT NOT NULL,
    transaction_id VARCHAR(120) NOT NULL,
    provider_event_id VARCHAR(160) NOT NULL,
    paid_amount DECIMAL(19,4) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    campaign_start_at DATETIME(6) NOT NULL,
    campaign_end_at DATETIME(6) NOT NULL,
    verified_at DATETIME(6) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_ad_payment_transaction UNIQUE (transaction_id),
    CONSTRAINT uk_ad_payment_provider_event UNIQUE (provider_event_id),
    CONSTRAINT fk_ad_payment_advert FOREIGN KEY (advert_id) REFERENCES adverts(id),
    CONSTRAINT ck_ad_payment_positive CHECK (paid_amount > 0),
    CONSTRAINT ck_ad_payment_campaign_dates CHECK (campaign_end_at > campaign_start_at),
    INDEX idx_ad_payment_campaign (campaign_start_at,campaign_end_at),
    INDEX idx_ad_payment_currency (currency,verified_at)
);
