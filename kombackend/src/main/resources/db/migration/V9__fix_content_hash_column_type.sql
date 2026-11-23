-- Fix column type for content_hash to match Hibernate expectation
ALTER TABLE user_content_hashes MODIFY content_hash VARCHAR(64) NOT NULL;