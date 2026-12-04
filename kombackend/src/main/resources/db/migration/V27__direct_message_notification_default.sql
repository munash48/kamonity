SET @has_dm_mute=(SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='user_settings' AND COLUMN_NAME='mute_direct_message_notifications');
SET @ddl=IF(@has_dm_mute=0,'ALTER TABLE user_settings ADD COLUMN mute_direct_message_notifications BOOLEAN NOT NULL DEFAULT FALSE','SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
INSERT IGNORE INTO user_settings(user_id,mute_wallet_reminders,updated_at) SELECT id,FALSE,CURRENT_TIMESTAMP(6) FROM users;
