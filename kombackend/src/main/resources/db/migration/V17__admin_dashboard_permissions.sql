ALTER TABLE post_reports
    ADD COLUMN review_status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    ADD COLUMN reviewed_at TIMESTAMP(6) NULL,
    ADD COLUMN reviewed_by_user_id BIGINT NULL,
    ADD CONSTRAINT fk_post_report_reviewer FOREIGN KEY (reviewed_by_user_id) REFERENCES users(id);

CREATE INDEX idx_post_reports_review_status ON post_reports(review_status, created_at);

CREATE TABLE user_admin_permissions (
    user_id BIGINT NOT NULL,
    permission_code VARCHAR(50) NOT NULL,
    granted_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    granted_by_user_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, permission_code),
    CONSTRAINT fk_admin_permission_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_admin_permission_granter FOREIGN KEY (granted_by_user_id) REFERENCES users(id)
);
