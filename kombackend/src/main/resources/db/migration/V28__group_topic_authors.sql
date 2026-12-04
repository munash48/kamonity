ALTER TABLE community_group_topics ADD COLUMN author_id BIGINT NULL AFTER group_id;
UPDATE community_group_topics t JOIN community_groups g ON g.id=t.group_id SET t.author_id=g.owner_id WHERE t.author_id IS NULL;
ALTER TABLE community_group_topics MODIFY author_id BIGINT NOT NULL;
ALTER TABLE community_group_topics ADD CONSTRAINT fk_group_topic_author FOREIGN KEY(author_id) REFERENCES users(id);
CREATE INDEX idx_group_topic_author ON community_group_topics(author_id,status);
