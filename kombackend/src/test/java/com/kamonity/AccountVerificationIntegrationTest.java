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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:verification-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false"})
class AccountVerificationIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc;
 @BeforeEach void schema(){jdbc.execute("CREATE TABLE IF NOT EXISTS account_verification_requests(id BIGINT AUTO_INCREMENT PRIMARY KEY,user_id BIGINT,payment_method VARCHAR(24),transaction_id VARCHAR(120),amount_ugx BIGINT DEFAULT 10000,status VARCHAR(16) DEFAULT 'PENDING',subscription_term VARCHAR(16) DEFAULT 'MONTHLY',requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,reviewed_at TIMESTAMP,expires_at TIMESTAMP,reviewed_by_user_id BIGINT,admin_note VARCHAR(500),UNIQUE(transaction_id))");jdbc.execute("CREATE TABLE IF NOT EXISTS user_follows(follow_id BIGINT AUTO_INCREMENT PRIMARY KEY,follower_user_id BIGINT,followed_user_id BIGINT,notify_posts BOOLEAN DEFAULT TRUE,notify_comments BOOLEAN DEFAULT TRUE,notify_votes BOOLEAN DEFAULT TRUE,notify_reports BOOLEAN DEFAULT TRUE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(follower_user_id,followed_user_id))");}
 @Test void monthlyVerificationNeedsPaymentReferenceAndAdminApproval()throws Exception{
  long member=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class),admin=jdbc.queryForObject("SELECT id FROM users WHERE email='member3@demo.kommunity.local'",Long.class);jdbc.update("UPDATE users SET role='ADMIN' WHERE id=?",admin);
  String memberName=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,member),adminName=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,admin);
  var memberAuth=SecurityMockMvcRequestPostProcessors.user(memberName).roles("USER");var adminAuth=SecurityMockMvcRequestPostProcessors.user(adminName).roles("ADMIN");
  mvc.perform(post("/api/v1/users/me/verification").with(memberAuth).contentType(MediaType.APPLICATION_JSON).content("{\"paymentMethod\":\"MOBILE_MONEY\"}"))
    .andExpect(status().isBadRequest());
  mvc.perform(post("/api/v1/users/me/verification").with(memberAuth).contentType(MediaType.APPLICATION_JSON).content("{\"paymentMethod\":\"MOBILE_MONEY\",\"transactionId\":\"MM-2026-001\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.amountUgx").value(10000)).andExpect(jsonPath("$.subscriptionTerm").value("MONTHLY")).andExpect(jsonPath("$.status").value("PENDING"));
  mvc.perform(post("/api/v1/users/me/verification").with(memberAuth).contentType(MediaType.APPLICATION_JSON).content("{\"paymentMethod\":\"BANK_TRANSFER\"}"))
    .andExpect(status().isConflict());
  long id=jdbc.queryForObject("SELECT id FROM account_verification_requests WHERE user_id=?",Long.class,member);
  mvc.perform(patch("/api/v1/admin/dashboard/verifications/"+id).with(adminAuth).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED")).andExpect(jsonPath("$.subscriptionTerm").value("MONTHLY")).andExpect(jsonPath("$.expiresAt").isNotEmpty());
  mvc.perform(get("/api/v1/users/"+member+"/public-profile")).andExpect(status().isOk()).andExpect(jsonPath("$.verified").value(true));
  mvc.perform(get("/api/v1/users/me/verification").with(memberAuth)).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("APPROVED"));
  mvc.perform(get("/api/v1/admin/dashboard/verifications").with(adminAuth)).andExpect(status().isOk()).andExpect(jsonPath("$",org.hamcrest.Matchers.hasSize(0)));
 }
 @Test void annualVerificationExpiresAfterOneYearAndUsesAnnualFee()throws Exception{
  long member=jdbc.queryForObject("SELECT id FROM users WHERE email='member2@demo.kommunity.local'",Long.class),admin=jdbc.queryForObject("SELECT id FROM users WHERE email='member3@demo.kommunity.local'",Long.class);jdbc.update("UPDATE users SET role='ADMIN' WHERE id=?",admin);
  String memberName=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,member),adminName=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,admin);
  var memberAuth=SecurityMockMvcRequestPostProcessors.user(memberName).roles("USER");var adminAuth=SecurityMockMvcRequestPostProcessors.user(adminName).roles("ADMIN");
  mvc.perform(post("/api/v1/users/me/verification").with(memberAuth).contentType(MediaType.APPLICATION_JSON).content("{\"paymentMethod\":\"BANK_TRANSFER\",\"subscriptionTerm\":\"ANNUAL\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.amountUgx").value(120000)).andExpect(jsonPath("$.subscriptionTerm").value("ANNUAL"));
  long id=jdbc.queryForObject("SELECT id FROM account_verification_requests WHERE user_id=?",Long.class,member);
  mvc.perform(patch("/api/v1/admin/dashboard/verifications/"+id).with(adminAuth).contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"APPROVED\"}"))
    .andExpect(status().isOk()).andExpect(jsonPath("$.subscriptionTerm").value("ANNUAL"));
  java.util.Map<String,Object> dates=jdbc.queryForMap("SELECT reviewed_at,expires_at FROM account_verification_requests WHERE id=?",id);
  java.time.Instant reviewed=toInstant(dates.get("reviewed_at")),expires=toInstant(dates.get("expires_at"));
  org.junit.jupiter.api.Assertions.assertEquals(365,java.time.Duration.between(reviewed,expires).toDays());
 }
 private java.time.Instant toInstant(Object value){if(value instanceof java.sql.Timestamp timestamp)return timestamp.toInstant();if(value instanceof java.time.OffsetDateTime offset)return offset.toInstant();if(value instanceof java.time.LocalDateTime local)return local.toInstant(java.time.ZoneOffset.UTC);throw new IllegalArgumentException("Unexpected date type: "+value.getClass());}
}
