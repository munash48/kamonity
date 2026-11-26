package com.kamonity.controller;

import com.kamonity.model.User;
import com.kamonity.model.UserFollow;
import com.kamonity.model.UserSettings;
import com.kamonity.repository.UserFollowRepository;
import com.kamonity.repository.UserRepository;
import com.kamonity.repository.UserSettingsRepository;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
public class UserPreferencesController {
 private final UserRepository users; private final UserFollowRepository follows; private final UserSettingsRepository settings; private final com.kamonity.config.WriteAccess writeAccess; private final com.kamonity.repository.PointTransactionRepository transactions;
 public UserPreferencesController(UserRepository users,UserFollowRepository follows,UserSettingsRepository settings,com.kamonity.config.WriteAccess writeAccess,com.kamonity.repository.PointTransactionRepository transactions){this.users=users;this.follows=follows;this.settings=settings;this.writeAccess=writeAccess;this.transactions=transactions;}
 @GetMapping("/{userId}/follows") public List<FollowResponse> follows(@PathVariable Long userId){
  requireUser(userId); return follows.findAllByFollower_Id(userId).stream().map(f->new FollowResponse(f.getFollowed().getId(),f.getFollowed().getName(),f.isNotifyPosts(),f.isNotifyComments(),f.isNotifyVotes(),f.isNotifyReports(),f.getCreatedAt())).toList();
 }
 @GetMapping("/{userId}/follow-stats") @Transactional(readOnly=true) public FollowStats followStats(@PathVariable Long userId,@RequestHeader(value="Authorization",required=false)String authorization){User viewed=users.findById(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));Long viewerId=writeAccess.requireUser(null,false).getId();return new FollowStats(viewed.getId(),viewed.getName(),viewed.getEmail(),viewed.getRole(),viewed.getPoints(),follows.countByFollowed_Id(userId),follows.countByFollower_Id(userId),!viewerId.equals(userId)&&follows.findByFollower_IdAndFollowed_Id(viewerId,userId).isPresent());}
 @GetMapping("/{userId}/public-profile") @Transactional(readOnly=true) public PublicProfile publicProfile(@PathVariable Long userId){User viewed=users.findById(userId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));return new PublicProfile(viewed.getId(),viewed.getName(),viewed.getRole(),viewed.getPoints(),follows.countByFollowed_Id(userId),follows.countByFollower_Id(userId));}
 @PostMapping("/{followedId}/follow") @Transactional public FollowStats follow(@PathVariable Long followedId){User follower=writeAccess.requireUser(null,false);if(follower.getId().equals(followedId))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"You cannot follow yourself.");User followed=users.findById(followedId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found."));int inserted=follows.insertIfAbsent(follower.getId(),followedId);if(inserted==1){followed.addPoints(1);users.save(followed);transactions.save(new com.kamonity.model.PointTransaction(follower,followed,null,"USER_FOLLOWED",1));}return new FollowStats(followed.getId(),followed.getName(),followed.getEmail(),followed.getRole(),followed.getPoints(),follows.countByFollowed_Id(followedId),follows.countByFollower_Id(followedId),true);}
 @DeleteMapping("/{followedId}/follow") @Transactional public FollowStats unfollow(@PathVariable Long followedId){User follower=writeAccess.requireUser(null,false);User followed=users.findById(followedId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found."));follows.findByFollower_IdAndFollowed_Id(follower.getId(),followedId).ifPresent(link->{follows.delete(link);followed.addPoints(-1);users.save(followed);transactions.save(new com.kamonity.model.PointTransaction(follower,followed,null,"USER_UNFOLLOWED",-1));});return new FollowStats(followed.getId(),followed.getName(),followed.getEmail(),followed.getRole(),followed.getPoints(),follows.countByFollowed_Id(followedId),follows.countByFollower_Id(followedId),false);}
 @PutMapping("/{userId}/follows/{followedId}") @Transactional public FollowResponse updateFollow(@PathVariable Long userId,@PathVariable Long followedId,@RequestBody FollowUpdate body){
  User follower=writeAccess.requireUser(userId,false); if(userId.equals(followedId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"A user cannot follow themselves");
  User followed=users.findById(followedId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Followed user not found"));
  UserFollow link=follows.findByFollower_IdAndFollowed_Id(follower.getId(),followedId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Follow relationship not found"));
  link.update(body.notifyPosts(),body.notifyComments(),body.notifyVotes(),body.notifyReports()); follows.save(link);
  return new FollowResponse(followedId,followed.getName(),link.isNotifyPosts(),link.isNotifyComments(),link.isNotifyVotes(),link.isNotifyReports(),link.getCreatedAt());
 }
 @GetMapping("/{userId}/settings") @Transactional public SettingsResponse getSettings(@PathVariable Long userId){requireUser(userId);settings.ensureExists(userId);UserSettings s=settings.findById(userId).orElseThrow();return new SettingsResponse(s.getUserId(),s.isMuteWalletReminders(),s.getUpdatedAt());}
 @PutMapping("/{userId}/settings") @Transactional public SettingsResponse putSettings(@PathVariable Long userId,@RequestBody SettingsUpdate body){requireUser(userId);settings.ensureExists(userId);UserSettings s=settings.findById(userId).orElseThrow();s.setMuteWalletReminders(body.muteWalletReminders());return new SettingsResponse(s.getUserId(),s.isMuteWalletReminders(),s.getUpdatedAt());}
 private void requireUser(Long id){if(!users.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found");}
 public record FollowUpdate(Boolean notifyPosts,Boolean notifyComments,Boolean notifyVotes,Boolean notifyReports){}
 public record FollowStats(Long userId,String name,String email,String role,double points,long followerCount,long followingCount,boolean following){}
 public record PublicProfile(Long userId,String name,String role,double points,long followerCount,long followingCount){}
 public record FollowResponse(Long userId,String name,boolean notifyPosts,boolean notifyComments,boolean notifyVotes,boolean notifyReports,Instant createdAt){}
 public record SettingsUpdate(@NotNull Boolean muteWalletReminders){}
 public record SettingsResponse(Long userId,boolean muteWalletReminders,Instant updatedAt){}
}
