package com.kamonity.controller;

import com.kamonity.config.WriteAccess;
import com.kamonity.model.ConversationMessage;
import com.kamonity.model.User;
import com.kamonity.repository.ConversationMessageRepository;
import com.kamonity.repository.UserRepository;
import com.kamonity.service.DirectMessageRealtimePublisher;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@RestController @RequestMapping("/api/v1/conversations")
public class ConversationController {
    private final WriteAccess access; private final JdbcTemplate db; private final UserRepository users; private final ConversationMessageRepository messages; private final DirectMessageRealtimePublisher realtime;
    public ConversationController(WriteAccess access,JdbcTemplate db,UserRepository users,ConversationMessageRepository messages,DirectMessageRealtimePublisher realtime){this.access=access;this.db=db;this.users=users;this.messages=messages;this.realtime=realtime;}

    @GetMapping("/groups") @Transactional(readOnly=true)
    public List<Conversation> groups(@RequestParam(defaultValue="")String q){User actor=access.requireUser(null,false);String pattern="%"+q.trim().toLowerCase(Locale.ROOT)+"%";return db.query("SELECT g.id,g.name,(SELECT COUNT(*) FROM community_group_members m WHERE m.group_id=g.id AND m.left_at IS NULL) member_count,(SELECT cm.body FROM conversation_messages cm WHERE cm.scope='GROUP' AND cm.conversation_id=g.id ORDER BY cm.sent_at DESC,cm.id DESC LIMIT 1) last_message,(SELECT cm.sent_at FROM conversation_messages cm WHERE cm.scope='GROUP' AND cm.conversation_id=g.id ORDER BY cm.sent_at DESC,cm.id DESC LIMIT 1) last_message_at FROM community_groups g WHERE g.status='ACTIVE' AND (g.owner_id=? OR EXISTS(SELECT 1 FROM community_group_members mine WHERE mine.group_id=g.id AND mine.user_id=? AND mine.left_at IS NULL)) AND (LOWER(g.name) LIKE ? OR EXISTS(SELECT 1 FROM community_group_members other JOIN users u ON u.id=other.user_id WHERE other.group_id=g.id AND other.left_at IS NULL AND LOWER(u.name) LIKE ?)) ORDER BY last_message_at DESC,g.name",(rs,n)->new Conversation("GROUP",rs.getLong("id"),rs.getString("name"),rs.getInt("member_count"),rs.getString("last_message"),rs.getTimestamp("last_message_at")==null?null:rs.getTimestamp("last_message_at").toInstant()),actor.getId(),actor.getId(),pattern,pattern);}

    @GetMapping("/events") @Transactional(readOnly=true)
    public List<Conversation> events(@RequestParam(defaultValue="")String q){User actor=access.requireUser(null,false);String pattern="%"+q.trim().toLowerCase(Locale.ROOT)+"%";return db.query("SELECT e.id,e.title,(SELECT COUNT(*) FROM event_responses r WHERE r.event_id=e.id AND r.response='GOING') attendee_count,(SELECT cm.body FROM conversation_messages cm WHERE cm.scope='EVENT' AND cm.conversation_id=e.id ORDER BY cm.sent_at DESC,cm.id DESC LIMIT 1) last_message,(SELECT cm.sent_at FROM conversation_messages cm WHERE cm.scope='EVENT' AND cm.conversation_id=e.id ORDER BY cm.sent_at DESC,cm.id DESC LIMIT 1) last_message_at FROM events e WHERE e.deleted_at IS NULL AND e.status IN ('UPCOMING','PAST') AND (e.owner_id=? OR EXISTS(SELECT 1 FROM event_responses mine WHERE mine.event_id=e.id AND mine.user_id=? AND mine.response='GOING')) AND LOWER(e.title) LIKE ? ORDER BY last_message_at DESC,e.id DESC",(rs,n)->new Conversation("EVENT",rs.getLong("id"),rs.getString("title"),rs.getInt("attendee_count"),rs.getString("last_message"),rs.getTimestamp("last_message_at")==null?null:rs.getTimestamp("last_message_at").toInstant()),actor.getId(),actor.getId(),pattern);}

    @GetMapping("/{scope}/{id}") @Transactional(readOnly=true)
    public List<Message> history(@PathVariable String scope,@PathVariable Long id,@RequestParam(defaultValue="100")int limit){User actor=access.requireUser(null,false);String type=scope(scope);authorize(type,id,actor.getId());return messages.findConversation(type,id,PageRequest.of(0,Math.max(1,Math.min(limit,200)))).stream().sorted(Comparator.comparing(ConversationMessage::getSentAt).thenComparing(ConversationMessage::getId)).map(this::dto).toList();}

    @PostMapping("/{scope}/{id}") @Transactional
    public Message send(@PathVariable String scope,@PathVariable Long id,@RequestBody SendRequest request){User actor=access.requireUser(null,true);String type=scope(scope);authorize(type,id,actor.getId());String body=Jsoup.clean(request==null||request.body()==null?"":request.body(),Safelist.none()).trim();if(body.isBlank()||body.length()>1000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Message must be between 1 and 1,000 characters.");Message saved=dto(messages.save(new ConversationMessage(type,id,actor,body)));List<Long> recipients=recipients(type,id,actor.getId());for(Long recipient:recipients)realtime.publishAfterCommit(recipient,saved);return saved;}

    private void authorize(String type,Long id,Long userId){int count;if("GROUP".equals(type))count=db.queryForObject("SELECT COUNT(*) FROM community_groups g WHERE g.id=? AND g.status='ACTIVE' AND (g.owner_id=? OR EXISTS(SELECT 1 FROM community_group_members m WHERE m.group_id=g.id AND m.user_id=? AND m.left_at IS NULL))",Integer.class,id,userId,userId);else count=db.queryForObject("SELECT COUNT(*) FROM events e WHERE e.id=? AND e.deleted_at IS NULL AND (e.owner_id=? OR EXISTS(SELECT 1 FROM event_responses r WHERE r.event_id=e.id AND r.user_id=? AND r.response='GOING'))",Integer.class,id,userId,userId);if(count==0)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"CONVERSATION_MEMBERSHIP_REQUIRED");}
    private List<Long> recipients(String type,Long id,Long sender){if("GROUP".equals(type))return db.query("SELECT user_id FROM community_group_members WHERE group_id=? AND left_at IS NULL UNION SELECT owner_id FROM community_groups WHERE id=?",(rs,n)->rs.getLong(1),id,id).stream().filter(uid->!uid.equals(sender)).toList();return db.query("SELECT user_id FROM event_responses WHERE event_id=? AND response IN ('GOING','MAYBE') UNION SELECT owner_id FROM events WHERE id=?",(rs,n)->rs.getLong(1),id,id).stream().filter(uid->!uid.equals(sender)).toList();}
    private String scope(String raw){String value=raw.toUpperCase(Locale.ROOT);if(!Set.of("GROUP","EVENT").contains(value))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported conversation type.");return value;}
    private Message dto(ConversationMessage m){return new Message(m.getId(),m.getScope(),m.getConversationId(),m.getSender().getId(),m.getSender().getName(),m.getSender().getAvatarUrl(),m.getBody(),m.getSentAt());}
    public record Conversation(String type,Long id,String title,int participantCount,String lastMessage,Instant lastMessageAt){} public record SendRequest(String body){} public record Message(Long id,String scope,Long conversationId,Long senderId,String senderName,String senderAvatarUrl,String body,Instant sentAt){}
}
