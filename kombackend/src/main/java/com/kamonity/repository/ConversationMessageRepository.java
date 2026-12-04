package com.kamonity.repository;

import com.kamonity.model.ConversationMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage,Long> {
    @Query("select m from ConversationMessage m where m.scope=:scope and m.conversationId=:conversationId order by m.sentAt desc,m.id desc")
    List<ConversationMessage> findConversation(@Param("scope")String scope,@Param("conversationId")Long conversationId,Pageable page);
}
