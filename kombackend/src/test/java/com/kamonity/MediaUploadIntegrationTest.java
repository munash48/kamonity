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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes=KomBackendApplication.class)
@AutoConfigureMockMvc
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:audio-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false","media.storage-dir=./target/audio-test-uploads","media.ffmpeg=C:/Users/NASH/AppData/Local/Microsoft/WinGet/Packages/Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe/ffmpeg-9.0.2-full_build/bin/ffmpeg.exe"})
class MediaUploadIntegrationTest {
 @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc;
 @Test void repeatedEventPhotoUploadReusesReadyAsset()throws Exception{
  long userId=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class);
  String name=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,userId);
  byte[] photoBytes=java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/pS8AAAAASUVORK5CYII=");
  var photo=new MockMultipartFile("file","event.png","image/png",photoBytes);
  var first=mvc.perform(multipart("/api/v1/media/upload").file(photo).param("userId",Long.toString(userId)).param("kind","photo").with(SecurityMockMvcRequestPostProcessors.user(name).roles("USER")))
    .andExpect(status().isOk()).andExpect(jsonPath("$.type").value("PHOTO")).andReturn();
  long id=jdbc.queryForObject("SELECT id FROM media_assets WHERE media_type='PHOTO' ORDER BY id DESC LIMIT 1",Long.class);
  for(int attempt=0;attempt<40&&"PROCESSING".equals(jdbc.queryForObject("SELECT status FROM media_assets WHERE id=?",String.class,id));attempt++)Thread.sleep(100);
  org.junit.jupiter.api.Assertions.assertEquals("READY",jdbc.queryForObject("SELECT status FROM media_assets WHERE id=?",String.class,id));
  mvc.perform(multipart("/api/v1/media/upload").file(photo).param("userId",Long.toString(userId)).param("kind","photo").with(SecurityMockMvcRequestPostProcessors.user(name).roles("USER")))
    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.status").value("READY"));
  jdbc.execute("ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(500)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS events(id BIGINT AUTO_INCREMENT PRIMARY KEY,owner_id BIGINT,title VARCHAR(100),description VARCHAR(2000),location VARCHAR(150),starts_at TIMESTAMP,ends_at TIMESTAMP,status VARCHAR(32) DEFAULT 'UPCOMING',going_count INT DEFAULT 0,maybe_count INT DEFAULT 0,attended_count INT DEFAULT 0,date_changes INT DEFAULT 0,report_count INT DEFAULT 0,points_frozen BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,deleted_at TIMESTAMP)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS event_media(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,media_asset_id BIGINT,sort_order INT)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS event_comments(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,author_id BIGINT,body VARCHAR(1000),phase VARCHAR(24),status VARCHAR(32) DEFAULT 'ACTIVE',report_count INT DEFAULT 0,points_frozen BOOLEAN DEFAULT FALSE,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,deleted_at TIMESTAMP)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS event_tags(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,tag VARCHAR(50),UNIQUE(event_id,tag))");
  jdbc.execute("CREATE TABLE IF NOT EXISTS event_responses(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,user_id BIGINT,response VARCHAR(24),created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(event_id,user_id))");
  jdbc.execute("CREATE TABLE IF NOT EXISTS event_shares(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,user_id BIGINT,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,UNIQUE(event_id,user_id))");
  jdbc.execute("CREATE TABLE IF NOT EXISTS event_reports(id BIGINT AUTO_INCREMENT PRIMARY KEY,event_id BIGINT,comment_id BIGINT,reporter_id BIGINT,reason_code VARCHAR(40),details VARCHAR(1000),review_status VARCHAR(20) DEFAULT 'OPEN',points_deducted DECIMAL(12,1) DEFAULT 0,created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
  String payload=String.format(java.util.Locale.ROOT,"{\"title\":\"Photo upload event test\",\"description\":\"This event verifies a freshly uploaded photo can be attached and published.\",\"location\":\"Kampala\",\"startsAt\":\"2030-06-01T10:00:00Z\",\"mediaAssetIds\":[%d],\"tags\":[]}",id);
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/events").contentType(org.springframework.http.MediaType.APPLICATION_JSON).content(payload).with(SecurityMockMvcRequestPostProcessors.user(name).roles("USER")))
    .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Photo upload event test")).andExpect(jsonPath("$.media[0].id").value(id));
 }
 @Test void acceptsSupportedAudioAsReadyMediaForAnAuthenticatedUser()throws Exception{
  long userId=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class);
  String name=jdbc.queryForObject("SELECT name FROM users WHERE id=?",String.class,userId);
  byte[] audioBytes=new byte[12044];audioBytes[0]='R';audioBytes[1]='I';audioBytes[2]='F';audioBytes[3]='F';int dataSize=audioBytes.length-8;audioBytes[4]=(byte)dataSize;audioBytes[5]=(byte)(dataSize>>8);audioBytes[6]=(byte)(dataSize>>16);audioBytes[7]=(byte)(dataSize>>24);audioBytes[8]='W';audioBytes[9]='A';audioBytes[10]='V';audioBytes[11]='E';audioBytes[12]='f';audioBytes[13]='m';audioBytes[14]='t';audioBytes[15]=' ';audioBytes[16]=16;audioBytes[20]=1;audioBytes[22]=1;audioBytes[24]=0x40;audioBytes[25]=0x1f;audioBytes[28]=(byte)0x80;audioBytes[29]=0x3e;audioBytes[32]=2;audioBytes[34]=16;audioBytes[36]='d';audioBytes[37]='a';audioBytes[38]='t';audioBytes[39]='a';int payload=audioBytes.length-44;audioBytes[40]=(byte)payload;audioBytes[41]=(byte)(payload>>8);audioBytes[42]=(byte)(payload>>16);audioBytes[43]=(byte)(payload>>24);var audio=new MockMultipartFile("file","voice.wav","audio/wav",audioBytes);
  var first=mvc.perform(multipart("/api/v1/media/upload").file(audio).param("userId",Long.toString(userId)).param("kind","audio").with(SecurityMockMvcRequestPostProcessors.user(name).roles("USER")))
    .andExpect(status().isOk()).andExpect(jsonPath("$.type").value("AUDIO")).andReturn();
  long id=jdbc.queryForObject("SELECT id FROM media_assets WHERE media_type='AUDIO' ORDER BY id DESC LIMIT 1",Long.class);
  mvc.perform(multipart("/api/v1/media/upload").file(audio).param("userId",Long.toString(userId)).param("kind","audio").with(SecurityMockMvcRequestPostProcessors.user(name).roles("USER")))
    .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
  for(int attempt=0;attempt<40&&"PROCESSING".equals(jdbc.queryForObject("SELECT status FROM media_assets WHERE id=?",String.class,id));attempt++)Thread.sleep(250);
  org.junit.jupiter.api.Assertions.assertEquals("READY",jdbc.queryForObject("SELECT status FROM media_assets WHERE id=?",String.class,id));
  org.junit.jupiter.api.Assertions.assertEquals(64,jdbc.queryForObject("SELECT bitrate_kbps FROM media_assets WHERE id=?",Integer.class,id));
 }
}
