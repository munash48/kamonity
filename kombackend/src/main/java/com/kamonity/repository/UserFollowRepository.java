package com.kamonity.repository;
import com.kamonity.model.UserFollow;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface UserFollowRepository extends JpaRepository<UserFollow,Long>{
 @org.springframework.data.jpa.repository.Modifying
 @org.springframework.data.jpa.repository.Query(value="INSERT IGNORE INTO user_follows (follower_user_id,followed_user_id,notify_posts,notify_comments,notify_votes,notify_reports,created_at) VALUES (:followerId,:followedId,1,1,1,1,CURRENT_TIMESTAMP(6))",nativeQuery=true)
 int insertIfAbsent(@org.springframework.data.repository.query.Param("followerId")Long followerId,@org.springframework.data.repository.query.Param("followedId")Long followedId);
 List<UserFollow> findAllByFollower_Id(Long followerId);
 Optional<UserFollow> findByFollower_IdAndFollowed_Id(Long followerId,Long followedId);
 List<UserFollow> findAllByFollowed_Id(Long followedId);
 long countByFollowed_Id(Long followedId);
 long countByFollower_Id(Long followerId);
}
