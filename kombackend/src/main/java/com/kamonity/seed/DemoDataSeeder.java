package com.kamonity.seed;

import com.kamonity.model.Post;
import com.kamonity.model.User;
import com.kamonity.repository.PostRepository;
import com.kamonity.repository.UserRepository;
import com.kamonity.model.PointTransaction;
import com.kamonity.repository.PointTransactionRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DemoDataSeeder implements ApplicationRunner {
    private final PostRepository posts;
    private final UserRepository usersRepo;
    private final JdbcTemplate jdbc;
    private final PointTransactionRepository pointTransactions;
    public DemoDataSeeder(PostRepository posts, UserRepository usersRepo, JdbcTemplate jdbc,PointTransactionRepository pointTransactions) { this.posts = posts; this.usersRepo = usersRepo; this.jdbc = jdbc; this.pointTransactions=pointTransactions; }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (posts.count() > 0 || usersRepo.count() > 0) { repairLegacyPointLedgerOnce(); return; }
        List<String> names = List.of("Jamor Kamm", "Amina Nansubuga", "David Okello", "Grace Nakato", "Brian Mugisha", "Sarah Atim", "Peter Lwanga", "Ruth Namusoke", "Joseph Kato", "Mariam Achieng");
        List<String> topics = List.of("Building stronger communities starts with listening.", "What is one lesson you learned this week?", "Small steps and shared ideas make lasting progress.", "Let us support local founders and create opportunities.", "Learning together makes every success more meaningful.");
        for (int u = 0; u < names.size(); u++) {
            String name = names.get(u);
            User user=usersRepo.save(new User(name, "member" + (u + 1) + "@demo.kommunity.local"));
            for (int n = 0; n < 10; n++) {
                int points = (u == 0 ? 30 : Math.max(5, 24 - u * 2)) + (9 - n);
                Post post=new Post(name, topics.get((u + n) % topics.size()) + " #KOMMUNITY #BuildTogether", points, points * 2, n % 7, n % 4, LocalDateTime.now().minusMinutes((u * 10L + n) * 37));
                post.setAuthor(user);
                posts.save(post);
                pointTransactions.save(new PointTransaction(null,user,post,"LEGACY_POST_POINTS",points));
            }
        }
        repairLegacyPointLedgerOnce();
    }

    private void repairLegacyPointLedgerOnce() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS app_data_fixes(fix_key VARCHAR(100) PRIMARY KEY,applied_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6))");
        Integer applied=jdbc.query("SELECT 1 FROM app_data_fixes WHERE fix_key='LEGACY_POST_POINTS_REPAIRED'",rs->rs.next()?1:0);
        if(applied!=null&&applied==1)return;
        jdbc.update("DELETE FROM point_transactions WHERE reason='LEGACY_POST_POINTS'");
        jdbc.update("INSERT INTO point_transactions(actor_user_id,recipient_user_id,post_id,reason,points,created_at) SELECT NULL,p.author_user_id,p.id,'LEGACY_POST_POINTS',p.points,p.created_at FROM posts p WHERE p.author_user_id IS NOT NULL AND p.points<>0");
        jdbc.update("UPDATE users u SET points=COALESCE((SELECT SUM(t.points) FROM point_transactions t WHERE t.recipient_user_id=u.id),0)");
        jdbc.update("INSERT INTO app_data_fixes(fix_key) VALUES('LEGACY_POST_POINTS_REPAIRED')");
    }
}
