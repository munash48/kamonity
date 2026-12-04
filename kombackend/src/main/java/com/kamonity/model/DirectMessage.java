package com.kamonity.model;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="direct_messages",indexes={@Index(name="idx_dm_pair_page",columnList="sender_user_id,recipient_user_id,sent_at,id"),@Index(name="idx_dm_recipient_unread",columnList="recipient_user_id,read_at,sent_at")})
public class DirectMessage{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="sender_user_id",nullable=false) private User sender;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="recipient_user_id",nullable=false) private User recipient;
 @Column(nullable=false,length=1000) private String body;
 @Column(name="sent_at",nullable=false,updatable=false) private Instant sentAt=Instant.now();
 @Column(name="read_at") private Instant readAt;
 protected DirectMessage(){}
 public DirectMessage(User sender,User recipient,String body){this.sender=sender;this.recipient=recipient;this.body=body;}
 public Long getId(){return id;}public User getSender(){return sender;}public User getRecipient(){return recipient;}public String getBody(){return body;}public Instant getSentAt(){return sentAt;}public Instant getReadAt(){return readAt;}public void markRead(){if(readAt==null)readAt=Instant.now();}
}
