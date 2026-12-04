CREATE TABLE conversation_messages (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 scope VARCHAR(12) NOT NULL,
 conversation_id BIGINT NOT NULL,
 sender_user_id BIGINT NOT NULL,
 body VARCHAR(1000) NOT NULL,
 sent_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 CONSTRAINT fk_conversation_message_sender FOREIGN KEY(sender_user_id) REFERENCES users(id),
 INDEX idx_conversation_messages_page(scope,conversation_id,sent_at,id),
 INDEX idx_conversation_messages_sender(sender_user_id,sent_at)
);
