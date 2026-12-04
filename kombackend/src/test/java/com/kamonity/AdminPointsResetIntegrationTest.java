package com.kamonity;

import com.kamonity.model.User;
import com.kamonity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:points-reset-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false"})
class AdminPointsResetIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired JdbcTemplate jdbc;
 @Autowired UserRepository users;
 @Autowired PasswordEncoder passwordEncoder;
 private User admin;
 private User member;
 private UsernamePasswordAuthenticationToken adminAuth;

 @BeforeEach void prepare(){
  admin=users.findByEmail("member3@demo.kommunity.local").orElseThrow();
  member=users.findByEmail("member1@demo.kommunity.local").orElseThrow();
  admin.setRole("ADMIN");admin.setPasswordHash(passwordEncoder.encode("Admin-Test-Password-902!"));users.save(admin);
  adminAuth=new UsernamePasswordAuthenticationToken(admin,null,List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
  jdbc.update("INSERT INTO point_transactions(actor_user_id,recipient_user_id,post_id,reason,points,created_at) VALUES(?, ?, NULL, 'POINTS_RESET_TEST', 7.5, CURRENT_TIMESTAMP)",admin.getId(),member.getId());
  Double ledger=jdbc.queryForObject("SELECT COALESCE(SUM(points),0) FROM point_transactions WHERE recipient_user_id=?",Double.class,member.getId());
  jdbc.update("UPDATE users SET points=? WHERE id=?",ledger,member.getId());
 }

 @Test void resetRequiresCorrectAdminPasswordAndZeroesBalancesAndLedger()throws Exception{
  mvc.perform(post("/api/v1/admin/dashboard/points/reset").with(authentication(adminAuth)).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"wrong-password\"}"))
   .andExpect(status().isUnauthorized());
  mvc.perform(post("/api/v1/admin/dashboard/points/reset").with(authentication(adminAuth)).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"Admin-Test-Password-902!\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.usersReset").isNumber());
  org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE points<>0",Integer.class));
  org.junit.jupiter.api.Assertions.assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM (SELECT recipient_user_id FROM point_transactions GROUP BY recipient_user_id HAVING SUM(points)<>0) point_totals",Integer.class));
  org.junit.jupiter.api.Assertions.assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM point_transactions WHERE recipient_user_id=? AND reason='ADMIN_POINTS_RESET'",Integer.class,member.getId())>0);
 }
}
