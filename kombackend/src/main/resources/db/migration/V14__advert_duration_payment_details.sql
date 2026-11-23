ALTER TABLE adverts
    ADD COLUMN duration_days INT NULL,
    ADD COLUMN price_per_day_ugx BIGINT NULL,
    ADD COLUMN transaction_details VARCHAR(1000) NULL,
    ADD COLUMN payment_currency VARCHAR(10) NOT NULL DEFAULT 'UGX';
