CREATE TABLE events (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 owner_id BIGINT NOT NULL,
 title VARCHAR(100) NOT NULL,
 description VARCHAR(2000) NOT NULL,
 location VARCHAR(150) NOT NULL,
 starts_at DATETIME(6) NOT NULL,
 ends_at DATETIME(6) NOT NULL,
 status VARCHAR(32) NOT NULL DEFAULT 'UPCOMING',
 going_count INT NOT NULL DEFAULT 0,
 maybe_count INT NOT NULL DEFAULT 0,
 attended_count INT NOT NULL DEFAULT 0,
 date_changes INT NOT NULL DEFAULT 0,
 report_count INT NOT NULL DEFAULT 0,
 points_frozen BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 deleted_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_event_owner FOREIGN KEY(owner_id) REFERENCES users(id),
 INDEX idx_events_status_start(status,starts_at),
 INDEX idx_events_owner_status(owner_id,status)
);
CREATE TABLE event_media (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 event_id BIGINT NOT NULL,
 media_asset_id BIGINT NOT NULL,
 sort_order INT NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_event_media_event FOREIGN KEY(event_id) REFERENCES events(id),
 CONSTRAINT fk_event_media_asset FOREIGN KEY(media_asset_id) REFERENCES media_assets(id),
 CONSTRAINT uk_event_media_asset UNIQUE(event_id,media_asset_id),
 INDEX idx_event_media_order(event_id,sort_order)
);
CREATE TABLE event_tags (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 event_id BIGINT NOT NULL,
 tag VARCHAR(50) NOT NULL,
 CONSTRAINT fk_event_tag_event FOREIGN KEY(event_id) REFERENCES events(id),
 CONSTRAINT uk_event_tag UNIQUE(event_id,tag),
 INDEX idx_event_tags_tag(tag)
);
CREATE TABLE event_responses (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 event_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 response VARCHAR(24) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_event_response_event FOREIGN KEY(event_id) REFERENCES events(id),
 CONSTRAINT fk_event_response_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT uk_event_response UNIQUE(event_id,user_id),
 INDEX idx_event_response_value(event_id,response)
);
CREATE TABLE event_comments (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 event_id BIGINT NOT NULL,
 author_id BIGINT NOT NULL,
 body VARCHAR(1000) NOT NULL,
 phase VARCHAR(24) NOT NULL,
 status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
 report_count INT NOT NULL DEFAULT 0,
 points_frozen BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 deleted_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_event_comment_event FOREIGN KEY(event_id) REFERENCES events(id),
 CONSTRAINT fk_event_comment_author FOREIGN KEY(author_id) REFERENCES users(id),
 INDEX idx_event_comments_event(event_id,created_at)
);
CREATE TABLE event_hidden (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 event_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_event_hidden_event FOREIGN KEY(event_id) REFERENCES events(id),
 CONSTRAINT fk_event_hidden_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT uk_event_hidden_pair UNIQUE(event_id,user_id)
);
CREATE TABLE event_shares (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 event_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_event_share_event FOREIGN KEY(event_id) REFERENCES events(id),
 CONSTRAINT fk_event_share_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT uk_event_share_pair UNIQUE(event_id,user_id)
);
CREATE TABLE event_reports (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 event_id BIGINT NOT NULL,
 comment_id BIGINT NULL,
 target_id BIGINT GENERATED ALWAYS AS (COALESCE(comment_id,0)) STORED,
 reporter_id BIGINT NOT NULL,
 reason_code VARCHAR(40) NOT NULL,
 details VARCHAR(1000) NULL,
 review_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
 points_deducted DECIMAL(12,1) NOT NULL DEFAULT 0,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_event_report_event FOREIGN KEY(event_id) REFERENCES events(id),
 CONSTRAINT fk_event_report_comment FOREIGN KEY(comment_id) REFERENCES event_comments(id),
 CONSTRAINT fk_event_report_reporter FOREIGN KEY(reporter_id) REFERENCES users(id),
 CONSTRAINT uk_event_reporter UNIQUE(event_id,target_id,reporter_id),
 INDEX idx_event_reports_review(review_status,created_at),
 INDEX idx_event_reports_event(event_id,created_at)
);
