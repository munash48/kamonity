package com.kamonity.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="system_suggestions",indexes={@Index(name="idx_system_suggestion_status_created",columnList="status,created_at"),@Index(name="idx_module_suggestion_user_created",columnList="user_id,created_at"),@Index(name="idx_module_suggestion_name_status",columnList="name_normalized,status"),@Index(name="idx_module_suggestion_hash_created",columnList="user_id,content_hash,created_at")})
public class SystemSuggestion {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private User user;
 @Column(nullable=false,length=60) private String name;
 @Column(name="name_normalized",nullable=false,length=60) private String nameNormalized;
 @Column(nullable=false,length=1000) private String description;
 @Column(name="content_hash",nullable=false,length=64) private String contentHash;
 @Column(nullable=false,length=20) private String status="NEW";
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="primary_suggestion_id") private SystemSuggestion primarySuggestion;
 @Column(name="admin_note",length=500) private String adminNote;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="reviewed_by") private User reviewedBy;
 @Column(name="reviewed_at") private Instant reviewedAt;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 @Column(name="updated_at",nullable=false) private Instant updatedAt=Instant.now();
 protected SystemSuggestion(){}
 public SystemSuggestion(User user,String name,String normalized,String description,String hash){this.user=user;this.name=name;this.nameNormalized=normalized;this.description=description;this.contentHash=hash;}
 public void review(String status,String note,User reviewer,SystemSuggestion primary){this.status=status;this.adminNote=note;this.reviewedBy=reviewer;this.reviewedAt=Instant.now();this.updatedAt=Instant.now();this.primarySuggestion=primary;}
 public Long getId(){return id;} public User getUser(){return user;} public String getName(){return name;} public String getNameNormalized(){return nameNormalized;} public String getDescription(){return description;} public String getContentHash(){return contentHash;} public String getStatus(){return status;} public SystemSuggestion getPrimarySuggestion(){return primarySuggestion;} public String getAdminNote(){return adminNote;} public User getReviewedBy(){return reviewedBy;} public Instant getReviewedAt(){return reviewedAt;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
