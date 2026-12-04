package com.kamonity.repository;
import com.kamonity.model.DirectMessage;import org.springframework.data.domain.Pageable;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.Modifying;import org.springframework.data.jpa.repository.Query;import org.springframework.data.repository.query.Param;import java.time.Instant;import java.util.List;
public interface DirectMessageRepository extends JpaRepository<DirectMessage,Long>{
 @Query("select m from DirectMessage m where (m.sender.id=:a and m.recipient.id=:b) or (m.sender.id=:b and m.recipient.id=:a) order by m.sentAt desc,m.id desc") List<DirectMessage> conversation(@Param("a")Long a,@Param("b")Long b,Pageable page);
 long countByRecipient_IdAndReadAtIsNull(Long recipientId);
 @Modifying @Query("update DirectMessage m set m.readAt=:now where m.sender.id=:sender and m.recipient.id=:recipient and m.readAt is null") int markRead(@Param("sender")Long sender,@Param("recipient")Long recipient,@Param("now")Instant now);
}
