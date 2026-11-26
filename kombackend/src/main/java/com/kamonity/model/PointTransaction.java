package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="point_transactions")
public class PointTransaction {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="actor_user_id") private User actor;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="recipient_user_id", nullable=false) private User recipient;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="post_id") private Post post;
    @Column(nullable=false, length=80) private String reason;
    @Column(nullable=false, precision=12, scale=1) private java.math.BigDecimal points;
    @Column(name="group_id") private Long groupId;
    @Column(name="target_id") private Long targetId;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt=Instant.now();
    protected PointTransaction() {}
    public PointTransaction(User actor, User recipient, Post post, String reason, double points){this(actor,recipient,post,reason,points,null,null);}
    public PointTransaction(User actor, User recipient, Post post, String reason, double points, Long groupId, Long targetId){this.actor=actor;this.recipient=recipient;this.post=post;this.reason=reason;this.points=java.math.BigDecimal.valueOf(points);this.groupId=groupId;this.targetId=targetId;}
    public Long getId(){return id;}
    public User getActor(){return actor;}
    public User getRecipient(){return recipient;}
    public Post getPost(){return post;}
    public String getReason(){return reason;}
    public Long getGroupId(){return groupId;}
    public Long getTargetId(){return targetId;}
    public double getPoints(){return points.doubleValue();}
    public Instant getCreatedAt(){return createdAt;}
}
