package com.kamonity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:events-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false"})
class EventWorkflowIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate db; @Autowired ObjectMapper json;
 @BeforeEach void schema(){
  db.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(500)");
  db.execute("CREATE TABLE IF NOT EXISTS events(id BIGINT AUTO_INCREMENT PRIMARY KEY,owner_id BIGINT,title VARCHAR(100),description VARCHAR(2000),location VARCHAR(150),starts_at TIMESTAMP,ends_at TIMESTAMP,status VARCHAR(32) DEFAULT 'UPCOMING',going_count INT DEFAULT 0,maybe_count INT DEFAULT 0,attended_count INT DEFAULT 0,date_changes INT DEFAULT 0,report_count INT DEFAULT 0,points_frozen BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,deleted_at TIMESTAMP)");
  db.execute("CREATE TABLE IF NOT EXISTS event_media(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,media_asset_id BIGINT,sort_order INT)");
  db.execute("CREATE TABLE IF NOT EXISTS event_tags(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,tag VARCHAR(50),UNIQUE(event_id,tag))");
  db.execute("CREATE TABLE IF NOT EXISTS event_responses(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,user_id BIGINT,response VARCHAR(24),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(event_id,user_id))");
  db.execute("CREATE TABLE IF NOT EXISTS event_comments(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,author_id BIGINT,body VARCHAR(1000),phase VARCHAR(24),status VARCHAR(32) DEFAULT 'ACTIVE',report_count INT DEFAULT 0,points_frozen BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,deleted_at TIMESTAMP)");
  db.execute("CREATE TABLE IF NOT EXISTS event_hidden(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,user_id BIGINT,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(event_id,user_id))");
  db.execute("CREATE TABLE IF NOT EXISTS event_shares(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,user_id BIGINT,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(event_id,user_id))");
  db.execute("CREATE TABLE IF NOT EXISTS event_reports(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,comment_id BIGINT,reporter_id BIGINT,reason_code VARCHAR(40),details VARCHAR(1000),review_status VARCHAR(20) DEFAULT 'OPEN',points_deducted DECIMAL(12,1) DEFAULT 0,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
  db.execute("CREATE TABLE IF NOT EXISTS events(id BIGINT AUTO_INCREMENT PRIMARY KEY,owner_id BIGINT,title VARCHAR(100),description VARCHAR(2000),location VARCHAR(150),starts_at TIMESTAMP,ends_at TIMESTAMP,status VARCHAR(32) DEFAULT 'UPCOMING',going_count INT DEFAULT 0,maybe_count INT DEFAULT 0,attended_count INT DEFAULT 0,date_changes INT DEFAULT 0,report_count INT DEFAULT 0,points_frozen BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,deleted_at TIMESTAMP)");
 }
 @Test void requiresReadyMediaAppliesResponsePointsAndFreezesAfterExpiry()throws Exception{
  long owner=db.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class),responder=db.queryForObject("SELECT id FROM users WHERE email='member2@demo.kommunity.local'",Long.class);
  String ownerName=db.queryForObject("SELECT name FROM users WHERE id=?",String.class,owner),responderName=db.queryForObject("SELECT name FROM users WHERE id=?",String.class,responder);var ownerAuth=SecurityMockMvcRequestPostProcessors.user(ownerName).roles("USER");var responderAuth=SecurityMockMvcRequestPostProcessors.user(responderName).roles("USER");
  String body="{\"title\":\"Kampala community meetup\",\"description\":\"A community meetup with music, introductions and local networking.\",\"location\":\"Kampala\",\"startsAt\":\"2030-06-01T10:00:00Z\",\"mediaAssetIds\":[],\"tags\":[]}";
  mvc.perform(post("/api/v1/events").with(ownerAuth).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest()).andExpect(status().reason(org.hamcrest.Matchers.containsString("MEDIA_REQUIRED")));
  db.update("INSERT INTO media_assets(owner_user_id,media_type,storage_key,original_filename,content_type,status,size_bytes,like_count,report_count,share_count,comment_count,points_frozen,created_at,updated_at) VALUES(?,?,?,?,?,'READY',0,0,0,0,0,FALSE,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)",owner,"PHOTO","event-cover.jpg","event-cover.jpg","image/jpeg");
  long mediaId=db.queryForObject("SELECT id FROM media_assets WHERE storage_key='event-cover.jpg'",Long.class);
  mvc.perform(post("/api/v1/events").with(ownerAuth).contentType(MediaType.APPLICATION_JSON).content(body.replace("\"mediaAssetIds\":[]","\"mediaAssetIds\":["+mediaId+"]"))).andExpect(status().isOk()).andExpect(jsonPath("$.goingCount").value(0)).andExpect(jsonPath("$.commentCount").value(0)).andExpect(jsonPath("$.shareCount").value(0)).andExpect(jsonPath("$.reportCount").value(0));
  long id=db.queryForObject("SELECT id FROM events WHERE title='Kampala community meetup'",Long.class);
  mvc.perform(get("/api/v1/events/"+id+"/attendees").with(ownerAuth)).andExpect(status().isOk()).andExpect(jsonPath("$",org.hamcrest.Matchers.hasSize(0)));
  mvc.perform(put("/api/v1/events/"+id+"/response").with(ownerAuth).contentType(MediaType.APPLICATION_JSON).content("{\"response\":\"GOING\"}")).andExpect(status().isConflict());
  double before=db.queryForObject("SELECT points FROM users WHERE id=?",Double.class,owner);
  mvc.perform(put("/api/v1/events/"+id+"/response").with(responderAuth).contentType(MediaType.APPLICATION_JSON).content("{\"response\":\"MAYBE\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.maybeCount").value(1));
  org.junit.jupiter.api.Assertions.assertEquals(before+.5,db.queryForObject("SELECT points FROM users WHERE id=?",Double.class,owner),.001);
  mvc.perform(put("/api/v1/events/"+id+"/response").with(responderAuth).contentType(MediaType.APPLICATION_JSON).content("{\"response\":\"GOING\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.goingCount").value(1)).andExpect(jsonPath("$.maybeCount").value(0));
  mvc.perform(get("/api/v1/events/"+id+"/attendees").with(ownerAuth)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(responder)).andExpect(jsonPath("$[0].response").value("GOING"));
  mvc.perform(get("/api/v1/events/"+id+"/attendees").with(responderAuth)).andExpect(status().isForbidden());
  org.junit.jupiter.api.Assertions.assertEquals(before+1,db.queryForObject("SELECT points FROM users WHERE id=?",Double.class,owner),.001);
  db.update("UPDATE events SET ends_at=? WHERE id=?",java.sql.Timestamp.from(java.time.Instant.now().minusSeconds(86400)),id);
  mvc.perform(get("/api/v1/events").with(ownerAuth)).andExpect(status().isOk()).andExpect(jsonPath("$[0].commentCount").value(0)).andExpect(jsonPath("$[0].shareCount").value(0)).andExpect(jsonPath("$[0].reportCount").value(0));
  org.junit.jupiter.api.Assertions.assertEquals("PAST",db.queryForObject("SELECT status FROM events WHERE id=?",String.class,id));org.junit.jupiter.api.Assertions.assertEquals(1,db.queryForObject("SELECT attended_count FROM events WHERE id=?",Integer.class,id));
  mvc.perform(put("/api/v1/events/"+id+"/response").with(responderAuth).contentType(MediaType.APPLICATION_JSON).content("{\"response\":\"MAYBE\"}")).andExpect(status().isConflict());
 }
}
