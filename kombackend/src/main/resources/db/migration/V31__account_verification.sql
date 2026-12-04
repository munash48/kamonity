CREATE TABLE account_verification_requests (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL,
 payment_method VARCHAR(24) NOT NULL,
 transaction_id VARCHAR(120) NULL,
 amount_ugx BIGINT NOT NULL DEFAULT 10000,
 status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
 requested_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 reviewed_at DATETIME(6) NULL,
 expires_at DATETIME(6) NULL,
 reviewed_by_user_id BIGINT NULL,
 admin_note VARCHAR(500) NULL,
 CONSTRAINT fk_verification_request_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT fk_verification_request_admin FOREIGN KEY(reviewed_by_user_id) REFERENCES users(id),
 UNIQUE KEY uk_verification_transaction_id(transaction_id),
 INDEX idx_verification_user_status(user_id,status,requested_at),
 INDEX idx_verification_review(status,requested_at)
);
