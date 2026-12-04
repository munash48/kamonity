ALTER TABLE user_settings ADD COLUMN mute_direct_message_notifications BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE direct_messages (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 sender_user_id BIGINT NOT NULL,
 recipient_user_id BIGINT NOT NULL,
 body VARCHAR(1000) NOT NULL,
 sent_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 read_at DATETIME(6) NULL,
 CONSTRAINT fk_dm_sender FOREIGN KEY(sender_user_id) REFERENCES users(id),
 CONSTRAINT fk_dm_recipient FOREIGN KEY(recipient_user_id) REFERENCES users(id),
 INDEX idx_dm_pair_page(sender_user_id,recipient_user_id,sent_at,id),
 INDEX idx_dm_recipient_unread(recipient_user_id,read_at,sent_at)
);
