ALTER TABLE media_assets
  ADD COLUMN size_bytes BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN content_hash CHAR(64) NULL,
  ADD COLUMN bitrate_kbps INT NULL,
  ADD COLUMN like_count INT NOT NULL DEFAULT 0,
  ADD COLUMN report_count INT NOT NULL DEFAULT 0,
  ADD COLUMN share_count INT NOT NULL DEFAULT 0,
  ADD COLUMN comment_count INT NOT NULL DEFAULT 0,
  ADD COLUMN points_frozen BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN deleted_at DATETIME(6) NULL,
  ADD INDEX idx_media_kind_status_created(media_type,status,created_at);

CREATE TABLE media_likes (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 media_asset_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT uk_media_like UNIQUE(media_asset_id,user_id),
 CONSTRAINT fk_media_like_asset FOREIGN KEY(media_asset_id) REFERENCES media_assets(id),
 CONSTRAINT fk_media_like_user FOREIGN KEY(user_id) REFERENCES users(id),
 INDEX idx_media_like_asset(media_asset_id,created_at)
);

CREATE TABLE media_shares (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 media_asset_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT uk_media_share UNIQUE(media_asset_id,user_id),
 CONSTRAINT fk_media_share_asset FOREIGN KEY(media_asset_id) REFERENCES media_assets(id),
 CONSTRAINT fk_media_share_user FOREIGN KEY(user_id) REFERENCES users(id),
 INDEX idx_media_share_asset(media_asset_id,created_at)
);

CREATE TABLE media_comments (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 media_asset_id BIGINT NOT NULL,
 author_id BIGINT NOT NULL,
 body VARCHAR(500) NOT NULL,
 status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
 report_count INT NOT NULL DEFAULT 0,
 points_frozen BOOLEAN NOT NULL DEFAULT FALSE,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 deleted_at DATETIME(6) NULL,
 CONSTRAINT fk_media_comment_asset FOREIGN KEY(media_asset_id) REFERENCES media_assets(id),
 CONSTRAINT fk_media_comment_author FOREIGN KEY(author_id) REFERENCES users(id),
 INDEX idx_media_comment_page(media_asset_id,status,created_at,id)
);

CREATE TABLE media_reports (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 media_asset_id BIGINT NOT NULL,
 comment_id BIGINT NULL,
 target_id BIGINT AS (COALESCE(comment_id,0)) STORED,
 reporter_id BIGINT NOT NULL,
 reason_code VARCHAR(40) NOT NULL,
 details VARCHAR(1000) NULL,
 points_deducted DECIMAL(4,1) NOT NULL DEFAULT 0.0,
 review_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
 reviewed_by_user_id BIGINT NULL,
 reviewed_at DATETIME(6) NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT uk_media_report_target UNIQUE(media_asset_id,target_id,reporter_id),
 CONSTRAINT fk_media_report_asset FOREIGN KEY(media_asset_id) REFERENCES media_assets(id),
 CONSTRAINT fk_media_report_comment FOREIGN KEY(comment_id) REFERENCES media_comments(id),
 CONSTRAINT fk_media_report_reporter FOREIGN KEY(reporter_id) REFERENCES users(id),
 CONSTRAINT fk_media_report_reviewer FOREIGN KEY(reviewed_by_user_id) REFERENCES users(id),
 INDEX idx_media_reports_queue(review_status,created_at),
 INDEX idx_media_reports_target(media_asset_id,created_at)
);
