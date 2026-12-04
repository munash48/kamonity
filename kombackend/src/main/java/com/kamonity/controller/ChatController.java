package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.User;
import com.kamonity.repository.UserFollowRepository;
import com.kamonity.repository.UserRepository;
import com.kamonity.service.DirectMessageRealtimePublisher;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Controller
public class ChatController {
 private final SimpMessagingTemplate messaging;private final UserRepository users;private final WriteAccess access;private final UserFollowRepository follows;private final DirectMessageRealtimePublisher direct;
 public ChatController(SimpMessagingTemplate messaging,UserRepository users,WriteAccess access,UserFollowRepository follows,DirectMessageRealtimePublisher direct){this.messaging=messaging;this.users=users;this.access=access;this.follows=follows;this.direct=direct;}
 @MessageMapping("/chat.send") public void send(@Payload ChatRequest request,Authentication authentication){User actor=authenticated(authentication);if(request==null||request.text()==null||!Objects.equals(actor.getId(),request.userId()))return;String text=Jsoup.clean(request.text(),Safelist.none()).trim();if(text.isBlank()||text.length()>1000)return;messaging.convertAndSend("/topic/chat",new ChatMessage(UUID.randomUUID().toString(),actor.getId(),actor.getName(),text,actor.getAvatarUrl(),Instant.now()));}
 @MessageMapping("/dm.send") @Transactional public void direct(@Payload DirectRequest request,Authentication authentication){User actor=authenticated(authentication);if(request==null||request.recipientId()==null||request.body()==null)return;if(!Objects.equals(actor.getId(),request.senderId()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Cannot send as another user.");User recipient=users.findById(request.recipientId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(follows.findByFollower_IdAndFollowed_Id(actor.getId(),recipient.getId()).isEmpty()||follows.findByFollower_IdAndFollowed_Id(recipient.getId(),actor.getId()).isEmpty())throw new ResponseStatusException(HttpStatus.FORBIDDEN,"DIRECT_MESSAGES_REQUIRE_MUTUAL_FOLLOW");String body=Jsoup.clean(request.body(),Safelist.none()).trim();if(body.isBlank()||body.length()>1000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Message must be between 1 and 1,000 characters.");direct.publishAfterCommit(actor.getId(),new DirectEvent(actor.getId(),recipient.getId(),body,Instant.now()));direct.publishAfterCommit(recipient.getId(),new DirectEvent(actor.getId(),recipient.getId(),body,Instant.now()));}
 private User authenticated(Authentication authentication){if(authentication==null||!(authentication.getPrincipal() instanceof User actor))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Authentication required.");return users.findById(actor.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}
 public record ChatRequest(Long userId,String userName,String text){}public record ChatMessage(String id,Long userId,String userName,String text,String avatarUrl,Instant sentAt){}public record DirectRequest(Long senderId,Long recipientId,String body){}public record DirectEvent(Long senderId,Long recipientId,String body,Instant sentAt){}
}
