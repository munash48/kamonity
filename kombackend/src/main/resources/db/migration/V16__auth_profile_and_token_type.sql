ALTER TABLE auth_sessions MODIFY COLUMN token_hash VARCHAR(64) NOT NULL;

CREATE TABLE user_profiles (
    user_id BIGINT NOT NULL PRIMARY KEY,
    date_of_birth DATE NULL,
    gender VARCHAR(40) NULL,
    country VARCHAR(80) NULL,
    district_or_city VARCHAR(120) NULL,
    occupation VARCHAR(80) NULL,
    bio VARCHAR(300) NULL,
    interest_tags VARCHAR(500) NULL,
    avatar_url VARCHAR(500) NULL,
    completed_at TIMESTAMP(6) NULL,
    CONSTRAINT fk_user_profile_user FOREIGN KEY(user_id) REFERENCES users(id)
);
