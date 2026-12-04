package com.kamonity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:follow-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false"})
class UserFollowIntegrationTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired JdbcTemplate jdbc;
 @Test void firstFollowAwardsOnePointAndDuplicateDoesNotAwardAnother()throws Exception{
  long follower=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class);
  long target=jdbc.queryForObject("SELECT id FROM users WHERE email='member2@demo.kommunity.local'",Long.class);
  String followerName=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,follower);
  jdbc.update("INSERT INTO user_follows(follower_user_id,followed_user_id,notify_posts,notify_comments,notify_votes,notify_reports,created_at) VALUES(?,?,TRUE,TRUE,TRUE,TRUE,CURRENT_TIMESTAMP)",follower,target);
  mvc.perform(get("/api/v1/users/"+target+"/followers").with(SecurityMockMvcRequestPostProcessors.user(followerName).roles("USER"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(follower)).andExpect(jsonPath("$[0].name").value(followerName));
  mvc.perform(get("/api/v1/users/"+follower+"/following").with(SecurityMockMvcRequestPostProcessors.user(followerName).roles("USER"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(target));
  jdbc.update("DELETE FROM user_follows WHERE follower_user_id=? AND followed_user_id=?",follower,target);
  int before=jdbc.queryForObject("SELECT points FROM users WHERE id=?",Integer.class,target);
  var auth=SecurityMockMvcRequestPostProcessors.user(followerName).roles("USER");
  String first=mvc.perform(post("/api/v1/users/"+target+"/follow").with(auth)).andExpect(status().isOk()).andExpect(jsonPath("$.followerCount").value(1)).andExpect(jsonPath("$.following").value(true)).andReturn().getResponse().getContentAsString();
  mvc.perform(post("/api/v1/users/"+target+"/follow").with(auth)).andExpect(status().isOk()).andExpect(jsonPath("$.followerCount").value(1));
  assertEquals(before+1,jdbc.queryForObject("SELECT points FROM users WHERE id=?",Integer.class,target));
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM user_follows WHERE follower_user_id=? AND followed_user_id=?",Integer.class,follower,target));
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM point_transactions WHERE reason='USER_FOLLOWED' AND actor_user_id=? AND recipient_user_id=?",Integer.class,follower,target));
  mvc.perform(get("/api/v1/users/"+target+"/follow-stats").with(auth)).andExpect(status().isOk()).andExpect(jsonPath("$.following").value(true)).andExpect(jsonPath("$.followerCount").value(1));
  mvc.perform(delete("/api/v1/users/"+target+"/follow").with(auth)).andExpect(status().isOk()).andExpect(jsonPath("$.following").value(false)).andExpect(jsonPath("$.followerCount").value(0));
  assertEquals(before,jdbc.queryForObject("SELECT points FROM users WHERE id=?",Integer.class,target));
 }
}
