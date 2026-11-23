ALTER TABLE adverts
    ADD COLUMN title VARCHAR(100) NULL,
    ADD COLUMN description VARCHAR(500) NULL,
    ADD COLUMN last_modified_by BIGINT NULL,
    ADD COLUMN last_modified_date DATETIME(6) NULL,
    ADD COLUMN rejected_at DATETIME(6) NULL,
    ADD COLUMN active_flag BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN deleted_at DATETIME(6) NULL,
    ADD COLUMN supersedes_id BIGINT NULL,
    ADD COLUMN approval_version INT NOT NULL DEFAULT 1,
    ADD CONSTRAINT fk_advert_modified_by FOREIGN KEY (last_modified_by) REFERENCES users(id),
    ADD CONSTRAINT fk_advert_supersedes FOREIGN KEY (supersedes_id) REFERENCES adverts(id),
    ADD INDEX idx_advert_owner_status_active (owner_id, status, active_flag, created_at);

UPDATE adverts SET title=COALESCE(line1,'Advertisement'), description=TRIM(CONCAT_WS(' ',line2,line3));
