ALTER TABLE account_verification_requests
  ADD COLUMN subscription_term VARCHAR(16) NOT NULL DEFAULT 'MONTHLY' AFTER payment_method;
