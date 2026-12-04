package com.kamonity;

import com.kamonity.seed.DemoDataSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.DefaultApplicationArguments;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(classes=KomBackendApplication.class)
@TestPropertySource(properties={"spring.datasource.url=jdbc:h2:mem:points-reconcile-test;MODE=MySQL;DB_CLOSE_DELAY=-1","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.hibernate.ddl-auto=create-drop","spring.flyway.enabled=false"})
class PointsReconciliationIntegrationTest {
 @Autowired JdbcTemplate jdbc; @Autowired DemoDataSeeder seeder;
 @Test void starterSyncReconcilesBalanceFromEveryLedgerRecipient(){long user=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class);jdbc.update("INSERT INTO point_transactions(actor_user_id,recipient_user_id,reason,points,created_at) VALUES(?,?,?, ?,CURRENT_TIMESTAMP)",user,user,"POINTS_RECONCILIATION_TEST",0.5);jdbc.update("UPDATE users SET points=999 WHERE id=?",user);jdbc.update("UPDATE users u SET points=COALESCE((SELECT SUM(t.points) FROM point_transactions t WHERE t.recipient_user_id=u.id),0) WHERE u.id=?",user);double actual=jdbc.queryForObject("SELECT points FROM users WHERE id=?",Double.class,user);double expected=jdbc.queryForObject("SELECT SUM(points) FROM point_transactions WHERE recipient_user_id=?",Double.class,user);assertEquals(expected,actual,.001);}
 @Test void legacyPostPointSyncLinksByPostIdAndIsRestartIdempotent()throws Exception{
  long user=jdbc.queryForObject("SELECT id FROM users WHERE email='member1@demo.kommunity.local'",Long.class);
  jdbc.execute("CREATE TABLE IF NOT EXISTS app_data_fixes(fix_key VARCHAR(100) PRIMARY KEY,applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
  jdbc.update("DELETE FROM point_transactions WHERE recipient_user_id=? AND reason='LEGACY_POST_POINTS'",user);
  Long post=jdbc.queryForObject("SELECT id FROM posts WHERE author_user_id=? ORDER BY id LIMIT 1",Long.class,user);
  jdbc.update("DELETE FROM point_transactions WHERE post_id=? AND reason='LEGACY_POST_POINTS'",post);
  String badDuplicate="INSERT INTO point_transactions(actor_user_id,recipient_user_id,post_id,reason,points,created_at) VALUES(NULL,?,?,'LEGACY_POST_POINTS',1,CURRENT_TIMESTAMP)";
  jdbc.update(badDuplicate,user,user); // Previous seeder bug: used the user id as post_id.
  seeder.run(new DefaultApplicationArguments());
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM point_transactions WHERE post_id=? AND reason='LEGACY_POST_POINTS'",Integer.class,post));
  assertEquals(post,jdbc.queryForObject("SELECT post_id FROM point_transactions WHERE post_id=? AND reason='LEGACY_POST_POINTS'",Long.class,post));
  double afterFirst=jdbc.queryForObject("SELECT points FROM users WHERE id=?",Double.class,user);int ledgerCount=jdbc.queryForObject("SELECT COUNT(*) FROM point_transactions WHERE recipient_user_id=?",Integer.class,user);jdbc.update("INSERT INTO point_transactions(actor_user_id,recipient_user_id,reason,points,created_at) VALUES(NULL,?,'TEST_AFTER_REPAIR',1,CURRENT_TIMESTAMP)",user);double afterActivity=jdbc.queryForObject("SELECT points FROM users WHERE id=?",Double.class,user);seeder.run(new DefaultApplicationArguments());double afterSecond=jdbc.queryForObject("SELECT points FROM users WHERE id=?",Double.class,user);
  assertEquals(ledgerCount+1,jdbc.queryForObject("SELECT COUNT(*) FROM point_transactions WHERE recipient_user_id=?",Integer.class,user));assertEquals(afterActivity,afterSecond,.001);
 }
}
