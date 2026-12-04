package com.kamonity;

import com.kamonity.service.PointsRealtimePublisher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(classes=KomBackendApplication.class)
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:points-realtime-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false"})
class PointsRealtimeIntegrationTest {
 @Autowired JdbcTemplate jdbc; @Autowired PointsRealtimePublisher publisher; @Autowired org.springframework.transaction.PlatformTransactionManager manager;
 @Test void updateIsDeferredUntilTransactionCommit(){long user=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class);var committed=new java.util.concurrent.atomic.AtomicBoolean(false);new TransactionTemplate(manager).execute(status->{org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(new org.springframework.transaction.support.TransactionSynchronization(){@Override public void afterCommit(){committed.set(true);}});publisher.publishAfterCommit(user,42.5);org.junit.jupiter.api.Assertions.assertFalse(committed.get());return null;});org.junit.jupiter.api.Assertions.assertTrue(committed.get());}
}
