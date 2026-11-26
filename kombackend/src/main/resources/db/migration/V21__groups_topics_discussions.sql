ALTER TABLE users MODIFY points DECIMAL(12,1) NOT NULL DEFAULT 0;
ALTER TABLE point_transactions MODIFY points DECIMAL(12,1) NOT NULL;
CREATE TABLE IF NOT EXISTS community_groups (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 owner_id BIGINT NOT NULL,
 status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
 name VARCHAR(60) NOT NULL,
 name_normalized VARCHAR(60) NOT NULL,
 description VARCHAR(300) NULL,
 member_count INT NOT NULL DEFAULT 1,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 deleted_at TIMESTAMP(6) NULL,
 rename_at TIMESTAMP(6) NULL,
 active_owner_id BIGINT GENERATED ALWAYS AS (IF(status='DELETED',NULL,owner_id)) STORED,
 active_name VARCHAR(60) GENERATED ALWAYS AS (IF(status='DELETED',NULL,name_normalized)) STORED,
 CONSTRAINT uk_community_group_name UNIQUE(active_name),
 CONSTRAINT uk_community_group_owner UNIQUE(active_owner_id),
 CONSTRAINT fk_community_group_owner FOREIGN KEY(owner_id) REFERENCES users(id),
 INDEX idx_community_groups_status(status,created_at)
);
CREATE TABLE IF NOT EXISTS community_group_members (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 role VARCHAR(16) NOT NULL,
 joined_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 left_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_group_member_group FOREIGN KEY(group_id) REFERENCES community_groups(id),
 CONSTRAINT fk_group_member_user FOREIGN KEY(user_id) REFERENCES users(id),
 CONSTRAINT uk_group_member_pair UNIQUE(group_id,user_id),
 INDEX idx_group_members_active(group_id,user_id,left_at),
 INDEX idx_group_members_user(user_id,left_at)
);
CREATE TABLE IF NOT EXISTS community_group_rejections (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT uk_group_rejection UNIQUE(group_id,user_id),
 CONSTRAINT fk_group_rejection_group FOREIGN KEY(group_id) REFERENCES community_groups(id),
 CONSTRAINT fk_group_rejection_user FOREIGN KEY(user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS community_group_topics (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 title VARCHAR(200) NOT NULL,
 body VARCHAR(2000) NOT NULL,
 status VARCHAR(24) NOT NULL,
 stack_order INT NOT NULL,
 media_asset_id BIGINT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 shown_at TIMESTAMP(6) NULL,
 edited_at TIMESTAMP(6) NULL,
 deleted_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_group_topic_group FOREIGN KEY(group_id) REFERENCES community_groups(id),
 CONSTRAINT fk_group_topic_media FOREIGN KEY(media_asset_id) REFERENCES media_assets(id),
 INDEX idx_group_topic_stack(group_id,status,stack_order)
);
CREATE TABLE IF NOT EXISTS community_group_replies (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 topic_id BIGINT NOT NULL,
 parent_id BIGINT NULL,
 level TINYINT NOT NULL,
 author_id BIGINT NOT NULL,
 body VARCHAR(1000) NOT NULL,
 status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
 report_count INT NOT NULL DEFAULT 0,
 points_frozen BOOLEAN NOT NULL DEFAULT FALSE,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 edited_at TIMESTAMP(6) NULL,
 deleted_at TIMESTAMP(6) NULL,
 CONSTRAINT fk_group_reply_topic FOREIGN KEY(topic_id) REFERENCES community_group_topics(id),
 CONSTRAINT fk_group_reply_parent FOREIGN KEY(parent_id) REFERENCES community_group_replies(id),
 CONSTRAINT fk_group_reply_author FOREIGN KEY(author_id) REFERENCES users(id),
 INDEX idx_group_replies_topic(topic_id,parent_id,status,created_at)
);
CREATE TABLE IF NOT EXISTS community_group_reactions (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 target_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 reaction_value VARCHAR(12) NOT NULL,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT uk_group_reaction UNIQUE(target_id,user_id),
 CONSTRAINT fk_group_reaction_target FOREIGN KEY(target_id) REFERENCES community_group_replies(id),
 CONSTRAINT fk_group_reaction_user FOREIGN KEY(user_id) REFERENCES users(id)
);
CREATE TABLE IF NOT EXISTS community_group_reports (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 group_id BIGINT NOT NULL,
 topic_id BIGINT NULL,
 reply_id BIGINT NULL,
 reporter_id BIGINT NOT NULL,
 reason_code VARCHAR(40) NOT NULL,
 details VARCHAR(1000) NULL,
 review_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
 points_deducted DECIMAL(12,1) NOT NULL DEFAULT 0,
 created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_group_report_group FOREIGN KEY(group_id) REFERENCES community_groups(id),
 CONSTRAINT fk_group_report_topic FOREIGN KEY(topic_id) REFERENCES community_group_topics(id),
 CONSTRAINT fk_group_report_reply FOREIGN KEY(reply_id) REFERENCES community_group_replies(id),
 CONSTRAINT fk_group_report_reporter FOREIGN KEY(reporter_id) REFERENCES users(id),
 CONSTRAINT uk_group_topic_reporter UNIQUE(topic_id,reporter_id),
 CONSTRAINT uk_group_reply_reporter UNIQUE(reply_id,reporter_id),
 INDEX idx_group_report_review(review_status,created_at),
 INDEX idx_group_report_topic(topic_id,created_at),
 INDEX idx_group_report_reply(reply_id,created_at)
);
ALTER TABLE point_transactions ADD COLUMN group_id BIGINT NULL;
ALTER TABLE point_transactions ADD COLUMN target_id BIGINT NULL;
ALTER TABLE point_transactions ADD CONSTRAINT fk_point_group FOREIGN KEY(group_id) REFERENCES community_groups(id);
CREATE INDEX idx_point_transactions_group_target ON point_transactions(group_id,target_id);
