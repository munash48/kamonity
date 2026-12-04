package com.kamonity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:profile-avatar-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false","profile-photo.storage-dir=./target/profile-avatar-test"})
class ProfilePhotoIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc;
 @Test void uploadsAvatarPersistsUrlAndServesItToPublicProfileReaders()throws Exception{long id=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class);String name=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,id);BufferedImage image=new BufferedImage(24,24,BufferedImage.TYPE_INT_RGB);ByteArrayOutputStream bytes=new ByteArrayOutputStream();ImageIO.write(image,"png",bytes);var file=new MockMultipartFile("file","avatar.png","image/png",bytes.toByteArray());mvc.perform(multipart("/api/v1/users/me/avatar").file(file).with(SecurityMockMvcRequestPostProcessors.user(name).roles("USER"))).andExpect(status().isOk()).andExpect(jsonPath("$.avatarUrl").value("/api/v1/users/"+id+"/avatar"));mvc.perform(get("/api/v1/users/"+id+"/public-profile")).andExpect(status().isOk()).andExpect(jsonPath("$.avatarUrl").value("/api/v1/users/"+id+"/avatar"));mvc.perform(get("/api/v1/users/"+id+"/avatar")).andExpect(status().isOk()).andExpect(content().contentType("image/jpeg"));}
}
