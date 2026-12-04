package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="conversation_messages",indexes={@Index(name="idx_conversation_messages_page",columnList="scope,conversation_id,sent_at,id")})
public class ConversationMessage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=12) private String scope;
    @Column(name="conversation_id",nullable=false) private Long conversationId;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="sender_user_id",nullable=false) private User sender;
    @Column(nullable=false,length=1000) private String body;
    @Column(name="sent_at",nullable=false,updatable=false) private Instant sentAt=Instant.now();
    protected ConversationMessage(){}
    public ConversationMessage(String scope,Long conversationId,User sender,String body){this.scope=scope;this.conversationId=conversationId;this.sender=sender;this.body=body;}
    public Long getId(){return id;} public String getScope(){return scope;} public Long getConversationId(){return conversationId;} public User getSender(){return sender;} public String getBody(){return body;} public Instant getSentAt(){return sentAt;}
}
