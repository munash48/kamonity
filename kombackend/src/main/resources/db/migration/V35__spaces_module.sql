CREATE DATABASE IF NOT EXISTS spaces_db_final CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS spaces_db_final.space_listings (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_user_id BIGINT NOT NULL,
  title VARCHAR(120) NOT NULL,
  location VARCHAR(180) NOT NULL,
  description TEXT NOT NULL,
  space_type VARCHAR(32) NOT NULL,
  bedrooms INT NOT NULL DEFAULT 0,
  monthly_rent_ugx BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  INDEX idx_spaces_status_location (status, location),
  INDEX idx_spaces_owner_created (owner_user_id, created_at)
);
