ALTER TABLE system_suggestions
    CHANGE COLUMN system_name name VARCHAR(60) NOT NULL,
    MODIFY COLUMN description VARCHAR(1000) NOT NULL,
    MODIFY COLUMN status VARCHAR(20) NOT NULL DEFAULT 'NEW',
    ADD COLUMN name_normalized VARCHAR(60) NOT NULL DEFAULT '' AFTER name,
    ADD COLUMN content_hash CHAR(64) NOT NULL DEFAULT '' AFTER description,
    ADD COLUMN primary_suggestion_id BIGINT NULL AFTER status,
    ADD COLUMN admin_note VARCHAR(500) NULL AFTER primary_suggestion_id,
    ADD COLUMN reviewed_by BIGINT NULL AFTER admin_note,
    ADD COLUMN reviewed_at TIMESTAMP(6) NULL AFTER reviewed_by,
    ADD COLUMN updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6) AFTER created_at,
    ADD INDEX idx_module_suggestion_user_created (user_id, created_at),
    ADD INDEX idx_module_suggestion_name_status (name_normalized, status),
    ADD INDEX idx_module_suggestion_hash_created (user_id, content_hash, created_at),
    ADD CONSTRAINT fk_module_suggestion_primary FOREIGN KEY (primary_suggestion_id) REFERENCES system_suggestions(id),
    ADD CONSTRAINT fk_module_suggestion_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id);

UPDATE system_suggestions SET status='NEW' WHERE status='PENDING';
UPDATE system_suggestions SET name_normalized=LOWER(REGEXP_REPLACE(name,'[^[:alnum:]]','')) WHERE name_normalized='';
UPDATE system_suggestions SET content_hash=SHA2(CONCAT(LOWER(name),'\\n',LOWER(description)),256) WHERE content_hash='';

CREATE TABLE module_suggestion_audit (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    suggestion_id BIGINT NOT NULL,
    admin_user_id BIGINT NOT NULL,
    old_status VARCHAR(20) NOT NULL,
    new_status VARCHAR(20) NOT NULL,
    note VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_module_suggestion_audit_suggestion FOREIGN KEY (suggestion_id) REFERENCES system_suggestions(id),
    CONSTRAINT fk_module_suggestion_audit_admin FOREIGN KEY (admin_user_id) REFERENCES users(id),
    INDEX idx_module_suggestion_audit_suggestion_created (suggestion_id, created_at)
);
