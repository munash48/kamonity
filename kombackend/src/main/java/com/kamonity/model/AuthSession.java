package com.kamonity.model;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="auth_sessions",indexes=@Index(name="idx_auth_session_user_expiry",columnList="user_id,expires_at"))
public class AuthSession{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @Column(name="token_hash",nullable=false,unique=true,length=64) private String tokenHash;
 @Column(name="expires_at",nullable=false) private Instant expiresAt;
 @Column(name="revoked_at") private Instant revokedAt;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 protected AuthSession(){}
 public AuthSession(User user,String hash,Instant expiry){this.user=user;tokenHash=hash;expiresAt=expiry;}
 public User getUser(){return user;} public Instant getExpiresAt(){return expiresAt;} public void revoke(){revokedAt=Instant.now();}
}
