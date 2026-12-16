-- Advertisement feature
CREATE TABLE adverts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    owner_name VARCHAR(100) NOT NULL,
    media_key VARCHAR(255) NOT NULL,
    media_type ENUM('IMAGE', 'VIDEO', 'GIF') NOT NULL,
    line1 VARCHAR(60),
    line2 VARCHAR(60),
    line3 VARCHAR(60),
    link_url VARCHAR(500),
    status ENUM('PENDING', 'APPROVED', 'REJECTED', 'EXPIRED') NOT NULL DEFAULT 'PENDING',
    transaction_id VARCHAR(100),
    amount DOUBLE DEFAULT 100.0,
    currency VARCHAR(10) DEFAULT 'USD',
    rejection_reason TEXT,
    approved_at DATETIME,
    expires_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_status_approved (status, created_at),
    INDEX idx_owner (owner_id),
    INDEX idx_pending (status)
);