package com.kamonity;

import com.kamonity.model.User;
import com.kamonity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:spaces-core-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false","spaces.datasource.url=jdbc:h2:mem:spaces-module-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spaces.datasource.driver-class-name=org.h2.Driver"})
class SpacesModuleIntegrationTest {
 @Autowired MockMvc mvc;
 @Autowired UserRepository users;
 @Autowired @Qualifier("spacesJdbcTemplate") JdbcTemplate spaces;
 private User member;
 private UsernamePasswordAuthenticationToken auth;

 @BeforeEach void schema(){
  spaces.execute("CREATE TABLE IF NOT EXISTS space_listings(id BIGINT AUTO_INCREMENT PRIMARY KEY,owner_user_id BIGINT NOT NULL,title VARCHAR(120) NOT NULL,location VARCHAR(180) NOT NULL,description VARCHAR(4000) NOT NULL,space_type VARCHAR(32) NOT NULL,bedrooms INT NOT NULL,monthly_rent_ugx BIGINT NOT NULL,status VARCHAR(16) NOT NULL DEFAULT 'AVAILABLE',created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
  spaces.execute("DELETE FROM space_listings");
  member=users.findByEmail("member1@demo.kommunity.local").orElseThrow();
  auth=new UsernamePasswordAuthenticationToken(member,null,List.of(new SimpleGrantedAuthority("ROLE_USER")));
 }

 @Test void spacesListingsUseSharedAuthenticatedIdentityAndSeparateDatasource()throws Exception{
  mvc.perform(get("/api/v1/spaces/listings")).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/v1/spaces/listings").with(authentication(auth)).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"Sunny apartment\",\"location\":\"Kampala\",\"description\":\"Bright apartment close to transit\",\"spaceType\":\"APARTMENT\",\"bedrooms\":2,\"monthlyRentUgx\":850000}"))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.ownerUserId").value(member.getId())).andExpect(jsonPath("$.monthlyRentUgx").value(850000));
  mvc.perform(get("/api/v1/spaces/listings?q=Kampala").with(authentication(auth))).andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Sunny apartment"));
  mvc.perform(delete("/api/v1/spaces/listings/1").with(authentication(auth))).andExpect(status().isNoContent());
  org.junit.jupiter.api.Assertions.assertEquals(0,spaces.queryForObject("SELECT COUNT(*) FROM space_listings",Integer.class));
 }
}
