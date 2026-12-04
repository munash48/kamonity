package com.kamonity.security;

import com.kamonity.model.AuthSession;
import com.kamonity.repository.AuthSessionRepository;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import java.time.Instant;

@org.springframework.stereotype.Component
public class WebSocketTokenInterceptor implements ChannelInterceptor {
 private final AuthSessionRepository sessions;
 public WebSocketTokenInterceptor(AuthSessionRepository sessions){this.sessions=sessions;}
 @Override public Message<?> preSend(Message<?> message,MessageChannel channel){StompHeaderAccessor accessor=MessageHeaderAccessor.getAccessor(message,StompHeaderAccessor.class);if(accessor==null)return message;if(StompCommand.CONNECT.equals(accessor.getCommand())){String header=accessor.getFirstNativeHeader("Authorization");if(header==null||!header.startsWith("Bearer "))throw new org.springframework.messaging.MessageDeliveryException(message,"Authentication required");var session=sessions.findActiveWithUser(hash(header.substring(7)),Instant.now()).orElseThrow(()->new org.springframework.messaging.MessageDeliveryException(message,"Invalid session"));accessor.setUser(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(session.getUser(),null,java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_"+session.getUser().getRole()))));}return message;}
 private String hash(String value){try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
