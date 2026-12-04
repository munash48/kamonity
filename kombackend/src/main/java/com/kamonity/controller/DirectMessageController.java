package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.DirectMessage;
import com.kamonity.model.Notification;
import com.kamonity.model.User;
import com.kamonity.repository.DirectMessageRepository;
import com.kamonity.repository.NotificationRepository;
import com.kamonity.repository.UserFollowRepository;
import com.kamonity.repository.UserRepository;
import com.kamonity.repository.UserSettingsRepository;
import com.kamonity.service.DirectMessageRealtimePublisher;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@RestController @RequestMapping("/api/v1/direct-messages")
public class DirectMessageController {
 private final WriteAccess access;private final UserRepository users;private final UserFollowRepository follows;private final DirectMessageRepository messages;private final NotificationRepository notifications;private final UserSettingsRepository settings;private final DirectMessageRealtimePublisher realtime;private final SimpMessagingTemplate messaging;
 public DirectMessageController(WriteAccess access,UserRepository users,UserFollowRepository follows,DirectMessageRepository messages,NotificationRepository notifications,UserSettingsRepository settings,DirectMessageRealtimePublisher realtime,SimpMessagingTemplate messaging){this.access=access;this.users=users;this.follows=follows;this.messages=messages;this.notifications=notifications;this.settings=settings;this.realtime=realtime;this.messaging=messaging;}
 @GetMapping("/unread-count") @Transactional(readOnly=true) public Map<String,Long> unreadCount(){User actor=access.requireUser(null,false);return Map.of("unreadCount",messages.countByRecipient_IdAndReadAtIsNull(actor.getId()));}
 @GetMapping("/friends") @Transactional(readOnly=true) public List<Friend> friends(@RequestParam(defaultValue="")String q){User actor=access.requireUser(null,false);String query=q.trim().toLowerCase(Locale.ROOT);return follows.findAllByFollower_Id(actor.getId()).stream().filter(f->follows.findByFollower_IdAndFollowed_Id(f.getFollowed().getId(),actor.getId()).isPresent()).filter(f->f.getFollowed().getName().toLowerCase(Locale.ROOT).contains(query)).map(f->new Friend(f.getFollowed().getId(),f.getFollowed().getName(),f.getFollowed().getAvatarUrl())).toList();}
 @GetMapping("/{peerId}") @Transactional public List<Message> history(@PathVariable Long peerId,@RequestParam(defaultValue="100")int limit){User actor=access.requireUser(null,true);requireFriend(actor.getId(),peerId);return messages.conversation(actor.getId(),peerId,PageRequest.of(0,Math.max(1,Math.min(limit,200)))).stream().sorted(Comparator.comparing(DirectMessage::getSentAt)).map(this::dto).toList();}
 @PostMapping("/{peerId}") @Transactional public Message send(@PathVariable Long peerId,@RequestBody SendRequest request){User sender=access.requireUser(null,true);requireFriend(sender.getId(),peerId);if(sender.getId().equals(peerId))throw bad("Cannot message yourself.");String body=Jsoup.clean(request.body()==null?"":request.body(),Safelist.none()).trim();if(body.isBlank()||body.length()>1000)throw bad("Message must be between 1 and 1,000 characters.");User recipient=users.findById(peerId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found."));DirectMessage saved=messages.save(new DirectMessage(sender,recipient,body));Message result=dto(saved);settings.ensureExists(peerId);if(!settings.existsByUserIdAndMuteDirectMessageNotificationsTrue(peerId)){notifications.save(new Notification(recipient,null,"DIRECT_MESSAGE",1,"New message from "+sender.getName(),"/messages/"+sender.getId()));messaging.convertAndSendToUser(recipient.getId().toString(),"/queue/direct-message-notifications",Map.of("unreadCount",notifications.countByUser_IdAndActivityTypeAndReadAtIsNull(peerId,"DIRECT_MESSAGE")+1));}realtime.publishAfterCommit(sender.getId(),result);realtime.publishAfterCommit(recipient.getId(),result);return result;}
 @PostMapping("/{peerId}/read") @Transactional public Map<String,Integer> markRead(@PathVariable Long peerId){User actor=access.requireUser(null,true);requireFriend(actor.getId(),peerId);Instant now=Instant.now();int updated=messages.markRead(peerId,actor.getId(),now);notifications.markDirectMessagesRead(actor.getId(),"/messages/"+peerId,now);messaging.convertAndSendToUser(actor.getId().toString(),"/queue/direct-message-notifications",Map.of("unreadCount",notifications.countByUser_IdAndActivityTypeAndReadAtIsNull(actor.getId(),"DIRECT_MESSAGE")));return Map.of("updated",updated);}
 private Message dto(DirectMessage m){return new Message(m.getId(),m.getSender().getId(),m.getRecipient().getId(),m.getSender().getName(),m.getSender().getAvatarUrl(),m.getRecipient().getName(),m.getRecipient().getAvatarUrl(),m.getBody(),m.getSentAt(),m.getReadAt());}
 private void requireFriend(Long a,Long b){if(a.equals(b)||follows.findByFollower_IdAndFollowed_Id(a,b).isEmpty()||follows.findByFollower_IdAndFollowed_Id(b,a).isEmpty())throw forbidden("DIRECT_MESSAGES_REQUIRE_MUTUAL_FOLLOW");}
 private ResponseStatusException forbidden(String text){return new ResponseStatusException(HttpStatus.FORBIDDEN,text);}private ResponseStatusException bad(String text){return new ResponseStatusException(HttpStatus.BAD_REQUEST,text);}
 public record Friend(Long id,String name,String avatarUrl){}public record SendRequest(String body){}public record Message(Long id,Long senderId,Long recipientId,String senderName,String senderAvatarUrl,String recipientName,String recipientAvatarUrl,String body,Instant sentAt,Instant readAt){}
}
