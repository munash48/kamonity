package com.kamonity.repository;
import com.kamonity.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
public interface PostRepository extends JpaRepository<Post,Long>{
 @EntityGraph(attributePaths = {"mediaAsset","author"})
 List<Post> findAllByOrderByCreatedAtDesc();
 List<Post> findTop10ByStatusInOrderByPointsDescVoteCountDescCreatedAtDesc(List<String> statuses);
 List<Post> findAllByOrderByPointsDesc();
 Optional<Post> findFirstByCreatedAtBetweenOrderByVoteCountDescCreatedAtAsc(LocalDateTime start,LocalDateTime end);
 long countByStatus(String status);
}
