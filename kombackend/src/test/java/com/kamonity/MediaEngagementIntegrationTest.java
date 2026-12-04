package com.kamonity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:media-engagement-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false","media.storage-dir=./target/media-engagement-uploads"})
class MediaEngagementIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc;
 @BeforeEach void createMediaEngagementSchema(){jdbc.execute("CREATE TABLE IF NOT EXISTS media_likes(id BIGINT AUTO_INCREMENT PRIMARY KEY,media_asset_id BIGINT NOT NULL,user_id BIGINT NOT NULL,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(media_asset_id,user_id))");jdbc.execute("CREATE TABLE IF NOT EXISTS media_shares(id BIGINT AUTO_INCREMENT PRIMARY KEY,media_asset_id BIGINT NOT NULL,user_id BIGINT NOT NULL,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(media_asset_id,user_id))");jdbc.execute("CREATE TABLE IF NOT EXISTS media_comments(id BIGINT AUTO_INCREMENT PRIMARY KEY,media_asset_id BIGINT NOT NULL,author_id BIGINT NOT NULL,body VARCHAR(500) NOT NULL,status VARCHAR(32) DEFAULT 'ACTIVE',report_count INT DEFAULT 0,points_frozen BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,deleted_at TIMESTAMP NULL)");jdbc.execute("CREATE TABLE IF NOT EXISTS media_reports(id BIGINT AUTO_INCREMENT PRIMARY KEY,media_asset_id BIGINT NOT NULL,comment_id BIGINT NULL,target_id BIGINT AS (COALESCE(comment_id,0)),reporter_id BIGINT NOT NULL,reason_code VARCHAR(40) NOT NULL,details VARCHAR(1000),points_deducted DECIMAL(4,1) DEFAULT 0,review_status VARCHAR(20) DEFAULT 'OPEN',reviewed_by_user_id BIGINT,reviewed_at TIMESTAMP NULL,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(media_asset_id,target_id,reporter_id))");}
 @Test void rejectsNonAudioPodcastLinks()throws Exception{
  String ownerName=jdbc.queryForObject("SELECT name FROM users WHERE email='member1@demo.kommunity.local'",String.class);
  mvc.perform(post("/api/v1/media/audio-link").contentType("application/json").content("{\"title\":\"Bad link\",\"url\":\"https://example.com/page.html\"}").with(SecurityMockMvcRequestPostProcessors.user(ownerName).roles("USER")))
    .andExpect(status().isBadRequest());
 }
 @Test void likesSharesAndCommentsUpdateCountsAndPointsAndRefuseRepeatedShare()throws Exception{
  long owner=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class),actor=jdbc.queryForObject("SELECT id FROM users WHERE email='member2@demo.kommunity.local'",Long.class);
  String actorName=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,actor);
  jdbc.update("INSERT INTO media_assets(owner_user_id,media_type,storage_key,original_filename,content_type,status,size_bytes,content_hash,like_count,report_count,share_count,comment_count,points_frozen,created_at,updated_at) VALUES(?, 'PHOTO', 'engagement.jpg','photo.jpg','image/jpeg','READY',123,'a',0,0,0,0,FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",owner);
  long item=jdbc.queryForObject("SELECT id FROM media_assets WHERE storage_key='engagement.jpg'",Long.class);double points=jdbc.queryForObject("SELECT points FROM users WHERE id=?",Double.class,owner);
  mvc.perform(put("/api/v1/media/{id}/like",item).with(SecurityMockMvcRequestPostProcessors.user(actorName).roles("USER"))).andExpect(status().isOk()).andExpect(jsonPath("$.likeCount").value(1)).andExpect(jsonPath("$.liked").value(true));
  mvc.perform(put("/api/v1/media/{id}/like",item).with(SecurityMockMvcRequestPostProcessors.user(actorName).roles("USER"))).andExpect(status().isConflict());
  mvc.perform(post("/api/v1/media/{id}/share",item).with(SecurityMockMvcRequestPostProcessors.user(actorName).roles("USER"))).andExpect(status().isOk()).andExpect(jsonPath("$.shareCount").value(1));
  mvc.perform(post("/api/v1/media/{id}/share",item).with(SecurityMockMvcRequestPostProcessors.user(actorName).roles("USER"))).andExpect(status().isConflict());
  mvc.perform(post("/api/v1/media/{id}/comments",item).contentType("application/json").content("{\"body\":\"<b>Hello</b> world\"}").with(SecurityMockMvcRequestPostProcessors.user(actorName).roles("USER"))).andExpect(status().isOk()).andExpect(jsonPath("$.body").value("Hello world"));
  org.junit.jupiter.api.Assertions.assertEquals(points+1.5,jdbc.queryForObject("SELECT points FROM users WHERE id=?",Double.class,owner));
  org.junit.jupiter.api.Assertions.assertEquals(1,jdbc.queryForObject("SELECT like_count FROM media_assets WHERE id=?",Integer.class,item));
  org.junit.jupiter.api.Assertions.assertEquals(1,jdbc.queryForObject("SELECT share_count FROM media_assets WHERE id=?",Integer.class,item));
  org.junit.jupiter.api.Assertions.assertEquals(1,jdbc.queryForObject("SELECT comment_count FROM media_assets WHERE id=?",Integer.class,item));
 }
}
