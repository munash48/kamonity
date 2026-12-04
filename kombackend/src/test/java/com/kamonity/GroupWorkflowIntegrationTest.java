package com.kamonity;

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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:groups-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false"})
class GroupWorkflowIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate db;
 @BeforeEach void schema(){
  db.execute("CREATE TABLE IF NOT EXISTS community_groups(id BIGINT AUTO_INCREMENT PRIMARY KEY,owner_id BIGINT,active_owner_id BIGINT GENERATED ALWAYS AS (CASE WHEN status='DELETED' THEN NULL ELSE owner_id END),name VARCHAR(60),name_normalized VARCHAR(60),description VARCHAR(300),status VARCHAR(24) DEFAULT 'ACTIVE',member_count INT DEFAULT 1,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,deleted_at TIMESTAMP,rename_at TIMESTAMP,UNIQUE(active_owner_id),UNIQUE(name_normalized))");
  db.execute("CREATE TABLE IF NOT EXISTS community_group_members(id BIGINT AUTO_INCREMENT PRIMARY KEY,group_id BIGINT,user_id BIGINT,role VARCHAR(16),joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,left_at TIMESTAMP,UNIQUE(group_id,user_id))");
  db.execute("CREATE TABLE IF NOT EXISTS community_group_rejections(id BIGINT AUTO_INCREMENT PRIMARY KEY,group_id BIGINT,user_id BIGINT,active BOOLEAN DEFAULT TRUE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(group_id,user_id))");
  db.execute("CREATE TABLE IF NOT EXISTS community_group_topics(id BIGINT AUTO_INCREMENT PRIMARY KEY,group_id BIGINT,author_id BIGINT,title VARCHAR(200),body VARCHAR(2000),status VARCHAR(24),stack_order INT,media_asset_id BIGINT,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,shown_at TIMESTAMP,edited_at TIMESTAMP,deleted_at TIMESTAMP)");
  db.execute("CREATE TABLE IF NOT EXISTS community_group_replies(id BIGINT AUTO_INCREMENT PRIMARY KEY,topic_id BIGINT,parent_id BIGINT,level INT,author_id BIGINT,body VARCHAR(1000),status VARCHAR(32) DEFAULT 'ACTIVE',report_count INT DEFAULT 0,points_frozen BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,edited_at TIMESTAMP,deleted_at TIMESTAMP)");
  db.execute("CREATE TABLE IF NOT EXISTS community_group_reactions(id BIGINT AUTO_INCREMENT PRIMARY KEY,target_id BIGINT,user_id BIGINT,reaction_value VARCHAR(12),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(target_id,user_id))");
  db.execute("CREATE TABLE IF NOT EXISTS community_group_reports(id BIGINT AUTO_INCREMENT PRIMARY KEY,group_id BIGINT,topic_id BIGINT,reply_id BIGINT,reporter_id BIGINT,reason_code VARCHAR(40),details VARCHAR(1000),review_status VARCHAR(20) DEFAULT 'OPEN',points_deducted DECIMAL(12,1) DEFAULT 0,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
 }
 @Test void createsGroupAndRestrictsAnswersToMembersAndOneReplyLevel()throws Exception{
  long owner=db.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class),visitor=db.queryForObject("SELECT id FROM users WHERE email='member2@demo.kommunity.local'",Long.class);
  String ownerName=db.queryForObject("SELECT name FROM users WHERE id=?",String.class,owner),visitorName=db.queryForObject("SELECT name FROM users WHERE id=?",String.class,visitor);
  var ownerAuth=user(ownerName).roles("USER");var visitorAuth=user(visitorName).roles("USER");double before=db.queryForObject("SELECT points FROM users WHERE id=?",Double.class,owner);
  mvc.perform(post("/api/v1/groups").with(ownerAuth).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Makers Circle\",\"description\":\"Local builders\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.memberCount").value(1));
  long gid=db.queryForObject("SELECT id FROM community_groups WHERE name='Makers Circle'",Long.class);
  org.junit.jupiter.api.Assertions.assertEquals(before+10,db.queryForObject("SELECT points FROM users WHERE id=?",Double.class,owner));
  mvc.perform(post("/api/v1/groups").with(ownerAuth).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Second group\"}")).andExpect(status().isConflict());
  mvc.perform(post("/api/v1/groups/"+gid+"/topics").with(ownerAuth).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"First question\",\"body\":\"Discuss\"}")).andExpect(status().isOk());
  long topic=db.queryForObject("SELECT id FROM community_group_topics WHERE group_id=?",Long.class,gid);
  org.junit.jupiter.api.Assertions.assertEquals(owner,db.queryForObject("SELECT author_id FROM community_group_topics WHERE id=?",Long.class,topic));
  mvc.perform(post("/api/v1/groups/"+gid+"/topics/"+topic+"/replies").with(visitorAuth).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"No membership\"}")).andExpect(status().isForbidden());
  mvc.perform(post("/api/v1/groups/"+gid+"/join").with(visitorAuth)).andExpect(status().isOk());
  mvc.perform(get("/api/v1/groups/"+gid+"/members").with(visitorAuth)).andExpect(status().isOk()).andExpect(jsonPath("$",org.hamcrest.Matchers.hasSize(2))).andExpect(jsonPath("$[?(@.role=='OWNER')]",org.hamcrest.Matchers.hasSize(1)));
  String outsiderName=db.queryForObject("SELECT name FROM users WHERE email='member3@demo.kommunity.local'",String.class);
  mvc.perform(get("/api/v1/groups/"+gid+"/members").with(SecurityMockMvcRequestPostProcessors.user(outsiderName).roles("USER"))).andExpect(status().isForbidden());
  mvc.perform(delete("/api/v1/groups/"+gid+"/topics/"+topic).with(visitorAuth)).andExpect(status().isForbidden());
  mvc.perform(post("/api/v1/groups/"+gid+"/topics/"+topic+"/report").with(ownerAuth).contentType(MediaType.APPLICATION_JSON).content("{\"reasonCode\":\"SPAM\"}")).andExpect(status().isConflict());
  mvc.perform(post("/api/v1/groups/"+gid+"/topics/"+topic+"/report").with(visitorAuth).contentType(MediaType.APPLICATION_JSON).content("{\"reasonCode\":\"SPAM\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.reported").value(true));
  String answer=mvc.perform(post("/api/v1/groups/"+gid+"/topics/"+topic+"/replies").with(visitorAuth).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"An answer\"}")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  long answerId=com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(answer).get("id").asLong();
  String child=mvc.perform(post("/api/v1/groups/"+gid+"/topics/"+topic+"/replies").with(visitorAuth).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"A reply\",\"parentId\":"+answerId+"}")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  long childId=com.fasterxml.jackson.databind.json.JsonMapper.builder().build().readTree(child).get("id").asLong();
  mvc.perform(post("/api/v1/groups/"+gid+"/topics/"+topic+"/replies").with(visitorAuth).contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"Too deep\",\"parentId\":"+childId+"}")).andExpect(status().isBadRequest());
  mvc.perform(delete("/api/v1/groups/"+gid+"/topics/"+topic).with(ownerAuth)).andExpect(status().isOk()).andExpect(jsonPath("$.deleted").value(true));
 }
}
